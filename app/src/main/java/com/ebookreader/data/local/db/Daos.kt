package com.ebookreader.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Transaction
    @Query("SELECT * FROM books")
    fun observeAll(): Flow<List<BookWithProgress>>

    @Transaction
    @Query("SELECT * FROM books WHERE id = :id")
    fun observeById(id: Long): Flow<BookWithProgress?>

    @Query("SELECT * FROM books")
    suspend fun getAll(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getById(id: Long): BookEntity?

    @Query("SELECT * FROM books WHERE uri = :uri LIMIT 1")
    suspend fun findByUri(uri: String): BookEntity?

    @Query("SELECT * FROM books WHERE fingerprint = :fingerprint LIMIT 1")
    suspend fun findByFingerprint(fingerprint: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(book: BookEntity): Long

    @Query("UPDATE books SET isFavorite = :value WHERE id = :id")
    suspend fun setFavorite(id: Long, value: Boolean)

    @Query("UPDATE books SET isFinished = :value WHERE id = :id")
    suspend fun setFinished(id: Long, value: Boolean)

    @Query("UPDATE books SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun markOpened(id: Long, timestamp: Long)

    @Query("UPDATE books SET uri = :uri, fileName = :fileName, permissionPersisted = :persisted WHERE id = :id")
    suspend fun relink(id: Long, uri: String, fileName: String, persisted: Boolean)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun delete(id: Long)

    @Transaction
    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getWithProgress(id: Long): BookWithProgress?

    @Query("UPDATE books SET title = :title, author = :author, publisher = :publisher, coverPath = :coverPath, metadataExtracted = 1 WHERE id = :id")
    suspend fun updateMetadata(id: Long, title: String, author: String?, publisher: String?, coverPath: String?)
}

@Dao
interface ProgressDao {
    @Upsert
    suspend fun upsert(progress: ReadingProgressEntity)

    @Query("DELETE FROM reading_progress WHERE bookId = :bookId")
    suspend fun delete(bookId: Long)

    @Query("SELECT * FROM reading_progress WHERE bookId = :bookId")
    suspend fun get(bookId: Long): ReadingProgressEntity?
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun observeByBook(bookId: Long): Flow<List<BookmarkEntity>>

    @Query(
        "SELECT bookmarks.*, books.title AS bookTitle FROM bookmarks " +
            "INNER JOIN books ON books.id = bookmarks.bookId ORDER BY bookmarks.createdAt DESC"
    )
    fun observeAllWithBook(): Flow<List<BookmarkWithBook>>

    @Query("SELECT * FROM bookmarks WHERE id = :id")
    suspend fun getById(id: Long): BookmarkEntity?

    @Insert
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("UPDATE bookmarks SET label = :label WHERE id = :id")
    suspend fun updateLabel(id: Long, label: String)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ReadingPreferencesDao {
    @Query("SELECT * FROM reading_preferences WHERE bookId = :bookId")
    fun observe(bookId: Long): Flow<ReadingPreferencesEntity?>

    @Upsert
    suspend fun upsert(entity: ReadingPreferencesEntity)

    @Query("DELETE FROM reading_preferences WHERE bookId = :bookId")
    suspend fun delete(bookId: Long)
}
