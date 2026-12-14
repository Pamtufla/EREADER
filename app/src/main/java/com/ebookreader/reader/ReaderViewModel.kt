package com.ebookreader.reader

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ebookreader.data.reader.OpenResult
import com.ebookreader.data.reader.ReaderEngine
import com.ebookreader.di.ApplicationScope
import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.GlobalPreferences
import com.ebookreader.domain.model.ThemeChoice
import com.ebookreader.domain.repository.BookRepository
import com.ebookreader.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

@HiltViewModel
class ReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookRepository,
    private val engine: ReaderEngine,
    private val preferencesRepository: PreferencesRepository,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {

    private val bookId: Long = savedStateHandle.get<Long>("bookId") ?: -1L
    private var publication: Publication? = null

    private val _state = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    val preferences: StateFlow<GlobalPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GlobalPreferences())

    init {
        viewModelScope.launch { open() }
    }

    private suspend fun open() {
        val book = repository.getBook(bookId)
        if (book == null) {
            _state.value = ReaderUiState.Error("Este libro ya no está en la biblioteca.")
            return
        }
        when (val result = engine.open(book.uri)) {
            is OpenResult.Failure -> _state.value = ReaderUiState.Error(result.message)
            is OpenResult.Success -> {
                publication = result.publication
                if (!book.metadataExtracted) extractMetadata(result.publication)
                val locator = repository.getProgress(bookId)?.locatorJson?.let { json ->
                    runCatching { Locator.fromJSON(JSONObject(json)) }.getOrNull()
                }
                _state.value = ReaderUiState.Ready(book, result.publication, locator)
            }
        }
    }

    /** Primera apertura: título, autor, editorial y portada reales del libro. */
    private suspend fun extractMetadata(pub: Publication) {
        runCatching {
            val metadata = pub.metadata
            val author = metadata.authors.firstOrNull()?.let { "${it.name}" }
            val publisher = metadata.publishers.firstOrNull()?.let { "${it.name}" }
            val cover = pub.cover()?.let { bitmap ->
                withContext(Dispatchers.IO) {
                    ByteArrayOutputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
                        out.toByteArray()
                    }
                }
            }
            repository.saveMetadata(bookId, metadata.title, author, publisher, cover)
        }
    }

    /** Se guarda en un ámbito de aplicación: no se pierde si la pantalla se cierra justo después. */
    fun saveProgress(locator: Locator) {
        val json = locator.toJSON().toString()
        val progression = (locator.locations.totalProgression ?: 0.0).toFloat()
        val position = locator.locations.position
        appScope.launch {
            runCatching { repository.saveProgress(bookId, json, progression, position) }
        }
    }

    fun setTheme(value: ThemeChoice) {
        viewModelScope.launch { preferencesRepository.setTheme(value) }
    }

    fun setFontScale(value: Double) {
        viewModelScope.launch { preferencesRepository.setReaderFontScale(value) }
    }

    fun setScroll(value: Boolean) {
        viewModelScope.launch { preferencesRepository.setReaderScroll(value) }
    }

    fun onBookRemoved() {
        viewModelScope.launch { repository.remove(bookId) }
    }

    override fun onCleared() {
        runCatching { publication?.close() }
        super.onCleared()
    }
}
