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
)

fun List<AnnotationItem>.applyFilters(search: String, bookId: Long?): List<AnnotationItem> {
    val needle = search.trim().normalized()
    return filter { item ->
        (bookId == null || item.bookId == bookId) &&
            (needle.isEmpty() || item.label.normalized().contains(needle) || item.bookTitle.normalized().contains(needle))
    }
}

/** Exportación a texto: solo depende del dominio, sin servicios externos. */
object AnnotationExporter {
    fun toMarkdown(items: List<AnnotationItem>, formatDate: (Long) -> String): String = buildString {
        append("# Mis anotaciones\n")
        items.groupBy { it.bookTitle }.forEach { (book, list) ->
            append("\n## ").append(book).append("\n\n")
            list.forEach { item ->
                append("- ").append(item.type.label).append(": ").append(item.label)
                append(" _(").append(formatDate(item.createdAt)).append(")_\n")
            }
        }
    }

    fun toPlainText(items: List<AnnotationItem>, formatDate: (Long) -> String): String = buildString {
        append("MIS ANOTACIONES\n")
        items.groupBy { it.bookTitle }.forEach { (book, list) ->
            append("\n").append(book).append("\n")
            list.forEach { item ->
                append("  - ").append(item.type.label).append(": ").append(item.label)
                append(" (").append(formatDate(item.createdAt)).append(")\n")
            }
        }
    }
}
