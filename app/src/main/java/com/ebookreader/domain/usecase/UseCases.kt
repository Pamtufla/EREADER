package com.ebookreader.domain.usecase

import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.ImportResult
import com.ebookreader.domain.model.ImportSummary
import com.ebookreader.domain.model.LibraryQuery
import com.ebookreader.domain.model.RelinkResult
import com.ebookreader.domain.model.applyQuery
import com.ebookreader.domain.repository.BookRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

data class LibrarySnapshot(val total: Int, val visible: List<Book>, val authors: List<String>)

class ObserveLibraryUseCase @Inject constructor(private val repository: BookRepository) {
    operator fun invoke(query: Flow<LibraryQuery>): Flow<LibrarySnapshot> =
        combine(repository.observeBooks(), query) { books, q ->
            LibrarySnapshot(
                total = books.size,
                visible = books.applyQuery(q),
                authors = books.mapNotNull { it.author?.takeIf { name -> name.isNotBlank() } }.distinct().sorted(),
            )
        }
}

class ImportBooksUseCase @Inject constructor(private val repository: BookRepository) {
    /** Importa uno a uno; comprueba la cancelación entre archivos para poder detenerse sin dejar nada a medias. */
    suspend operator fun invoke(uris: List<String>, onProgress: (done: Int, total: Int) -> Unit): ImportSummary {
        var summary = ImportSummary()
        uris.forEachIndexed { index, uri ->
            currentCoroutineContext().ensureActive()
            onProgress(index, uris.size)
            summary = when (val result = repository.import(uri)) {
                is ImportResult.Added -> summary.copy(
                    added = summary.added + 1,
                    withoutPersistentAccess = summary.withoutPersistentAccess +
                        if (result.permissionPersisted) 0 else 1,
                )
                is ImportResult.Duplicate -> summary.copy(duplicates = summary.duplicates + 1)
                is ImportResult.Unsupported -> summary.copy(unsupported = summary.unsupported + 1)
                is ImportResult.Failed -> summary.copy(failed = summary.failed + 1)
            }
        }
        onProgress(uris.size, uris.size)
        return summary
    }
}

class RelinkBookUseCase @Inject constructor(private val repository: BookRepository) {
    suspend operator fun invoke(bookId: Long, uri: String): RelinkResult = repository.relink(bookId, uri)
}

class ManageBookUseCase @Inject constructor(private val repository: BookRepository) {
    suspend fun toggleFavorite(book: Book) = repository.setFavorite(book.id, !book.isFavorite)
    suspend fun setFinished(book: Book, value: Boolean) = repository.setFinished(book.id, value)
    suspend fun resetProgress(id: Long) = repository.resetProgress(id)
    suspend fun markOpened(id: Long) = repository.markOpened(id)
    suspend fun remove(id: Long) = repository.remove(id)
    suspend fun refreshAvailability() = repository.refreshAvailability()
}
