package com.ebookreader.data.local.db

import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.BookFormat
import com.ebookreader.domain.model.FileAvailability

fun BookWithProgress.toDomain(availability: FileAvailability): Book = Book(
    id = book.id,
    uri = book.uri,
    title = book.title,
    fileName = book.fileName,
    format = runCatching { BookFormat.valueOf(book.format) }.getOrDefault(BookFormat.EPUB),
    sizeBytes = book.sizeBytes,
    addedAt = book.addedAt,
    author = book.author,
    publisher = book.publisher,
    isbn = book.isbn,
    lastOpenedAt = book.lastOpenedAt,
    isFavorite = book.isFavorite,
    isFinished = book.isFinished,
    progress = progressRow?.progression ?: 0f,
    availability = availability,
    coverPath = book.coverPath,
    metadataExtracted = book.metadataExtracted,
)
