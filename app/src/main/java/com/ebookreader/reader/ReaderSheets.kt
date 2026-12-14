package com.ebookreader.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ebookreader.domain.model.GlobalPreferences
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

private fun flattenToc(links: List<Link>, depth: Int = 0): List<Pair<Link, Int>> =
    links.flatMap { link -> listOf(link to depth) + flattenToc(link.children, depth + 1) }

@Composable
fun TocSheet(publication: Publication, onDismiss: () -> Unit, onSelect: (Link) -> Unit) {
    val colors = AppTheme.colors
    val entries = remember(publication) { flattenToc(publication.tableOfContents) }
    AppBottomSheet(onDismiss) {
        Text("Contenido", style = AppTheme.typography.title, color = colors.textPrimary)
        Spacer(Modifier.height(Spacing.sm))
        if (entries.isEmpty()) {
            Text(
                "Este libro no incluye un índice.",
                style = AppTheme.typography.body,
                color = colors.textSecondary,
            )
        } else {
            LazyColumn(Modifier.heightIn(max = 480.dp)) {
                items(entries) { (link, depth) ->
                    Box(Modifier.padding(start = (depth * 16).dp)) {
                        SheetAction(link.title ?: "Sin título", { onSelect(link) })
                    }
                }
            }
        }
    }
}

@Composable
fun ReaderSettingsSheet(
    preferences: GlobalPreferences,
    showTextOptions: Boolean,
    onDismiss: () -> Unit,
    onTheme: (ThemeChoice) -> Unit,
    onFontScale: (Double) -> Unit,
    onScroll: (Boolean) -> Unit,
) {
    val colors = AppTheme.colors
    AppBottomSheet(onDismiss) {
        Text("Tema", style = AppTheme.typography.caption, color = colors.textSecondary)
        ThemeSelector(preferences.theme.toThemeMode()) { onTheme(it.toChoice()) }

        if (showTextOptions) {
            Spacer(Modifier.height(Spacing.sm))
            Text("Tamaño del texto", style = AppTheme.typography.caption, color = colors.textSecondary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppTextAction("A−", { onFontScale(preferences.readerFontScale - 0.1) })
                Text(
                    text = "${(preferences.readerFontScale * 100).toInt()} %",
                    style = AppTheme.typography.label,
                    color = colors.textSecondary,
                )
                AppTextAction("A+", { onFontScale(preferences.readerFontScale + 0.1) })
            }
            Spacer(Modifier.height(Spacing.sm))
            Text("Disposición", style = AppTheme.typography.caption, color = colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                AppTab("Páginas", !preferences.readerScroll, { onScroll(false) })
                AppTab("Desplazamiento", preferences.readerScroll, { onScroll(true) })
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
