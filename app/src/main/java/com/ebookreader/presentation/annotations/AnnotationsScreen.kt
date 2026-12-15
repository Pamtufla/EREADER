package com.ebookreader.presentation.annotations

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ebookreader.domain.model.AnnotationItem
import com.ebookreader.presentation.common.formatDate
import com.ebookreader.ui.components.AppBottomSheet
import com.ebookreader.ui.components.AppDivider
import com.ebookreader.ui.components.AppSearchField
import com.ebookreader.ui.components.AppTab
import com.ebookreader.ui.components.AppTextAction
import com.ebookreader.ui.components.SheetAction
import com.ebookreader.ui.components.topAndSideInsets
import com.ebookreader.ui.theme.AppShapes
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.Spacing

@Composable
fun AnnotationsScreen(
    onOpen: (bookId: Long, bookmarkId: Long) -> Unit,
    viewModel: AnnotationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = AppTheme.colors
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    var searchText by remember { mutableStateOf(viewModel.currentSearch) }
    var menuItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var renameId by rememberSaveable { mutableStateOf<Long?>(null) }
    var renameText by rememberSaveable { mutableStateOf("") }
    var showExport by rememberSaveable { mutableStateOf(false) }

    val txtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.export(uri, markdown = false)
    }
    val mdLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) viewModel.export(uri, markdown = true)
    }

    val menuItem = state.items.firstOrNull { it.id == menuItemId }

    Box(Modifier.fillMaxSize().background(colors.background)) {
        Column(Modifier.fillMaxSize().topAndSideInsets()) {
            Row(
                Modifier.padding(horizontal = Spacing.lg).padding(top = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Anotaciones",
                    modifier = Modifier.weight(1f),
                    style = AppTheme.typography.display,
                    color = colors.textPrimary,
                )
                if (state.total > 0) AppTextAction("Exportar", { showExport = true })
            }
            Column(Modifier.padding(horizontal = Spacing.lg)) {
                AppSearchField(
                    value = searchText,
                    onValueChange = {
                        searchText = it
                        viewModel.onSearchChange(it)
                    },
                    hint = "Buscar en tus anotaciones",
                )
                if (state.books.size > 1) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        AppTab("Todos los libros", state.bookFilter == null, { viewModel.onBookFilter(null) })
                        state.books.forEach { (id, title) ->
                            AppTab(
                                label = if (title.length > 20) title.take(19) + "…" else title,
                                selected = state.bookFilter == id,
                                onClick = { viewModel.onBookFilter(id) },
                            )
                        }
                    }
                }
            }
            AppDivider()

            when {
                state.total == 0 -> CenteredText(
                    "Todavía no tienes marcadores. Abre un libro, toca el centro de la pantalla y pulsa el marcador.",
                )
                state.items.isEmpty() -> CenteredText("Ninguna anotación coincide con tu búsqueda.")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Spacing.lg),
                ) {
                    items(state.items, key = { it.id }) { item ->
                        AnnotationRow(
                            item = item,
                            onClick = { onOpen(item.bookId, item.id) },
                            onMore = { menuItemId = item.id },
                        )
                        AppDivider()
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(Spacing.md),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = AppShapes.medium,
                containerColor = colors.textPrimary,
                contentColor = colors.background,
            )
        }
    }

    if (menuItem != null) {
        AppBottomSheet(onDismiss = { menuItemId = null }) {
            Text(
                text = menuItem.label,
                style = AppTheme.typography.title,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${menuItem.bookTitle} · ${formatDate(menuItem.createdAt)}",
                style = AppTheme.typography.caption,
                color = colors.textSecondary,
            )
            AppDivider(Modifier.padding(vertical = Spacing.sm))
            SheetAction("Abrir en el libro", {
                menuItemId = null
                onOpen(menuItem.bookId, menuItem.id)
            })
            SheetAction("Renombrar", {
                renameText = menuItem.label
                renameId = menuItem.id
                menuItemId = null
            })
            SheetAction("Eliminar", {
                viewModel.delete(menuItem.id)
                menuItemId = null
            })
        }
    }

    if (renameId != null) {
        AlertDialog(
            onDismissRequest = { renameId = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            shape = AppShapes.medium,
            title = { Text("Renombrar marcador", style = AppTheme.typography.title) },
            text = {
                AppSearchField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    hint = "Nombre del marcador",
                )
            },
            confirmButton = {
                AppTextAction("Guardar", {
                    renameId?.let { viewModel.rename(it, renameText) }
                    renameId = null
                })
            },
            dismissButton = {
                AppTextAction("Cancelar", { renameId = null }, color = colors.textSecondary)
            },
        )
    }

    if (showExport) {
        AppBottomSheet(onDismiss = { showExport = false }) {
            Text("Exportar anotaciones", style = AppTheme.typography.title, color = colors.textPrimary)
            Text(
                text = "Se exporta lo que ves ahora (respeta la búsqueda y el filtro). El archivo se guarda donde elijas.",
                style = AppTheme.typography.caption,
                color = colors.textSecondary,
            )
            AppDivider(Modifier.padding(vertical = Spacing.sm))
            SheetAction("Texto (.txt)", {
                showExport = false
                txtLauncher.launch("anotaciones.txt")
            })
            SheetAction("Markdown (.md)", {
                showExport = false
                mdLauncher.launch("anotaciones.md")
            })
        }
    }
}

@Composable
private fun CenteredText(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = Spacing.xl),
            style = AppTheme.typography.body,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AnnotationRow(item: AnnotationItem, onClick: () -> Unit, onMore: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = item.label,
                style = AppTheme.typography.body,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.type.label} · ${item.bookTitle} · ${formatDate(item.createdAt)}",
                style = AppTheme.typography.caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AppTextAction("⋯", onMore, color = colors.textSecondary)
    }
}
