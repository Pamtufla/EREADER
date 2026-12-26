package com.ebookreader.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import com.ebookreader.domain.model.Highlight
import com.ebookreader.domain.model.HighlightColor
import com.ebookreader.ui.components.AppSearchField
import com.ebookreader.ui.components.AppTextArea
import com.ebookreader.ui.components.AppDivider

import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults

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

/** Hoja con pestañas: índice del libro, marcadores y subrayados. */
@Composable
fun ContentsSheet(
    publication: Publication,
    bookmarks: List<Bookmark>,
    highlights: List<Highlight>,
    showHighlights: Boolean,
    onDismiss: () -> Unit,
    onSelectLink: (Link) -> Unit,
    onSelectBookmark: (Bookmark) -> Unit,
    onDeleteBookmark: (Bookmark) -> Unit,
    onSelectHighlight: (Highlight) -> Unit,
    onEditHighlight: (Highlight) -> Unit,
) {
    val colors = AppTheme.colors
    var tab by rememberSaveable { mutableStateOf(0) }
    val entries = remember(publication) { flattenToc(publication.tableOfContents) }

    AppBottomSheet(onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            AppTab("Contenido", tab == 0, { tab = 0 })
            AppTab("Marcadores (${bookmarks.size})", tab == 1, { tab = 1 })
            if (showHighlights) AppTab("Subrayados (${highlights.size})", tab == 2, { tab = 2 })
        }
        Spacer(Modifier.height(Spacing.sm))

        when {
            tab == 0 -> if (entries.isEmpty()) {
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
            tab == 1 -> if (bookmarks.isEmpty()) {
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
                            AppTextAction("✕", { onDeleteBookmark(bookmark) }, color = colors.textSecondary, description = "Eliminar marcador")
                        }
                    }
                }
            }
            else -> if (highlights.isEmpty()) {
                Text(
                    "Aún no tienes subrayados. Mantén pulsado un texto del libro y elige un color.",
                    style = AppTheme.typography.body,
                    color = colors.textSecondary,
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 480.dp)) {
                    items(highlights, key = { it.id }) { highlight ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .padding(end = Spacing.sm)
                                    .size(width = 4.dp, height = 36.dp)
                                    .background(Color(highlight.color.argb))
                            )
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onSelectHighlight(highlight) },
                                    )
                                    .padding(vertical = Spacing.sm),
                            ) {
                                Text(
                                    text = highlight.text.replace('\n', ' ').trim(),
                                    style = AppTheme.typography.body,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (highlight.note != null) {
                                    Text(
                                        text = "Nota: ${highlight.note}",
                                        style = AppTheme.typography.caption,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            AppTextAction("Editar", { onEditHighlight(highlight) }, color = colors.textSecondary)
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
        AppTextAction("−", onMinus, description = "Disminuir")
        Text(
            text = value,
            modifier = Modifier.width(56.dp),
            style = AppTheme.typography.label,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        AppTextAction("+", onPlus, description = "Aumentar")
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
    brightness: Float,
    onBrightness: (Float) -> Unit,
) {
    val colors = AppTheme.colors
    AppBottomSheet(onDismiss) {
        Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
            Text("Tema", style = AppTheme.typography.caption, color = colors.textSecondary)
            ThemeSelector(theme.toThemeMode()) { onTheme(it.toChoice()) }

            Spacer(Modifier.height(Spacing.md))
            SwitchLine(
                label = "Brillo automático",
                checked = brightness < 0f,
                onChange = { auto -> onBrightness(if (auto) -1f else 0.6f) },
            )
            if (brightness >= 0f) {
                Slider(
                    value = brightness.coerceIn(0.05f, 1f),
                    onValueChange = onBrightness,
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.divider,
                    ),
                )
            }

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

@Composable
private fun ColorDots(selected: HighlightColor, onSelect: (HighlightColor) -> Unit) {
    val colors = AppTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
        HighlightColor.entries.forEach { option ->
            Box(
                Modifier
                    .size(44.dp)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color(option.argb))
                    .then(if (option == selected) Modifier.border(2.dp, colors.textPrimary, CircleShape) else Modifier)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .semantics { contentDescription = option.label }
            )
        }
    }
}

/** Editar un subrayado: color, nota, ir a su ubicación o eliminarlo. */
@Composable
fun HighlightEditSheet(
    highlight: Highlight,
    onDismiss: () -> Unit,
    onColor: (HighlightColor) -> Unit,
    onNote: (String) -> Unit,
    onDelete: () -> Unit,
    onGo: () -> Unit,
) {
    val colors = AppTheme.colors
    var note by remember(highlight.id) { mutableStateOf(highlight.note.orEmpty()) }
    AppBottomSheet(onDismiss) {
        Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
            Text(
                text = highlight.text.replace('\n', ' ').trim(),
                style = AppTheme.typography.body,
                color = colors.textPrimary,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.md))
            Text("Color", style = AppTheme.typography.caption, color = colors.textSecondary)
            ColorDots(highlight.color, onColor)
            Spacer(Modifier.height(Spacing.md))
            Text("Nota", style = AppTheme.typography.caption, color = colors.textSecondary)
            AppTextArea(note, { note = it }, "Escribe una nota")
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppTextAction("Guardar nota", { onNote(note) })
                Spacer(Modifier.weight(1f))
                AppTextAction("Eliminar subrayado", onDelete, color = colors.textSecondary)
            }
            AppDivider(Modifier.padding(vertical = Spacing.xs))
            SheetAction("Ir al subrayado", onGo)
        }
    }
}

