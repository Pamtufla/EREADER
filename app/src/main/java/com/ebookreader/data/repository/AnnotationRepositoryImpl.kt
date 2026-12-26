package com.ebookreader.data.repository

import com.ebookreader.data.local.db.AnnotationDao
import com.ebookreader.data.local.db.AnnotationEntity
import com.ebookreader.data.local.db.BookmarkDao
import com.ebookreader.data.local.db.BookmarkEntity
import com.ebookreader.data.local.db.HighlightDao
import com.ebookreader.data.local.db.HighlightEntity
import com.ebookreader.domain.model.AnnotationItem
import com.ebookreader.domain.model.AnnotationType
import com.ebookreader.domain.model.Bookmark
import com.ebookreader.domain.model.Highlight
import com.ebookreader.domain.model.HighlightColor
import com.ebookreader.domain.repository.AnnotationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnnotationRepositoryImpl @Inject constructor(
    private val bookmarkDao: BookmarkDao,
    private val highlightDao: HighlightDao,
    private val annotationDao: AnnotationDao,
) : AnnotationRepository {

    // ---------- Marcadores ----------
    override fun observeBookmarks(bookId: Long): Flow<List<Bookmark>> =
        bookmarkDao.observeByBook(bookId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getBookmark(id: Long): Bookmark? = bookmarkDao.getById(id)?.toDomain()

    override suspend fun addBookmark(bookId: Long, locatorJson: String, label: String): Long =
        bookmarkDao.insert(
            BookmarkEntity(bookId = bookId, locator = locatorJson, label = label, createdAt = System.currentTimeMillis())
        )

    override suspend fun renameBookmark(id: Long, label: String) = bookmarkDao.updateLabel(id, label)

    override suspend fun deleteBookmark(id: Long) = bookmarkDao.delete(id)

    // ---------- Subrayados y notas ----------
    override fun observeHighlights(bookId: Long): Flow<List<Highlight>> =
        combine(highlightDao.observeByBook(bookId), annotationDao.observeByBook(bookId)) { highlights, notes ->
            val byHighlight = notes.filter { it.highlightId != null }.associateBy { it.highlightId }
            highlights.map { it.toDomain(byHighlight[it.id]?.note) }
        }

    override suspend fun getHighlight(id: Long): Highlight? {
        val entity = highlightDao.getById(id) ?: return null
        return entity.toDomain(annotationDao.getByHighlight(id)?.note)
    }

    override suspend fun addHighlight(bookId: Long, locatorJson: String, text: String, color: HighlightColor): Long =
        highlightDao.insert(
            HighlightEntity(
                bookId = bookId,
                locator = locatorJson,
                text = text,
                color = color.argb,
                style = "highlight",
                createdAt = System.currentTimeMillis(),
            )
        )

    override suspend fun setHighlightColor(id: Long, color: HighlightColor) = highlightDao.updateColor(id, color.argb)

    override suspend fun setHighlightNote(highlightId: Long, note: String?) {
        val highlight = highlightDao.getById(highlightId) ?: return
        val clean = note?.trim().orEmpty()
        val existing = annotationDao.getByHighlight(highlightId)
        val now = System.currentTimeMillis()
        when {
            clean.isEmpty() -> annotationDao.deleteByHighlight(highlightId)
            existing == null -> annotationDao.insert(
                AnnotationEntity(
                    bookId = highlight.bookId,
                    highlightId = highlightId,
                    locator = highlight.locator,
                    note = clean,
                    createdAt = now,
                    updatedAt = now,
                )
            )
            else -> annotationDao.updateNote(existing.id, clean, now)
        }
    }

    override suspend fun deleteHighlight(id: Long) {
        annotationDao.deleteByHighlight(id)
        highlightDao.delete(id)
    }

    // ---------- Centro de anotaciones ----------
    override fun observeAnnotations(): Flow<List<AnnotationItem>> =
        combine(
            bookmarkDao.observeAllWithBook(),
            highlightDao.observeAllWithBook(),
            annotationDao.observeAll(),
        ) { bookmarks, highlights, notes ->
            val byHighlight = notes.filter { it.highlightId != null }.associateBy { it.highlightId }
            val bookmarkItems = bookmarks.map { row ->
                AnnotationItem(
                    id = row.bookmark.id,
                    bookId = row.bookmark.bookId,
                    bookTitle = row.bookTitle,
                    type = AnnotationType.Bookmark,
                    label = row.bookmark.label ?: "Marcador",
                    locatorJson = row.bookmark.locator,
                    createdAt = row.bookmark.createdAt,
                )
            }
            val highlightItems = highlights.map { row ->
                val note = byHighlight[row.highlight.id]?.note?.takeIf { it.isNotBlank() }
                AnnotationItem(
                    id = row.highlight.id,
                    bookId = row.highlight.bookId,
                    bookTitle = row.bookTitle,
                    type = if (note != null) AnnotationType.Note else AnnotationType.Highlight,
                    label = row.highlight.text.replace('\n', ' ').trim(),
                    locatorJson = row.highlight.locator,
                    createdAt = row.highlight.createdAt,
                    quote = row.highlight.text.replace('\n', ' ').trim(),
                    note = note,
                    colorArgb = row.highlight.color,
                )
            }
            (bookmarkItems + highlightItems).sortedByDescending { it.createdAt }
        }
}

private fun BookmarkEntity.toDomain() = Bookmark(
    id = id,
    bookId = bookId,
    locatorJson = locator,
    label = label ?: "Marcador",
    createdAt = createdAt,
)

private fun HighlightEntity.toDomain(note: String?) = Highlight(
    id = id,
    bookId = bookId,
    locatorJson = locator,
    text = text,
    color = HighlightColor.fromArgb(color),
    note = note?.takeIf { it.isNotBlank() },
    createdAt = createdAt,
)
