package com.ebookreader.data.repository

import com.ebookreader.data.local.db.BookmarkDao
import com.ebookreader.data.local.db.BookmarkEntity
import com.ebookreader.domain.model.AnnotationItem
import com.ebookreader.domain.model.AnnotationType
import com.ebookreader.domain.model.Bookmark
import com.ebookreader.domain.repository.AnnotationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnnotationRepositoryImpl @Inject constructor(
    private val dao: BookmarkDao,
) : AnnotationRepository {

    override fun observeBookmarks(bookId: Long): Flow<List<Bookmark>> =
        dao.observeByBook(bookId).map { rows -> rows.map { it.toDomain() } }

    override fun observeAnnotations(): Flow<List<AnnotationItem>> =
        dao.observeAllWithBook().map { rows ->
            rows.map { row ->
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
        }

    override suspend fun getBookmark(id: Long): Bookmark? = dao.getById(id)?.toDomain()

    override suspend fun addBookmark(bookId: Long, locatorJson: String, label: String): Long =
        dao.insert(
            BookmarkEntity(
                bookId = bookId,
                locator = locatorJson,
                label = label,
                createdAt = System.currentTimeMillis(),
            )
        )

    override suspend fun renameBookmark(id: Long, label: String) = dao.updateLabel(id, label)

    override suspend fun deleteBookmark(id: Long) = dao.delete(id)
}

private fun BookmarkEntity.toDomain() = Bookmark(
    id = id,
    bookId = bookId,
    locatorJson = locator,
    label = label ?: "Marcador",
    createdAt = createdAt,
)
