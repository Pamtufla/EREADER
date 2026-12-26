package com.ebookreader.data.reader

import android.graphics.Bitmap
import com.ebookreader.di.ApplicationScope
import com.ebookreader.domain.repository.BookRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.cover
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Extrae título, autor, editorial, ISBN y portada reales de cada libro.
 * Se ejecuta en segundo plano tras importar (y al abrir la app) para que la biblioteca muestre
 * portadas sin tener que abrir cada libro. Nunca modifica el documento original.
 */
@Singleton
class MetadataExtractor @Inject constructor(
    private val engine: ReaderEngine,
    private val repository: BookRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val lock = Mutex()

    fun launchPending() {
        scope.launch { runPending() }
    }

    private suspend fun runPending() {
        if (!lock.tryLock()) return // ya hay una pasada en marcha
        try {
            for (book in repository.getBooksWithoutMetadata()) {
                val result = runCatching { engine.open(book.uri) }.getOrNull()
                if (result is OpenResult.Success) {
                    try {
                        extract(book.id, result.publication)
                    } finally {
                        runCatching { result.publication.close() }
                    }
                }
            }
        } finally {
            lock.unlock()
        }
    }

    suspend fun extract(bookId: Long, pub: Publication) {
        runCatching {
            val metadata = pub.metadata
            val author = metadata.authors.firstOrNull()?.let { "${it.name}" }
            val publisher = metadata.publishers.firstOrNull()?.let { "${it.name}" }
            val isbn = metadata.identifier?.let { raw ->
                val digits = raw.filter { ch -> ch.isDigit() || ch == 'X' || ch == 'x' }
                if (raw.contains("isbn", ignoreCase = true) && (digits.length == 10 || digits.length == 13)) digits else null
            }
            val cover = pub.cover()?.let { bitmap ->
                withContext(Dispatchers.IO) {
                    ByteArrayOutputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
                        out.toByteArray()
                    }
                }
            }
            repository.saveMetadata(bookId, metadata.title, author, publisher, isbn, cover)
        }
    }
}
