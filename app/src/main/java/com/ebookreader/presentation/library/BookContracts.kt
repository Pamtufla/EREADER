package com.ebookreader.presentation.library

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts

/** Tipos que ofrecemos al selector; algunos proveedores etiquetan los EPUB como octet-stream, así que se valida el contenido al importar. */
val BookMimeTypes = arrayOf("application/epub+zip", "application/pdf", "application/octet-stream")

/** Selección múltiple pidiendo explícitamente acceso persistente (lectura). */
class OpenBooksContract : ActivityResultContracts.OpenMultipleDocuments() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        )
}

/** Selección de un solo archivo (para volver a vincular), también con acceso persistente. */
class OpenBookContract : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        )
}
