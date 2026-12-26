package com.ebookreader.domain.model

enum class ReaderFont(val label: String) {
    Book("Del libro"),
    Serif("Serif"),
    Sans("Sans"),
    Mono("Monoespaciada"),
    OpenDyslexic("OpenDyslexic"),
    AccessibleDfa("Accessible DfA"),
    IaWriter("iA Writer Duospace"),
}

/** Ajustes de lectura de un EPUB. Valen para toda la app o solo para un libro. */
data class ReaderTypography(
    val fontScale: Double = 1.0,
    val font: ReaderFont = ReaderFont.Book,
    val lineHeight: Double = 1.5,
    val pageMargins: Double = 1.0,
    val paragraphSpacing: Double = 0.0,
    val justify: Boolean = false,
    val scroll: Boolean = false,
    /** true: se respeta el estilo del libro (interlineado, márgenes, etc. no se tocan). */
    val useBookStyles: Boolean = true,
)

enum class HighlightColor(val label: String, val argb: Int) {
    Yellow("Amarillo", 0xFFF2C94C.toInt()),
    Green("Verde", 0xFF6FCF97.toInt()),
    Blue("Azul", 0xFF56CCF2.toInt()),
    Pink("Rosa", 0xFFF2A2C0.toInt());

    companion object {
        fun fromArgb(value: Int): HighlightColor = entries.firstOrNull { it.argb == value } ?: Yellow
    }
}

/** Texto subrayado en un EPUB, con su nota opcional. */
data class Highlight(
    val id: Long,
    val bookId: Long,
    val locatorJson: String,
    val text: String,
    val color: HighlightColor,
    val note: String?,
    val createdAt: Long,
)

data class Bookmark(
    val id: Long,
    val bookId: Long,
    val locatorJson: String,
    val label: String,
    val createdAt: Long,
)

enum class AnnotationType(val label: String) {
    Bookmark("Marcador"),
    Highlight("Subrayado"),
    Note("Nota"),
}

/** Elemento del centro de anotaciones. */
data class AnnotationItem(
    val id: Long,
    val bookId: Long,
    val bookTitle: String,
    val type: AnnotationType,
    val label: String,
    val locatorJson: String,
    val createdAt: Long,
    /** Fragmento subrayado (solo subrayados y notas). */
    val quote: String? = null,
    val note: String? = null,
    val colorArgb: Int? = null,
)

fun List<AnnotationItem>.applyFilters(
    search: String,
    bookId: Long?,
    type: AnnotationType? = null,
): List<AnnotationItem> {
    val needle = search.trim().normalized()
    return filter { item ->
        val matchesType = when (type) {
            null -> true
            AnnotationType.Highlight -> item.type == AnnotationType.Highlight || item.type == AnnotationType.Note
            else -> item.type == type
        }
        (bookId == null || item.bookId == bookId) && matchesType &&
            (needle.isEmpty() ||
                item.label.normalized().contains(needle) ||
                item.bookTitle.normalized().contains(needle) ||
                (item.quote?.normalized()?.contains(needle) == true) ||
                (item.note?.normalized()?.contains(needle) == true))
    }
}

/** Exportación a texto: solo depende del dominio, sin servicios externos. */
object AnnotationExporter {
    fun toMarkdown(items: List<AnnotationItem>, formatDate: (Long) -> String): String = buildString {
        append("# Mis anotaciones\n")
        items.groupBy { it.bookTitle }.forEach { (book, list) ->
            append("\n## ").append(book).append("\n\n")
            list.forEach { item ->
                if (item.type == AnnotationType.Bookmark) {
                    append("- ").append(item.type.label).append(": ").append(item.label)
                    append(" _(").append(formatDate(item.createdAt)).append(")_\n")
                } else {
                    append("- ").append(item.type.label).append(": «").append(item.quote ?: item.label).append("»")
                    append(" _(").append(formatDate(item.createdAt)).append(")_\n")
                    if (!item.note.isNullOrBlank()) append("  - Nota: ").append(item.note).append("\n")
                }
            }
        }
    }

    fun toPlainText(items: List<AnnotationItem>, formatDate: (Long) -> String): String = buildString {
        append("MIS ANOTACIONES\n")
        items.groupBy { it.bookTitle }.forEach { (book, list) ->
            append("\n").append(book).append("\n")
            list.forEach { item ->
                if (item.type == AnnotationType.Bookmark) {
                    append("  - ").append(item.type.label).append(": ").append(item.label)
                } else {
                    append("  - ").append(item.type.label).append(": \"").append(item.quote ?: item.label).append("\"")
                }
                append(" (").append(formatDate(item.createdAt)).append(")\n")
                if (item.type != AnnotationType.Bookmark && !item.note.isNullOrBlank()) {
                    append("      Nota: ").append(item.note).append("\n")
                }
            }
        }
    }
}
