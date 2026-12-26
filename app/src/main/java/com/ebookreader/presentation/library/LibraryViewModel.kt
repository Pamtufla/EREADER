package com.ebookreader.presentation.library

import com.ebookreader.domain.model.BookFormat
import com.ebookreader.data.reader.MetadataExtractor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.GlobalPreferences
import com.ebookreader.domain.model.ImportSummary
import com.ebookreader.domain.model.LibraryCategory
import com.ebookreader.domain.model.LibraryQuery
import com.ebookreader.domain.model.LibraryViewMode
import com.ebookreader.domain.model.RelinkResult
import com.ebookreader.domain.model.SortField
import com.ebookreader.domain.repository.PreferencesRepository
import com.ebookreader.domain.usecase.ImportBooksUseCase
import com.ebookreader.domain.usecase.ManageBookUseCase
import com.ebookreader.domain.usecase.ObserveLibraryUseCase
import com.ebookreader.domain.usecase.RelinkBookUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val isLoading: Boolean = true,
    val books: List<Book> = emptyList(),
    val totalCount: Int = 0,
    val category: LibraryCategory = LibraryCategory.All,
    val viewMode: LibraryViewMode = LibraryViewMode.Grid,
    val sortField: SortField = SortField.AddedAt,
    val sortAscending: Boolean = false,
    val formatFilter: BookFormat? = null,
    val authorFilter: String? = null,
    val authors: List<String> = emptyList(),
)

data class ImportUiState(val done: Int, val total: Int)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    observeLibrary: ObserveLibraryUseCase,
    private val importBooks: ImportBooksUseCase,
    private val relinkBook: RelinkBookUseCase,
    private val manageBook: ManageBookUseCase,
    private val preferences: PreferencesRepository,
    private val metadataExtractor: MetadataExtractor,
) : ViewModel() {

    private val search = MutableStateFlow("")
    private val category = MutableStateFlow(LibraryCategory.All)
    private val formatFilter = MutableStateFlow<BookFormat?>(null)
    private val authorFilter = MutableStateFlow<String?>(null)
    private val prefsFlow: Flow<GlobalPreferences> = preferences.preferences

    val currentSearch: String get() = search.value

    private val query: Flow<LibraryQuery> = combine(
        search, category, formatFilter, authorFilter, prefsFlow,
    ) { s, c, fmt, author, p ->
        LibraryQuery(
            search = s,
            category = c,
            sortField = p.sortField,
            ascending = p.sortAscending,
            format = fmt,
            author = author,
        )
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        observeLibrary(query), prefsFlow, category, formatFilter, authorFilter,
    ) { snapshot, prefs, cat, fmt, author ->
        LibraryUiState(
            isLoading = false,
            books = snapshot.visible,
            totalCount = snapshot.total,
            category = cat,
            viewMode = prefs.libraryView,
            sortField = prefs.sortField,
            sortAscending = prefs.sortAscending,
            formatFilter = fmt,
            authorFilter = author,
            authors = snapshot.authors,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    private val _importState = MutableStateFlow<ImportUiState?>(null)
    val importState: StateFlow<ImportUiState?> = _importState

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private var importJob: Job? = null

    init {
        viewModelScope.launch { manageBook.refreshAvailability() }
        metadataExtractor.launchPending()
    }

    fun onSearchChange(value: String) { search.value = value }
    fun onCategoryChange(value: LibraryCategory) { category.value = value }
    fun onFormatFilter(value: BookFormat?) { formatFilter.value = value }
    fun onAuthorFilter(value: String?) { authorFilter.value = value }

    fun setViewMode(mode: LibraryViewMode) {
        viewModelScope.launch { preferences.setLibraryView(mode) }
    }

    fun setSort(field: SortField, ascending: Boolean) {
        viewModelScope.launch { preferences.setSort(field, ascending) }
    }

    fun onImport(uris: List<Uri>) {
        if (uris.isEmpty() || importJob?.isActive == true) return
        importJob = viewModelScope.launch {
            _importState.value = ImportUiState(0, uris.size)
            try {
                val summary = importBooks(uris.map { it.toString() }) { done, total ->
                    _importState.value = ImportUiState(done, total)
                }
                _messages.send(summary.toMessage())
                manageBook.refreshAvailability()
                metadataExtractor.launchPending()
            } catch (e: CancellationException) {
                _messages.trySend("Importación cancelada")
                throw e
            } finally {
                _importState.value = null
            }
        }
    }

    fun cancelImport() { importJob?.cancel() }

    fun onBookOpened(id: Long) {
        viewModelScope.launch { manageBook.markOpened(id) }
    }

    fun toggleFavorite(book: Book) {
        viewModelScope.launch { manageBook.toggleFavorite(book) }
    }

    fun setFinished(book: Book, value: Boolean) {
        viewModelScope.launch { manageBook.setFinished(book, value) }
    }

    fun resetProgress(book: Book) {
        viewModelScope.launch { manageBook.resetProgress(book.id) }
    }

    fun remove(book: Book) {
        viewModelScope.launch {
            manageBook.remove(book.id)
            _messages.send("«${book.title}» se quitó de la biblioteca. El archivo original no se ha tocado.")
        }
    }

    fun relink(bookId: Long, uri: Uri) {
        viewModelScope.launch {
            val message = when (relinkBook(bookId, uri.toString())) {
                RelinkResult.Success -> "Archivo vinculado de nuevo"
                RelinkResult.Incompatible -> "Ese archivo no coincide con el libro original"
                RelinkResult.NotFound -> "El libro ya no existe en la biblioteca"
                RelinkResult.Failed -> "No se pudo leer el archivo seleccionado"
            }
            _messages.send(message)
        }
    }
}

private fun ImportSummary.toMessage(): String {
    val parts = buildList {
        if (added > 0) add(if (added == 1) "1 libro añadido" else "$added libros añadidos")
        if (duplicates > 0) add(if (duplicates == 1) "1 ya estaba en la biblioteca" else "$duplicates ya estaban en la biblioteca")
        if (unsupported > 0) add(if (unsupported == 1) "1 con formato no compatible" else "$unsupported con formato no compatible")
        if (failed > 0) add(if (failed == 1) "1 no se pudo leer" else "$failed no se pudieron leer")
    }
    var message = parts.joinToString(" · ").ifEmpty { "No se importó ningún libro" }
    if (withoutPersistentAccess > 0) {
        message += ". Aviso: Android no permitió acceso permanente a " +
            (if (withoutPersistentAccess == 1) "1 archivo" else "$withoutPersistentAccess archivos") +
            "; podrías tener que volver a vincular."
    }
    return message
}
