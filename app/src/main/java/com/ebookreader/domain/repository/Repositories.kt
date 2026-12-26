package com.ebookreader.domain.repository

import com.ebookreader.domain.model.Highlight
import com.ebookreader.domain.model.HighlightColor

import com.ebookreader.domain.model.AnnotationItem
import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.Bookmark
import com.ebookreader.domain.model.ReaderTypography
import com.ebookreader.domain.model.GlobalPreferences
import com.ebookreader.domain.model.ImportResult
import com.ebookreader.domain.model.LibraryViewMode
import com.ebookreader.domain.model.ReadingProgress
import com.ebookreader.domain.model.RelinkResult
import com.ebookreader.domain.model.SortField
import com.ebookreader.domain.model.ThemeChoice
import kotlinx.coroutines.flow.Flow

/** Las URIs viajan como String para que el dominio no dependa de Android. */
interface BookRepository {
    fun observeBooks(): Flow<List<Book>>
    fun observeBook(id: Long): Flow<Book?>
    suspend fun refreshAvailability()
    suspend fun import(uri: String): ImportResult
    suspend fun relink(bookId: Long, uri: String): RelinkResult
    suspend fun setFavorite(id: Long, value: Boolean)
    suspend fun setFinished(id: Long, value: Boolean)
    suspend fun resetProgress(id: Long)
    suspend fun markOpened(id: Long)
    suspend fun getBook(id: Long): Book?
    fun observeBookTypography(bookId: Long): Flow<ReaderTypography?>

    /** null elimina los ajustes propios del libro (vuelve a los globales). */
    suspend fun saveBookTypography(bookId: Long, value: ReaderTypography?)
    suspend fun getProgress(bookId: Long): ReadingProgress?
    suspend fun saveProgress(bookId: Long, locatorJson: String, progression: Float, position: Int?)
    suspend fun saveMetadata(bookId: Long, title: String?, author: String?, publisher: String?, isbn: String?, coverPng: ByteArray?)
    suspend fun getBooksWithoutMetadata(): List<Book>

    /** Quita el registro de la biblioteca. Nunca borra el archivo original. */
    suspend fun remove(id: Long)
}

interface PreferencesRepository {
    val preferences: Flow<GlobalPreferences>
    suspend fun setTheme(value: ThemeChoice)
    suspend fun setReduceAnimations(value: Boolean)
    suspend fun setLibraryView(value: LibraryViewMode)
    suspend fun setSort(field: SortField, ascending: Boolean)
    suspend fun setReaderTypography(value: ReaderTypography)
    suspend fun setReaderBrightness(value: Float)
}

interface AnnotationRepository {
    fun observeBookmarks(bookId: Long): Flow<List<Bookmark>>
    fun observeAnnotations(): Flow<List<AnnotationItem>>
    suspend fun getBookmark(id: Long): Bookmark?
    suspend fun addBookmark(bookId: Long, locatorJson: String, label: String): Long
    suspend fun renameBookmark(id: Long, label: String)
    suspend fun deleteBookmark(id: Long)

    fun observeHighlights(bookId: Long): Flow<List<Highlight>>
    suspend fun getHighlight(id: Long): Highlight?
    suspend fun addHighlight(bookId: Long, locatorJson: String, text: String, color: HighlightColor): Long
    suspend fun setHighlightColor(id: Long, color: HighlightColor)

    /** note vacía o null elimina la nota. */
    suspend fun setHighlightNote(highlightId: Long, note: String?)
    suspend fun deleteHighlight(id: Long)
}
