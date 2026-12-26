package com.ebookreader.presentation.annotations

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ebookreader.data.storage.DocumentAccess
import com.ebookreader.domain.model.AnnotationExporter
import com.ebookreader.domain.model.AnnotationItem
import com.ebookreader.domain.model.AnnotationType
import com.ebookreader.domain.model.applyFilters
import com.ebookreader.domain.repository.AnnotationRepository
import com.ebookreader.presentation.common.formatDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class AnnotationsUiState(
    val items: List<AnnotationItem> = emptyList(),
    val total: Int = 0,
    val books: List<Pair<Long, String>> = emptyList(),
    val bookFilter: Long? = null,
    val typeFilter: AnnotationType? = null,
)

@HiltViewModel
class AnnotationsViewModel @Inject constructor(
    private val repository: AnnotationRepository,
    private val documentAccess: DocumentAccess,
) : ViewModel() {

    private val search = MutableStateFlow("")
    private val bookFilter = MutableStateFlow<Long?>(null)
    private val typeFilter = MutableStateFlow<AnnotationType?>(null)

    val currentSearch: String get() = search.value

    val state: StateFlow<AnnotationsUiState> = combine(
        repository.observeAnnotations(), search, bookFilter, typeFilter,
    ) { all, text, book, type ->
        AnnotationsUiState(
            items = all.applyFilters(text, book, type),
            total = all.size,
            books = all.map { it.bookId to it.bookTitle }.distinct(),
            bookFilter = book,
            typeFilter = type,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnnotationsUiState())

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    fun onSearchChange(value: String) { search.value = value }
    fun onBookFilter(bookId: Long?) { bookFilter.value = bookId }
    fun onTypeFilter(type: AnnotationType?) { typeFilter.value = type }

    fun renameBookmark(id: Long, label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { repository.renameBookmark(id, clean) }
    }

    fun setNote(highlightId: Long, note: String) {
        viewModelScope.launch { repository.setHighlightNote(highlightId, note) }
    }

    fun delete(item: AnnotationItem) {
        viewModelScope.launch {
            if (item.type == AnnotationType.Bookmark) {
                repository.deleteBookmark(item.id)
                _messages.send("Marcador eliminado")
            } else {
                repository.deleteHighlight(item.id)
                _messages.send("Subrayado eliminado")
            }
        }
    }

    /** Exporta lo que se ve en pantalla (respeta la búsqueda y los filtros). */
    fun export(uri: Uri, markdown: Boolean) {
        viewModelScope.launch {
            val items = state.value.items
            val text = if (markdown) {
                AnnotationExporter.toMarkdown(items, ::formatDate)
            } else {
                AnnotationExporter.toPlainText(items, ::formatDate)
            }
            val ok = withContext(Dispatchers.IO) { documentAccess.writeText(uri, text) }
            _messages.send(if (ok) "Anotaciones exportadas" else "No se pudo guardar el archivo")
        }
    }
}
