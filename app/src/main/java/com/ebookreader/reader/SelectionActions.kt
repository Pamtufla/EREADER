package com.ebookreader.reader

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import com.ebookreader.domain.model.HighlightColor

object SelectionMenu {
    const val YELLOW = 10
    const val GREEN = 11
    const val BLUE = 12
    const val PINK = 13
    const val NOTE = 20
    const val DEFINE = 21
    const val COPY = 22
    const val SHARE = 23

    fun colorFor(id: Int): HighlightColor? = when (id) {
        YELLOW -> HighlightColor.Yellow
        GREEN -> HighlightColor.Green
        BLUE -> HighlightColor.Blue
        PINK -> HighlightColor.Pink
        else -> null
    }
}

/** Menú propio que sustituye al de selección de texto del EPUB: subrayar, nota, diccionario, copiar y compartir. */
class SelectionMenuCallback(
    private val onAction: (itemId: Int, mode: ActionMode) -> Unit,
) : ActionMode.Callback {

    override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
        menu.clear()
        add(menu, SelectionMenu.YELLOW, "Amarillo", true)
        add(menu, SelectionMenu.GREEN, "Verde", true)
        add(menu, SelectionMenu.BLUE, "Azul", true)
        add(menu, SelectionMenu.PINK, "Rosa", true)
        add(menu, SelectionMenu.NOTE, "Nota", true)
        add(menu, SelectionMenu.DEFINE, "Diccionario", false)
        add(menu, SelectionMenu.COPY, "Copiar", false)
        add(menu, SelectionMenu.SHARE, "Compartir", false)
        return true
    }

    private fun add(menu: Menu, id: Int, title: String, visible: Boolean) {
        menu.add(Menu.NONE, id, id, title).setShowAsAction(
            if (visible) MenuItem.SHOW_AS_ACTION_IF_ROOM else MenuItem.SHOW_AS_ACTION_NEVER
        )
    }

    override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean = false

    override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
        onAction(item.itemId, mode)
        return true
    }

    override fun onDestroyActionMode(mode: ActionMode) {}
}

fun copyToClipboard(context: Context, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText("Texto del libro", text))
    Toast.makeText(context, "Texto copiado", Toast.LENGTH_SHORT).show()
}

fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(send, "Compartir")) }
}

/**
 * Consulta de definiciones sin conexión: Android no incluye un diccionario propio, así que se
 * ofrece el texto a las aplicaciones de diccionario instaladas en el dispositivo. No se usa Internet desde esta app.
 */
fun openDictionary(context: Context, text: String) {
    val punctuation = charArrayOf('.', ',', ';', ':', '(', ')', '?', '!', '\u00AB', '\u00BB', '\u00BF', '\u00A1', '\u0022')
    val word = text.trim().trim(*punctuation)
    val intent = Intent(Intent.ACTION_PROCESS_TEXT).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_PROCESS_TEXT, word)
        putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Diccionario"))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "No hay ninguna aplicación de diccionario instalada en este dispositivo.",
            Toast.LENGTH_LONG,
        ).show()
    }
}
