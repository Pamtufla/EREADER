package com.ebookreader.domain.model

import java.text.Normalizer

data class LibraryQuery(
    val search: String = "",
    val category: LibraryCategory = LibraryCategory.All,
    val sortField: SortField = SortField.AddedAt,
    val ascending: Boolean = false,
    val format: BookFormat? = null,
    val author: String? = null,
)

private val DiacriticsRegex = Regex("\\p{M}+")

/** Minúsculas y sin acentos, para que "Garcia" encuentre "García". */
internal fun String.normalized(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(DiacriticsRegex, "").lowercase()

/**
 * Busca (título, autor, editorial, ISBN, nombre de archivo), filtra por categoría, formato y autor, y ordena.
 * La categoría "Recientes" siempre ordena por última lectura (más reciente primero).
 */
fun List<Book>.applyQuery(query: LibraryQuery): List<Book> {
    val needle = query.search.trim().normalized()
    val filtered = filter { book ->
        val matchesSearch = needle.isEmpty() ||
            listOfNotNull(book.title, book.author, book.publisher, book.isbn, book.fileName)
                .any { it.normalized().contains(needle) }
        val matchesCategory = when (query.category) {
            LibraryCategory.All -> true
            LibraryCategory.Reading -> book.status == ReadingStatus.Reading
            LibraryCategory.Recent -> book.lastOpenedAt != null
            LibraryCategory.NotStarted -> book.status == ReadingStatus.NotStarted
            LibraryCategory.Finished -> book.status == ReadingStatus.Finished
            LibraryCategory.Favorites -> book.isFavorite
        }
        val matchesFormat = query.format == null || book.format == query.format
        val matchesAuthor = query.author == null || book.author == query.author
        matchesSearch && matchesCategory && matchesFormat && matchesAuthor
    }

    if (query.category == LibraryCategory.Recent) {
        return filtered.sortedByDescending { it.lastOpenedAt ?: 0L }
    }

    val comparator: Comparator<Book> = when (query.sortField) {
        SortField.Title -> compareBy<Book, String>(String.CASE_INSENSITIVE_ORDER) { it.title }
        SortField.Author -> compareBy<Book, String>(String.CASE_INSENSITIVE_ORDER) { it.author ?: "\uFFFF" }
        SortField.AddedAt -> compareBy<Book> { it.addedAt }
        SortField.LastOpened -> compareBy<Book> { it.lastOpenedAt ?: 0L }
        SortField.Progress -> compareBy<Book> { it.progress }
    }
    return filtered.sortedWith(if (query.ascending) comparator else comparator.reversed())
}
