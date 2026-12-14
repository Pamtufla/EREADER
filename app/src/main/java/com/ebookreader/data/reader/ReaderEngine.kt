package com.ebookreader.data.reader

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.readium.adapters.pdfium.document.PdfiumDocumentFactory
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.AbsoluteUrl
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser
import javax.inject.Inject
import javax.inject.Singleton

sealed interface OpenResult {
    data class Success(val publication: Publication) : OpenResult
    data class Failure(val message: String) : OpenResult
}

/** Abre libros (EPUB y PDF) con Readium, leyendo directamente desde la URI del documento original. */
@Singleton
class ReaderEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    // DefaultHttpClient no se usa para libros locales; la app no tiene permiso de Internet.
    private val httpClient = DefaultHttpClient()
    private val assetRetriever = AssetRetriever(
        contentResolver = context.contentResolver,
        httpClient = httpClient,
    )
    private val publicationOpener = PublicationOpener(
        publicationParser = DefaultPublicationParser(
            context,
            httpClient = httpClient,
            assetRetriever = assetRetriever,
            pdfFactory = PdfiumDocumentFactory(context),
        )
    )

    suspend fun open(uri: String): OpenResult = withContext(Dispatchers.IO) {
        val url = AbsoluteUrl(uri)
            ?: return@withContext OpenResult.Failure("La ubicación del archivo no es válida.")

        val asset = assetRetriever.retrieve(url).getOrElse {
            return@withContext OpenResult.Failure(
                "No se pudo acceder al archivo. Puede que se haya movido o eliminado."
            )
        }

        val publication = publicationOpener.open(asset, allowUserInteraction = false).getOrElse { error ->
            asset.close()
            return@withContext OpenResult.Failure("No se pudo abrir el libro: ${error.message}")
        }
        OpenResult.Success(publication)
    }
}
