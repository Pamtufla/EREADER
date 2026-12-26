package com.ebookreader.data.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.ebookreader.domain.model.BookFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** Todo el acceso a documentos del usuario (Storage Access Framework) pasa por aquí. Solo lectura. */
@Singleton
class DocumentAccess @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    data class Info(val displayName: String, val sizeBytes: Long, val mimeType: String?)

    private val resolver get() = context.contentResolver

    fun query(uri: Uri): Info? = runCatching {
        resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null, null, null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            Info(
                displayName = (if (nameIndex >= 0) cursor.getString(nameIndex) else null) ?: "libro",
                sizeBytes = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else -1L,
                mimeType = resolver.getType(uri),
            )
        }
    }.getOrNull()

    /**
     * Pide el permiso persistente y comprueba que Android lo haya registrado de verdad:
     * no todos los proveedores de documentos lo permiten.
     */
    fun takePersistablePermission(uri: Uri): Boolean = try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }
    } catch (e: SecurityException) {
        false
    } catch (e: IllegalArgumentException) {
        false
    }

    fun releasePermission(uri: Uri) {
        runCatching { resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    /** Detecta el formato por su firma real (no solo por el nombre). */
    fun detectFormat(uri: Uri, info: Info): BookFormat? = runCatching {
        val head = ByteArray(5)
        val read = resolver.openInputStream(uri)?.use { stream ->
            var total = 0
            while (total < head.size) {
                val n = stream.read(head, total, head.size - total)
                if (n < 0) break
                total += n
            }
            total
        } ?: 0
        if (read < 4) return@runCatching null

        val isPdf = read >= 5 && head[0] == '%'.code.toByte() && head[1] == 'P'.code.toByte() &&
            head[2] == 'D'.code.toByte() && head[3] == 'F'.code.toByte() && head[4] == '-'.code.toByte()
        val isZip = head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte() &&
            head[2] == 3.toByte() && head[3] == 4.toByte()
        val looksEpub = info.displayName.endsWith(".epub", ignoreCase = true) ||
            info.mimeType == "application/epub+zip"

        when {
            isPdf -> BookFormat.PDF
            isZip && looksEpub -> BookFormat.EPUB
            else -> null
        }
    }.getOrNull()

    /** Huella: tamaño + SHA-256 de los primeros 256 KB. Sirve para detectar duplicados y revincular. */
    fun fingerprint(uri: Uri, sizeBytes: Long): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        val stream = resolver.openInputStream(uri) ?: return@runCatching null
        stream.use { input ->
            val buffer = ByteArray(8192)
            var remaining = 256 * 1024
            while (remaining > 0) {
                val n = input.read(buffer, 0, minOf(buffer.size, remaining))
                if (n < 0) break
                digest.update(buffer, 0, n)
                remaining -= n
            }
        }
        digest.update(sizeBytes.toString().toByteArray())
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    /** Escribe texto en un documento elegido por el usuario (por ejemplo, al exportar anotaciones). */
    fun writeText(uri: Uri, text: String): Boolean = runCatching {
        val stream = resolver.openOutputStream(uri, "wt") ?: return@runCatching false
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        true
    }.getOrDefault(false)

    /** Comprobación ligera: ¿el proveedor todavía conoce el documento y tenemos acceso? */
    fun isAccessible(uri: Uri): Boolean = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { it.moveToFirst() } == true
    }.getOrDefault(false)
}
