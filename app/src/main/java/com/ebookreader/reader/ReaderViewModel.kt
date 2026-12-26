package com.ebookreader.reader

import com.ebookreader.domain.model.Highlight
import com.ebookreader.domain.model.HighlightColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.publication.services.search.SearchIterator
import org.readium.r2.shared.publication.services.search.search

import com.ebookreader.data.reader.MetadataExtractor

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ebookreader.data.reader.OpenResult
import com.ebookreader.data.reader.ReaderEngine
import com.ebookreader.di.ApplicationScope
import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.Bookmark
import com.ebookreader.domain.model.GlobalPreferences
import com.ebookreader.domain.model.ReaderTypography
import com.ebookreader.domain.model.ThemeChoice
import com.ebookreader.domain.repository.AnnotationRepository
import com.ebookreader.domain.repository.BookRepository
import com.ebookreader.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.cover
import java.io.ByteArrayOutputStream
import javax.inject.Inject

sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data class Error(val message: String) : ReaderUiState
    data class Ready(
        val book: Book,
        val publication: Publication,
        val initialLocator: Locator?,
    ) : ReaderUiState
}

/** Ajustes de lectura efectivos y si son solo de este libro. */
data class TypographyUiState(
    val effective: ReaderTypography = ReaderTypography(),
    val perBook: Boolean = false,
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookRepository,
    private val annotations: AnnotationRepository,
    private val engine: ReaderEngine,
    private val extractor: MetadataExtractor,
    private val preferencesRepository: PreferencesRepository,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {

    private val bookId: Long = savedStateHandle.get<Long>("bookId") ?: -1L
    private val bookmarkId: Long = savedStateHandle.get<Long>("bookmark") ?: -1L
    private val highlightId: Long = savedStateHandle.get<Long>("highlight") ?: -1L
    private var searchIterator: SearchIterator? = null
    private var searchJob: Job? = null
    private var publication: Publication? = null
    private var finishedMarked = false

    private val _state = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    val preferences: StateFlow<GlobalPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GlobalPreferences())

    val typography: StateFlow<TypographyUiState> = combine(
        preferencesRepository.preferences,
        repository.observeBookTypography(bookId),
    ) { global, perBook ->
        TypographyUiState(effective = perBook ?: global.readerTypography, perBook = perBook != null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TypographyUiState())

    val bookmarks: StateFlow<List<Bookmark>> = annotations.observeBookmarks(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val highlights: StateFlow<List<Highlight>> = annotations.observeHighlights(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _search = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _search.asStateFlow()

    init {
        viewModelScope.launch { open() }
    }

    private suspend fun open() {
        val book = repository.getBook(bookId)
        if (book == null) {
            _state.value = ReaderUiState.Error("Este libro ya no está en la biblioteca.")
            return
        }
        finishedMarked = book.isFinished
        when (val result = engine.open(book.uri)) {
            is OpenResult.Failure -> _state.value = ReaderUiState.Error(result.message)
            is OpenResult.Success -> {
                publication = result.publication
                repository.markOpened(bookId)
                if (!book.metadataExtracted) extractor.extract(bookId, result.publication)
                _state.value = ReaderUiState.Ready(book, result.publication, startLocator())
            }
        }
    }

    /** Si se abre desde un marcador, se va a ese punto; si no, a la última posición de lectura. */
    private suspend fun startLocator(): Locator? {
        val json = (if (bookmarkId > 0) annotations.getBookmark(bookmarkId)?.locatorJson else null)
            ?: (if (highlightId > 0) annotations.getHighlight(highlightId)?.locatorJson else null)
            ?: repository.getProgress(bookId)?.locatorJson
        return json?.let { runCatching { Locator.fromJSON(JSONObject(it)) }.getOrNull() }
    }

    /** Se guarda en un ámbito de aplicación: no se pierde si la pantalla se cierra justo después. */
    fun saveProgress(locator: Locator) {
        val json = locator.toJSON().toString()
        val progression = (locator.locations.totalProgression ?: 0.0).toFloat()
        val position = locator.locations.position
        appScope.launch {
            runCatching { repository.saveProgress(bookId, json, progression, position) }
            // Al llegar al final del libro se marca como terminado (una sola vez por sesión).
            if (progression >= 0.98f && !finishedMarked) {
                finishedMarked = true
                runCatching { repository.setFinished(bookId, true) }
            }
        }
    }

    fun addBookmark(locator: Locator, label: String) {
        val json = locator.toJSON().toString()
        viewModelScope.launch { annotations.addBookmark(bookId, json, label) }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { annotations.deleteBookmark(id) }
    }

    // ---------- Subrayados y notas ----------
    fun addHighlight(locator: Locator, text: String, color: HighlightColor, onCreated: (Long) -> Unit = {}) {
        val json = locator.toJSON().toString()
        viewModelScope.launch {
            val id = annotations.addHighlight(bookId, json, text, color)
            onCreated(id)
        }
    }

    fun setHighlightColor(id: Long, color: HighlightColor) {
        viewModelScope.launch { annotations.setHighlightColor(id, color) }
    }

    fun setHighlightNote(id: Long, note: String?) {
        viewModelScope.launch { annotations.setHighlightNote(id, note) }
    }

    fun deleteHighlight(id: Long) {
        viewModelScope.launch { annotations.deleteHighlight(id) }
    }

    // ---------- Búsqueda en el libro (EPUB) ----------
    fun search(query: String) {
        val pub = publication ?: return
        val clean = query.trim()
        searchJob?.cancel()
        searchIterator = null
        if (clean.isEmpty()) {
            _search.value = SearchUiState()
            return
        }
        _search.value = SearchUiState(query = clean, loading = true, searched = true)
        searchJob = viewModelScope.launch {
            val iterator = runCatching { pub.search(clean) }.getOrNull()
            if (iterator == null) {
                _search.value = SearchUiState(
                    query = clean, searched = true, finished = true,
                    error = "Este libro no admite búsqueda de texto.",
                )
                return@launch
            }
            searchIterator = iterator
            loadNextPage(iterator)
        }
    }

    fun loadMoreResults() {
        val iterator = searchIterator ?: return
        if (_search.value.loading || _search.value.finished) return
        searchJob = viewModelScope.launch { loadNextPage(iterator) }
    }

    private suspend fun loadNextPage(iterator: SearchIterator) {
        _search.update { it.copy(loading = true) }
        val page = runCatching { iterator.next().getOrElse { null } }.getOrNull()
        val hits = page?.locators.orEmpty().map { locator ->
            SearchHit(
                locator = locator,
                before = locator.text.before.orEmpty(),
                match = locator.text.highlight.orEmpty(),
                after = locator.text.after.orEmpty(),
                title = locator.title,
            )
        }
        _search.update { it.copy(hits = it.hits + hits, loading = false, finished = page == null || hits.isEmpty()) }
    }

    fun setTheme(value: ThemeChoice) {
        viewModelScope.launch { preferencesRepository.setTheme(value) }
    }

    /** Aplica el cambio a los ajustes de este libro (si tiene propios) o a los globales. */
    fun updateTypography(transform: (ReaderTypography) -> ReaderTypography) {
        val current = typography.value
        val next = transform(current.effective)
        viewModelScope.launch {
            if (current.perBook) {
                repository.saveBookTypography(bookId, next)
            } else {
                preferencesRepository.setReaderTypography(next)
            }
        }
    }

    fun setPerBook(enabled: Boolean) {
        viewModelScope.launch {
            repository.saveBookTypography(bookId, if (enabled) typography.value.effective else null)
        }
    }

    fun setBrightness(value: Float) {
        viewModelScope.launch { preferencesRepository.setReaderBrightness(value) }
    }

    override fun onCleared() {
        runCatching { publication?.close() }
        super.onCleared()
    }
}

data class SearchHit(
    val locator: Locator,
    val before: String,
    val match: String,
    val after: String,
    val title: String?,
)

data class SearchUiState(
    val query: String = "",
    val hits: List<SearchHit> = emptyList(),
    val loading: Boolean = false,
    val finished: Boolean = false,
    val searched: Boolean = false,
    val error: String? = null,
)
