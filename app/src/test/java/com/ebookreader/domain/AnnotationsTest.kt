package com.ebookreader.domain

import com.ebookreader.domain.model.AnnotationExporter
import com.ebookreader.domain.model.AnnotationItem
import com.ebookreader.domain.model.AnnotationType
import com.ebookreader.domain.model.applyFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnotationsTest {

    private fun item(id: Long, bookId: Long, book: String, label: String, at: Long = id) = AnnotationItem(
        id = id, bookId = bookId, bookTitle = book, type = AnnotationType.Bookmark,
        label = label, locatorJson = "{}", createdAt = at,
    )

    private val items = listOf(
        item(1, 10, "Cien años de soledad", "Capítulo 1 · 5 %"),
        item(2, 10, "Cien años de soledad", "Capítulo 9 · 40 %"),
        item(3, 20, "Ficciones", "Página 12"),
    )

    @Test
    fun filter_by_book() {
        assertEquals(listOf(3L), items.applyFilters("", 20L).map { it.id })
    }

    @Test
    fun search_ignores_accents_and_matches_book_title() {
        assertEquals(listOf(1L, 2L), items.applyFilters("años", null).map { it.id })
        assertEquals(listOf(1L, 2L), items.applyFilters("ANOS", null).map { it.id })
    }

    @Test
    fun search_matches_label() {
        assertEquals(listOf(3L), items.applyFilters("pagina 12", null).map { it.id })
    }

    @Test
    fun markdown_groups_by_book() {
        val text = AnnotationExporter.toMarkdown(items) { "fecha" }
        assertTrue(text.startsWith("# Mis anotaciones"))
        assertTrue(text.contains("## Cien años de soledad"))
        assertTrue(text.contains("## Ficciones"))
        assertTrue(text.contains("- Marcador: Página 12 _(fecha)_"))
    }

    @Test
    fun plain_text_lists_every_item() {
        val text = AnnotationExporter.toPlainText(items) { "fecha" }
        assertEquals(3, text.lines().count { it.trimStart().startsWith("- ") })
    }
}
