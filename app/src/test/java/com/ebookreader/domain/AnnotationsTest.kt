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

    private fun highlight(id: Long, quote: String, note: String? = null) = AnnotationItem(
        id = id, bookId = 10, bookTitle = "Cien años de soledad",
        type = if (note != null) AnnotationType.Note else AnnotationType.Highlight,
        label = quote, locatorJson = "{}", createdAt = id, quote = quote, note = note, colorArgb = 0,
    )

    @Test
    fun type_filter_groups_highlights_and_notes() {
        val all = items + highlight(4, "Muchos años después") + highlight(5, "frente al pelotón", "buena frase")
        assertEquals(listOf(4L, 5L), all.applyFilters("", null, AnnotationType.Highlight).map { it.id })
        assertEquals(listOf(5L), all.applyFilters("", null, AnnotationType.Note).map { it.id })
        assertEquals(listOf(1L, 2L, 3L), all.applyFilters("", null, AnnotationType.Bookmark).map { it.id })
    }

    @Test
    fun search_matches_quote_and_note() {
        val all = items + highlight(4, "Muchos años después") + highlight(5, "frente al pelotón", "buena frase")
        assertEquals(listOf(5L), all.applyFilters("buena frase", null).map { it.id })
        assertEquals(listOf(5L), all.applyFilters("pelotón", null).map { it.id })
    }

    @Test
    fun export_includes_quote_and_note() {
        val all = listOf(highlight(5, "frente al pelotón", "buena frase"))
        val md = AnnotationExporter.toMarkdown(all) { "fecha" }
        assertTrue(md.contains("- Nota: «frente al pelotón» _(fecha)_"))
        assertTrue(md.contains("  - Nota: buena frase"))
        val txt = AnnotationExporter.toPlainText(all) { "fecha" }
        assertTrue(txt.contains("Nota: buena frase"))
    }
}
