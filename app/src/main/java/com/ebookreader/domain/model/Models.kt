package com.ebookreader.domain.model

enum class BookFormat(val label: String) {
    EPUB("EPUB"),
    PDF("PDF"),
}

enum class ReadingStatus { NotStarted, Reading, Finished }

/** Estado del archivo original (la app lee los libros por referencia, no los copia). */
enum class FileAvailability { Checking, Available, Unavailable }

data class Book(
    val id: Long,
    val uri: String,
    val title: String,
    val fileName: String,
    val format: BookFormat,
    val sizeBytes: Long,
    val addedAt: Long,
    val author: String? = null,
    val publisher: String? = null,
    val isbn: String? = null,
    val lastOpenedAt: Long? = null,
    val isFavorite: Boolean = false,
    val isFinished: Boolean = false,
    val progress: Float = 0f,
    val availability: FileAvailability = FileAvailability.Checking,
    val coverPath: String? = null,
    val metadataExtracted: Boolean = false,
) {
    val status: ReadingStatus
        get() = when {
            isFinished -> ReadingStatus.Finished
            progress > 0f -> ReadingStatus.Reading
            else -> ReadingStatus.NotStarted
        }
}

enum class LibraryCategory(val label: String) {
    All("Todos"),
    Reading("Leyendo"),
    Recent("Recientes"),
    NotStarted("Sin empezar"),
    Finished("Terminados"),
    Favorites("Favoritos"),
}

enum class SortField(val label: String) {
    Title("Título"),
    Author("Autor"),
    AddedAt("Fecha de incorporación"),
    LastOpened("Última lectura"),
    Progress("Progreso"),
}

enum class LibraryViewMode(val label: String) {
    Grid("Cuadrícula"),
    Rows("Lista"),
}

enum class ThemeChoice { System, Light, Dark, Sepia }

data class GlobalPreferences(
    val theme: ThemeChoice = ThemeChoice.System,
    val reduceAnimations: Boolean = false,
    val libraryView: LibraryViewMode = LibraryViewMode.Grid,
    val sortField: SortField = SortField.AddedAt,
    val sortAscending: Boolean = false,
    val readerTypography: ReaderTypography = ReaderTypography(),
    /** Brillo del lector (0.05 a 1.0). Un valor negativo usa el brillo del sistema. */
    val readerBrightness: Float = -1f,
)

/** Última posición de lectura. El localizador se guarda como JSON del motor de lectura. */
data class ReadingProgress(
    val bookId: Long,
    val locatorJson: String?,
    val progression: Float,
    val position: Int?,
    val updatedAt: Long,
)