/** Escribir la nota de un subrayado recién creado. */
@Composable
fun NoteEditorSheet(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = AppTheme.colors
    var note by remember { mutableStateOf(initial) }
    AppBottomSheet(onDismiss) {
        Text("Nota", style = AppTheme.typography.title, color = colors.textPrimary)
        Spacer(Modifier.height(Spacing.sm))
        AppTextArea(note, { note = it }, "Escribe tu nota")
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextAction("Cancelar", onDismiss, color = colors.textSecondary)
            Spacer(Modifier.weight(1f))
            AppTextAction("Guardar", { onSave(note) })
        }
    }
}

/** Búsqueda de texto dentro del EPUB, con resultados por páginas. */
@Composable
fun SearchSheet(
    state: SearchUiState,
    onSearch: (String) -> Unit,
    onMore: () -> Unit,
    onSelect: (SearchHit) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AppTheme.colors
    var text by rememberSaveable { mutableStateOf(state.query) }
    AppBottomSheet(onDismiss) {
        Text("Buscar en el libro", style = AppTheme.typography.title, color = colors.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppSearchField(
                value = text,
                onValueChange = { text = it },
                hint = "Escribe una palabra o frase",
                modifier = Modifier.weight(1f),
                onSearch = { onSearch(text) },
            )
            AppTextAction("Buscar", { onSearch(text) })
        }
        Spacer(Modifier.height(Spacing.sm))
        when {
            state.loading && state.hits.isEmpty() ->
                Text("Buscando…", style = AppTheme.typography.body, color = colors.textSecondary)
            state.searched && state.hits.isEmpty() && !state.loading ->
                Text(state.error ?: "Sin resultados.", style = AppTheme.typography.body, color = colors.textSecondary)
        }
        if (state.hits.isNotEmpty()) {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(state.hits) { hit ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { onSelect(hit) },
                            )
                            .padding(vertical = Spacing.sm),
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                append("…" + hit.before.takeLast(40))
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.accent)) {
                                    append(hit.match)
                                }
                                append(hit.after.take(40) + "…")
                            },
                            style = AppTheme.typography.body,
                            color = colors.textPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!hit.title.isNullOrBlank()) {
                            Text(hit.title, style = AppTheme.typography.caption, color = colors.textSecondary)
                        }
                    }
                    AppDivider()
                }
                item {
                    if (!state.finished) {
                        AppTextAction(if (state.loading) "Buscando…" else "Mostrar más resultados", onMore)
                    }
                }
            }
        }
    }
}
