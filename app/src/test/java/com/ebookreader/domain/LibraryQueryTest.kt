package com.ebookreader.domain

import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.BookFormat
import com.ebookreader.domain.model.LibraryCategory
import com.ebookreader.domain.model.LibraryQuery
import com.ebookreader.domain.model.ReadingStatus
import com.ebookreader.domain.model.SortField
import com.ebookreader.domain.model.applyQuery
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryQueryTest {

    private fun book(
        id: Long,
        title: String,
        author: String? = null,
        addedAt: Long = id,
        favorite: Boolean = false,
        finished: Boolean = false,
        progress: Float = 0f,
        lastOpenedAt: Long? = null,
        fileName: String = "$title.epub",
    ) = Book(
        id = id, uri = "content://test/$id", title = title, fileName = fileName,
        format = BookFormat.EPUB, sizeBytes = 100, addedAt = addedAt, author = author,
        lastOpenedAt = lastOpenedAt, isFavorite = favorite, isFinished = finished, progress = progress,
    )

    private val library = listOf(
        book(1, "Cien años de soledad", author = "Gabriel García Márquez", progress = 0.4f, lastOpenedAt = 50),
        book(2, "Ficciones", author = "Jorge Luis Borges", favorite = true, finished = true, lastOpenedAt = 90),
        book(3, "Aura", author = "Carlos Fuentes"),
    )

    @Test
    fun search_ignores_accents_and_case() {
        val result = library.applyQuery(LibraryQuery(search = "garcia marquez"))
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun search_matches_file_name() {
        val result = library.applyQuery(LibraryQuery(search = "ficciones.epub"))
        assertEquals(listOf(2L), result.map { it.id })
    }

    @Test
    fun sort_by_title_ascending() {
        val result = library.applyQuery(LibraryQuery(sortField = SortField.Title, ascending = true))
        assertEquals(listOf(3L, 1L, 2L), result.map { it.id })
    }

    @Test
    fun default_sort_is_newest_first() {
        val result = library.applyQuery(LibraryQuery())
        assertEquals(listOf(3L, 2L, 1L), result.map { it.id })
    }

    @Test
    fun favorites_and_finished_filters() {
        assertEquals(listOf(2L), library.applyQuery(LibraryQuery(category = LibraryCategory.Favorites)).map { it.id })
        assertEquals(listOf(2L), library.applyQuery(LibraryQuery(category = LibraryCategory.Finished)).map { it.id })
    }

    @Test
    fun reading_and_not_started_filters() {
        assertEquals(listOf(1L), library.applyQuery(LibraryQuery(category = LibraryCategory.Reading)).map { it.id })
        assertEquals(listOf(3L), library.applyQuery(LibraryQuery(category = LibraryCategory.NotStarted)).map { it.id })
    }

    @Test
    fun recent_orders_by_last_opened_descending() {
        val result = library.applyQuery(LibraryQuery(category = LibraryCategory.Recent))
        assertEquals(listOf(2L, 1L), result.map { it.id })
    }

    @Test
    fun status_is_derived_from_progress_and_finished_flag() {
        assertEquals(ReadingStatus.Finished, library[1].status)
        assertEquals(ReadingStatus.Reading, library[0].status)
        assertEquals(ReadingStatus.NotStarted, library[2].status)
    }

    @Test
    fun format_filter() {
        val mixed = library + book(4, "Manual").copy(format = BookFormat.PDF)
        assertEquals(listOf(4L), mixed.applyQuery(LibraryQuery(format = BookFormat.PDF)).map { it.id })
        assertEquals(3, mixed.applyQuery(LibraryQuery(format = BookFormat.EPUB)).size)
    }

    @Test
    fun author_filter() {
        assertEquals(listOf(2L), library.applyQuery(LibraryQuery(author = "Jorge Luis Borges")).map { it.id })
    }
}
