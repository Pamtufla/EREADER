package com.ebookreader.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Esquema completo previsto en el prompt maestro. Algunas tablas se usarán en fases posteriores;
 * se crean ahora para que el esquema v1 ya contemple todo el producto y las migraciones futuras sean pequeñas.
 * Los libros se guardan por referencia (uri), nunca como binarios.
 */
@Entity(
    tableName = "books",
    indices = [Index(value = ["uri"], unique = true), Index(value = ["fingerprint"])],
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val fileName: String,
    val title: String,
    val author: String? = null,
    val publisher: String? = null,
    val isbn: String? = null,
    val format: String,
    val sizeBytes: Long,
    val fingerprint: String,
    val addedAt: Long,
    val lastOpenedAt: Long? = null,
    val isFavorite: Boolean = false,
    val isFinished: Boolean = false,
    val customOrder: Int = 0,
    val permissionPersisted: Boolean,
    val metadataExtracted: Boolean = false,
    val coverPath: String? = null,
)

@Entity(
    tableName = "reading_progress",
    foreignKeys = [ForeignKey(BookEntity::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE)],
)
data class ReadingProgressEntity(
    @PrimaryKey val bookId: Long,
    val locator: String?,
    val progression: Float,
    val pageIndex: Int?,
    val updatedAt: Long,
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [ForeignKey(BookEntity::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("bookId")],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val locator: String,
    val label: String?,
    val createdAt: Long,
)

@Entity(
    tableName = "highlights",
    foreignKeys = [ForeignKey(BookEntity::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("bookId")],
)
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val locator: String,
    val text: String,
    val color: Int,
    val style: String,
    val createdAt: Long,
)

@Entity(
    tableName = "annotations",
    foreignKeys = [ForeignKey(BookEntity::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("bookId")],
)
data class AnnotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val highlightId: Long?,
    val locator: String,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sortOrder: Int,
    val coverBookId: Long?,
    val createdAt: Long,
)

@Entity(
    tableName = "collection_books",
    primaryKeys = ["collectionId", "bookId"],
    foreignKeys = [
        ForeignKey(CollectionEntity::class, ["id"], ["collectionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(BookEntity::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("bookId")],
)
data class CollectionBookEntity(
    val collectionId: Long,
    val bookId: Long,
    val position: Int,
)

/** Preferencias de lectura por libro (JSON versionado); las globales viven en DataStore. */
@Entity(
    tableName = "reading_preferences",
    foreignKeys = [ForeignKey(BookEntity::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE)],
)
data class ReadingPreferencesEntity(
    @PrimaryKey val bookId: Long,
    val settingsJson: String,
)

@Entity(
    tableName = "reading_sessions",
    foreignKeys = [ForeignKey(BookEntity::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("bookId")],
)
data class ReadingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val startedAt: Long,
    val endedAt: Long,
    val activeSeconds: Int,
    val pagesRead: Int,
)

@Entity(tableName = "reading_goals")
data class ReadingGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val target: Int,
    val createdAt: Long,
)

@Entity(tableName = "custom_fonts")
data class CustomFontEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val filePath: String,
    val createdAt: Long,
)

@Entity(
    tableName = "ocr_documents",
    foreignKeys = [ForeignKey(BookEntity::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE)],
)
data class OcrDocumentEntity(
    @PrimaryKey val bookId: Long,
    val status: String,
    val language: String?,
    val updatedAt: Long,
)

@Entity(
    tableName = "ocr_pages",
    foreignKeys = [ForeignKey(BookEntity::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["bookId", "pageIndex"], unique = true)],
)
data class OcrPageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val pageIndex: Int,
    val text: String,
    val regionsJson: String?,
    val status: String,
)

@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val destination: String,
    val sizeBytes: Long,
    val success: Boolean,
    val formatVersion: Int,
)

/** Libro + su progreso (si existe), para la biblioteca. */
data class BookWithProgress(
    @Embedded val book: BookEntity,
    @Relation(parentColumn = "id", entityColumn = "bookId") val progressRow: ReadingProgressEntity?,
)

/** Marcador + título del libro, para el centro de anotaciones. */
data class BookmarkWithBook(
    @Embedded val bookmark: BookmarkEntity,
    val bookTitle: String,
)

/** Subrayado + título del libro, para el centro de anotaciones. */
data class HighlightWithBook(
    @Embedded val highlight: HighlightEntity,
    val bookTitle: String,
)
