package com.ebookreader.presentation.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.dp
import com.ebookreader.domain.model.BookFormat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.FileAvailability
import com.ebookreader.domain.model.LibraryViewMode
import com.ebookreader.domain.model.SortField
import com.ebookreader.presentation.common.formatDate
import com.ebookreader.presentation.common.formatSize
import com.ebookreader.ui.components.AppBottomSheet
import com.ebookreader.ui.components.AppDivider
import com.ebookreader.ui.components.AppTab
import com.ebookreader.ui.components.SheetAction
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.Spacing

@Composable
fun BookActionsSheet(
    book: Book,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleFinished: () -> Unit,
    onReset: () -> Unit,
    onRelink: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = AppTheme.colors
    val unavailable = book.availability == FileAvailability.Unavailable

    AppBottomSheet(onDismiss) {
        Text(
            text = book.title,
            style = AppTheme.typography.title,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = listOfNotNull(book.author, book.format.label, formatSize(book.sizeBytes)).joinToString(" · "),
            style = AppTheme.typography.caption,
            color = colors.textSecondary,
        )
        Text(
            text = "Añadido ${formatDate(book.addedAt)}",
            style = AppTheme.typography.caption,
            color = colors.textSecondary,
        )
        if (unavailable) {
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = "El archivo original no está disponible. Tus datos de lectura se conservan; puedes volver a vincularlo.",
                style = AppTheme.typography.body,
                color = colors.textSecondary,
            )
        }
        Spacer(Modifier.height(Spacing.sm))
        AppDivider()

        if (!unavailable) SheetAction("Abrir", onOpen)
        SheetAction(if (book.isFavorite) "Quitar de favoritos" else "Añadir a favoritos", onToggleFavorite)
        SheetAction(if (book.isFinished) "Marcar como no terminado" else "Marcar como terminado", onToggleFinished)
        if (book.progress > 0f || book.isFinished) SheetAction("Reiniciar progreso", onReset)
        SheetAction("Volver a vincular archivo", onRelink)
        SheetAction("Quitar de la biblioteca", onRemove)
    }
}

@Composable
fun ViewAndSortSheet(
    viewMode: LibraryViewMode,
    sortField: SortField,
    ascending: Boolean,
    formatFilter: BookFormat?,
    authorFilter: String?,
    authors: List<String>,
    onDismiss: () -> Unit,
    onViewMode: (LibraryViewMode) -> Unit,
    onSort: (SortField, Boolean) -> Unit,
    onFormat: (BookFormat?) -> Unit,
    onAuthor: (String?) -> Unit,
) {
    val colors = AppTheme.colors
    AppBottomSheet(onDismiss) {
        Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
            Text("Vista", style = AppTheme.typography.caption, color = colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                LibraryViewMode.entries.forEach { mode ->
                    AppTab(mode.label, mode == viewMode, { onViewMode(mode) })
                }
            }

            Spacer(Modifier.height(Spacing.sm))
            Text("Formato", style = AppTheme.typography.caption, color = colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                AppTab("Todos", formatFilter == null, { onFormat(null) })
                BookFormat.entries.forEach { format ->
                    AppTab(format.label, formatFilter == format, { onFormat(format) })
                }
            }

            if (authors.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.sm))
                Text("Autor", style = AppTheme.typography.caption, color = colors.textSecondary)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    AppTab("Todos", authorFilter == null, { onAuthor(null) })
                    authors.forEach { name ->
                        AppTab(
                            label = if (name.length > 22) name.take(21) + "…" else name,
                            selected = authorFilter == name,
                            onClick = { onAuthor(name) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(Spacing.sm))
            Text("Ordenar por", style = AppTheme.typography.caption, color = colors.textSecondary)
            SortField.entries.forEach { field ->
                SheetAction(
                    text = if (field == sortField) "${field.label}  ✓" else field.label,
                    onClick = { onSort(field, ascending) },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.padding(top = Spacing.xs)) {
                AppTab("Ascendente", ascending, { onSort(sortField, true) })
                AppTab("Descendente", !ascending, { onSort(sortField, false) })
            }
        }
    }
}
