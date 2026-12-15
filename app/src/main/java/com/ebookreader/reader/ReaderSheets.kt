package com.ebookreader.reader

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ebookreader.domain.model.Bookmark
import com.ebookreader.domain.model.ReaderFont
import com.ebookreader.domain.model.ReaderTypography
import com.ebookreader.domain.model.ThemeChoice
import com.ebookreader.presentation.common.toChoice
import com.ebookreader.presentation.common.toThemeMode
import com.ebookreader.ui.components.AppBottomSheet
import com.ebookreader.ui.components.AppSwitch
import com.ebookreader.ui.components.AppTab
import com.ebookreader.ui.components.AppTextAction
import com.ebookreader.ui.components.SheetAction
import com.ebookreader.ui.components.ThemeSelector
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.Spacing
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Publication
import kotlin.math.roundToInt

private fun flattenToc(links: List<Link>, depth: Int = 0): List<Pair<Link, Int>> =
    links.flatMap { link -> listOf(link to depth) + flattenToc(link.children, depth + 1) }

/** Hoja con dos pestañas: índice del libro y marcadores. */
@Composable
fun ContentsSheet(
    publication: Publication,
    bookmarks: List<Bookmark>,
    onDismiss: () -> Unit,
    onSelectLink: (Link) -> Unit,
    onSelectBookmark: (Bookmark) -> Unit,
    onDeleteBookmark: (Bookmark) -> Unit,
) {
    val colors = AppTheme.colors
    var tab by rememberSaveable { mutableStateOf(0) }
    val entries = remember(publication) { flattenToc(publication.tableOfContents) }

    AppBottomSheet(onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            AppTab("Contenido", tab == 0, { tab = 0 })
            AppTab("Marcadores (${bookmarks.size})", tab == 1, { tab = 1 })
        }
        Spacer(Modifier.height(Spacing.sm))

        if (tab == 0) {
            if (entries.isEmpty()) {
                Text("Este libro no incluye un índice.", style = AppTheme.typography.body, color = colors.textSecondary)
            } else {
                LazyColumn(Modifier.heightIn(max = 480.dp)) {
                    items(entries) { (link, depth) ->
                        Box(Modifier.padding(start = (depth * 16).dp)) {
                            SheetAction(link.title ?: "Sin título", { onSelectLink(link) })
                        }
                    }
                }
            }
        } else {
            if (bookmarks.isEmpty()) {
                Text(
                    "Aún no tienes marcadores en este libro. Pulsa el marcador de la barra superior para añadir uno.",
                    style = AppTheme.typography.body,
                    color = colors.textSecondary,
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 480.dp)) {
                    items(bookmarks, key = { it.id }) { bookmark ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                SheetAction(bookmark.label, { onSelectBookmark(bookmark) })
                            }
                            AppTextAction("✕", { onDeleteBookmark(bookmark) }, color = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

private fun step(value: Double, delta: Double, min: Double, max: Double): Double =
    (((value + delta) * 100).roundToInt() / 100.0).coerceIn(min, max)

@Composable
private fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val colors = AppTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = AppTheme.typography.body,
            color = colors.textPrimary,
        )
        AppTextAction("−", onMinus)
        Text(
            text = value,
            modifier = Modifier.width(56.dp),
            style = AppTheme.typography.label,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        AppTextAction("+", onPlus)
    }
}

@Composable
private fun SwitchLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = AppTheme.typography.body,
            color = AppTheme.colors.textPrimary,
        )
        AppSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun ReaderSettingsSheet(
    theme: ThemeChoice,
    typography: ReaderTypography,
    perBook: Boolean,
    isEpub: Boolean,
    onDismiss: () -> Unit,
    onTheme: (ThemeChoice) -> Unit,
    onTypography: ((ReaderTypography) -> ReaderTypography) -> Unit,
    onPerBook: (Boolean) -> Unit,
) {
    val colors = AppTheme.colors
    AppBottomSheet(onDismiss) {
        Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
            Text("Tema", style = AppTheme.typography.caption, color = colors.textSecondary)
            ThemeSelector(theme.toThemeMode()) { onTheme(it.toChoice()) }

            if (isEpub) {
                Spacer(Modifier.height(Spacing.md))
                SwitchLine("Solo para este libro", perBook, onPerBook)
                Text(
                    text = if (perBook) "Los cambios de abajo afectan solo a este libro." else "Los cambios de abajo afectan a todos tus libros.",
                    style = AppTheme.typography.caption,
                    color = colors.textSecondary,
                )

                Spacer(Modifier.height(Spacing.md))
                Text("Disposición", style = AppTheme.typography.caption, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    AppTab("Páginas", !typography.scroll, { onTypography { it.copy(scroll = false) } })
                    AppTab("Desplazamiento", typography.scroll, { onTypography { it.copy(scroll = true) } })
                }

                Stepper(
                    label = "Tamaño del texto",
                    value = "${(typography.fontScale * 100).roundToInt()} %",
                    onMinus = { onTypography { it.copy(fontScale = step(it.fontScale, -0.1, 0.5, 3.0)) } },
                    onPlus = { onTypography { it.copy(fontScale = step(it.fontScale, 0.1, 0.5, 3.0)) } },
                )

                Spacer(Modifier.height(Spacing.sm))
                Text("Fuente", style = AppTheme.typography.caption, color = colors.textSecondary)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    ReaderFont.entries.forEach { option ->
                        AppTab(option.label, option == typography.font, { onTypography { it.copy(font = option) } })
                    }
                }

                Spacer(Modifier.height(Spacing.sm))
                SwitchLine(
                    label = "Usar el estilo del libro",
                    checked = typography.useBookStyles,
                    onChange = { value -> onTypography { it.copy(useBookStyles = value) } },
                )
                if (typography.useBookStyles) {
                    Text(
                        text = "Desactívalo para ajustar interlineado, márgenes, espacio entre párrafos y justificación.",
                        style = AppTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                } else {
                    Stepper(
                        label = "Interlineado",
                        value = "%.1f".format(typography.lineHeight),
                        onMinus = { onTypography { it.copy(lineHeight = step(it.lineHeight, -0.1, 1.0, 2.5)) } },
                        onPlus = { onTypography { it.copy(lineHeight = step(it.lineHeight, 0.1, 1.0, 2.5)) } },
                    )
                    Stepper(
                        label = "Márgenes",
                        value = "%.2f".format(typography.pageMargins),
                        onMinus = { onTypography { it.copy(pageMargins = step(it.pageMargins, -0.25, 0.0, 4.0)) } },
                        onPlus = { onTypography { it.copy(pageMargins = step(it.pageMargins, 0.25, 0.0, 4.0)) } },
                    )
                    Stepper(
                        label = "Espacio entre párrafos",
                        value = "%.2f".format(typography.paragraphSpacing),
                        onMinus = { onTypography { it.copy(paragraphSpacing = step(it.paragraphSpacing, -0.25, 0.0, 3.0)) } },
                        onPlus = { onTypography { it.copy(paragraphSpacing = step(it.paragraphSpacing, 0.25, 0.0, 3.0)) } },
                    )
                    SwitchLine(
                        label = "Texto justificado",
                        checked = typography.justify,
                        onChange = { value -> onTypography { it.copy(justify = value) } },
                    )
                }
            } else {
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    "En un PDF el tema afecta a la interfaz; las páginas conservan su aspecto original.",
                    style = AppTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
