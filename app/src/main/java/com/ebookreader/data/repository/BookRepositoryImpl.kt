package com.ebookreader.data.repository

import com.ebookreader.data.local.db.BookWithProgress

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.ebookreader.data.local.db.AppDatabase
import com.ebookreader.data.local.db.BookDao
import com.ebookreader.data.local.db.BookEntity
import com.ebookreader.data.local.db.ProgressDao
import com.ebookreader.data.local.db.ReadingPreferencesDao
import com.ebookreader.data.local.db.ReadingPreferencesEntity
import com.ebookreader.data.local.TypographyCodec
import com.ebookreader.data.local.db.ReadingProgressEntity
import com.ebookreader.data.local.db.toDomain
import com.ebookreader.data.storage.DocumentAccess
import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.FileAvailability
import com.ebookreader.domain.model.ImportResult
import com.ebookreader.domain.model.ReaderTypography
import com.ebookreader.domain.model.ReadingProgress
import com.ebookreader.domain.model.RelinkResult
import com.ebookreader.domain.repository.BookRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val bookDao: BookDao,
    private val progressDao: ProgressDao,
    private val readingPreferencesDao: ReadingPreferencesDao,
    private val access: DocumentAccess,
) : BookRepository {

    /** Disponibilidad de cada archivo original; se comprueba al abrir la app, no se guarda en disco. */
    private val availability = MutableStateFlow<Map<Long, FileAvailability>>(emptyMap())

    override fun observeBooks(): Flow<List<Book>> =
        combine(bookDao.observeAll(), availability) { rows, map ->
            rows.map { it.toDomain(map[it.book.id] ?: FileAvailability.Checking) }
        }

    override fun observeBook(id: Long): Flow<Book?> =
        combine(bookDao.observeById(id), availability) { row, map ->
            row?.toDomain(map[row.book.id] ?: FileAvailability.Checking)
        }

    override suspend fun refreshAvailability() = withContext(Dispatchers.IO) {
        val result = HashMap<Long, FileAvailability>()
        for (book in bookDao.getAll()) {
            result[book.id] = if (access.isAccessible(Uri.parse(book.uri))) {
                FileAvailability.Available
            } else {
                FileAvailability.Unavailable
            }
        }
        availability.value = result
    }

    override suspend fun import(uri: String): ImportResult = withContext(Dispatchers.IO) {
        val parsed = Uri.parse(uri)
        bookDao.findByUri(uri)?.let { return@withContext ImportResult.Duplicate(it.title) }

        val info = access.query(parsed)
            ?: return@withContext ImportResult.Failed(uri.substringAfterLast('/'))
        val format = access.detectFormat(parsed, info)
            ?: return@withContext ImportResult.Unsupported(info.displayName)
        val fingerprint = access.fingerprint(parsed, info.sizeBytes)
            ?: return@withContext ImportResult.Failed(info.displayName)
        bookDao.findByFingerprint(fingerprint)?.let { return@withContext ImportResult.Duplicate(it.title) }

        val persisted = access.takePersistablePermission(parsed)
        // El título provisional sale del nombre del archivo; los metadatos reales llegan con el motor de lectura.
        val title = info.displayName.substringBeforeLast('.').replace('_', ' ').trim()
            .ifEmpty { info.displayName }

        val id = bookDao.insert(
            BookEntity(
                uri = uri,
                fileName = info.displayName,
                title = title,
                format = format.name,
                sizeBytes = info.sizeBytes,
                fingerprint = fingerprint,
                addedAt = System.currentTimeMillis(),
                permissionPersisted = persisted,
            )
        )
        availability.update { it + (id to FileAvailability.Available) }
        ImportResult.Added(title, persisted)
    }

    override suspend fun relink(bookId: Long, uri: String): RelinkResult = withContext(Dispatchers.IO) {
        val book = bookDao.getById(bookId) ?: return@withContext RelinkResult.NotFound
        val parsed = Uri.parse(uri)
        val info = access.query(parsed) ?: return@withContext RelinkResult.Failed
        val format = access.detectFormat(parsed, info) ?: return@withContext RelinkResult.Incompatible
        if (format.name != book.format) return@withContext RelinkResult.Incompatible
        val fingerprint = access.fingerprint(parsed, info.sizeBytes) ?: return@withContext RelinkResult.Failed
        if (fingerprint != book.fingerprint) return@withContext RelinkResult.Incompatible

        val persisted = access.takePersistablePermission(parsed)
        bookDao.relink(bookId, uri, info.displayName, persisted)
        if (book.uri != uri) access.releasePermission(Uri.parse(book.uri))
        availability.update { it + (bookId to FileAvailability.Available) }
        RelinkResult.Success
    }

    override suspend fun setFavorite(id: Long, value: Boolean) = bookDao.setFavorite(id, value)

    override suspend fun setFinished(id: Long, value: Boolean) = bookDao.setFinished(id, value)

    override suspend fun markOpened(id: Long) = bookDao.markOpened(id, System.currentTimeMillis())

    override suspend fun resetProgress(id: Long) {
        db.withTransaction {
            progressDao.delete(id)
            bookDao.setFinished(id, false)
        }
    }

    override suspend fun remove(id: Long) = withContext(Dispatchers.IO) {
        val book = bookDao.getById(id) ?: return@withContext
        bookDao.delete(id) // borra en cascada progreso, marcadores y anotaciones; el archivo original NO se toca
        book.coverPath?.let { runCatching { File(it).delete() } }
        access.releasePermission(Uri.parse(book.uri))
        availability.update { it - id }
    }

    override suspend fun getBook(id: Long): Book? = withContext(Dispatchers.IO) {
        bookDao.getWithProgress(id)?.toDomain(availability.value[id] ?: FileAvailability.Checking)
    }

    override suspend fun getProgress(bookId: Long): ReadingProgress? = withContext(Dispatchers.IO) {
        progressDao.get(bookId)?.let {
            ReadingProgress(it.bookId, it.locator, it.progression, it.pageIndex, it.updatedAt)
        }
    }

    override suspend fun saveProgress(bookId: Long, locatorJson: String, progression: Float, position: Int?) =
        withContext(Dispatchers.IO) {
            progressDao.upsert(
                ReadingProgressEntity(
                    bookId = bookId,
                    locator = locatorJson,
                    progression = progression.coerceIn(0f, 1f),
                    pageIndex = position,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }

    override suspend fun saveMetadata(
        bookId: Long,
        title: String?,
        author: String?,
        publisher: String?,
        isbn: String?,
        coverPng: ByteArray?,
    ) = withContext(Dispatchers.IO) {
        val existing = bookDao.getById(bookId) ?: return@withContext
        val coverPath = coverPng?.let { bytes ->
            val dir = File(context.filesDir, "covers").apply { mkdirs() }
            File(dir, "$bookId.png").also { it.writeBytes(bytes) }.absolutePath
        }
        bookDao.updateMetadata(
            id = bookId,
            title = title?.takeIf { it.isNotBlank() } ?: existing.title,
            author = author,
            publisher = publisher,
            isbn = isbn,
            coverPath = coverPath,
        )
    }

    override fun observeBookTypography(bookId: Long): Flow<ReaderTypography?> =
        readingPreferencesDao.observe(bookId).map { entity -> entity?.let { TypographyCodec.decode(it.settingsJson) } }

    override suspend fun saveBookTypography(bookId: Long, value: ReaderTypography?) = withContext(Dispatchers.IO) {
        if (value == null) {
            readingPreferencesDao.delete(bookId)
        } else {
            readingPreferencesDao.upsert(ReadingPreferencesEntity(bookId, TypographyCodec.encode(value)))
        }
    }

    override suspend fun getBooksWithoutMetadata(): List<Book> = withContext(Dispatchers.IO) {
        bookDao.getPendingMetadata().map { BookWithProgress(it, null).toDomain(FileAvailability.Checking) }
    }
}
