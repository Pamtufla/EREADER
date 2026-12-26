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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ebookreader.domain.model.AnnotationItem
import com.ebookreader.domain.model.AnnotationType
import com.ebookreader.presentation.common.formatDate
import com.ebookreader.ui.components.AppBottomSheet
import com.ebookreader.ui.components.AppDivider
import com.ebookreader.ui.components.AppSearchField
import com.ebookreader.ui.components.AppTab
import com.ebookreader.ui.components.AppTextAction
import com.ebookreader.ui.components.AppTextArea
import com.ebookreader.ui.components.SheetAction
import com.ebookreader.ui.components.topAndSideInsets
import com.ebookreader.ui.theme.AppShapes
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.Spacing

/** Los marcadores y los subrayados viven en tablas distintas: su id solo es único dentro de su tipo. */
private val AnnotationItem.key: String
    get() = (if (type == AnnotationType.Bookmark) "b" else "h") + id

@Composable
fun AnnotationsScreen(
    onOpen: (AnnotationItem) -> Unit,
    viewModel: AnnotationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = AppTheme.colors
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    var searchText by remember { mutableStateOf(viewModel.currentSearch) }
    var menuKey by rememberSaveable { mutableStateOf<String?>(null) }
    var editKey by rememberSaveable { mutableStateOf<String?>(null) }
    var editText by rememberSaveable { mutableStateOf("") }
    var showExport by rememberSaveable { mutableStateOf(false) }

    val txtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.export(uri, markdown = false)
    }
    val mdLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) viewModel.export(uri, markdown = true)
    }

    val menuItem = state.items.firstOrNull { it.key == menuKey }
    val editItem = state.items.firstOrNull { it.key == editKey }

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
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    AppTab("Todas", state.typeFilter == null, { viewModel.onTypeFilter(null) })
                    AppTab("Marcadores", state.typeFilter == AnnotationType.Bookmark, { viewModel.onTypeFilter(AnnotationType.Bookmark) })
                    AppTab("Subrayados", state.typeFilter == AnnotationType.Highlight, { viewModel.onTypeFilter(AnnotationType.Highlight) })
                    AppTab("Notas", state.typeFilter == AnnotationType.Note, { viewModel.onTypeFilter(AnnotationType.Note) })
                }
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
                    "Todavía no tienes anotaciones. Abre un libro: toca el centro de la pantalla para poner un marcador, o mantén pulsado un texto para subrayarlo.",
                )
                state.items.isEmpty() -> CenteredText("Ninguna anotación coincide con tu búsqueda o filtro.")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Spacing.lg),
                ) {
                    items(state.items, key = { it.key }) { item ->
                        AnnotationRow(
                            item = item,
                            onClick = { onOpen(item) },
                            onMore = { menuKey = item.key },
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
        AppBottomSheet(onDismiss = { menuKey = null }) {
            Text(
                text = menuItem.quote ?: menuItem.label,
                style = AppTheme.typography.title,
                color = colors.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${menuItem.type.label} · ${menuItem.bookTitle} · ${formatDate(menuItem.createdAt)}",
                style = AppTheme.typography.caption,
                color = colors.textSecondary,
            )
            AppDivider(Modifier.padding(vertical = Spacing.sm))
            SheetAction("Abrir en el libro", {
                menuKey = null
                onOpen(menuItem)
            })
            if (menuItem.type == AnnotationType.Bookmark) {
                SheetAction("Renombrar", {
                    editText = menuItem.label
                    editKey = menuItem.key
                    menuKey = null
                })
            } else {
                SheetAction(if (menuItem.note == null) "Añadir nota" else "Editar nota", {
                    editText = menuItem.note.orEmpty()
                    editKey = menuItem.key
                    menuKey = null
                })
            }
            SheetAction("Eliminar", {
                viewModel.delete(menuItem)
                menuKey = null
            })
        }
    }

    if (editItem != null) {
        val isBookmark = editItem.type == AnnotationType.Bookmark
        AlertDialog(
            onDismissRequest = { editKey = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            shape = AppShapes.medium,
            title = {
                Text(if (isBookmark) "Renombrar marcador" else "Nota", style = AppTheme.typography.title)
            },
            text = {
                if (isBookmark) {
                    AppSearchField(editText, { editText = it }, "Nombre del marcador")
                } else {
                    AppTextArea(editText, { editText = it }, "Escribe una nota")
                }
            },
            confirmButton = {
                AppTextAction("Guardar", {
                    if (isBookmark) viewModel.renameBookmark(editItem.id, editText) else viewModel.setNote(editItem.id, editText)
                    editKey = null
                })
            },
            dismissButton = {
                AppTextAction("Cancelar", { editKey = null }, color = colors.textSecondary)
            },
        )
    }

    if (showExport) {
        AppBottomSheet(onDismiss = { showExport = false }) {
            Text("Exportar anotaciones", style = AppTheme.typography.title, color = colors.textPrimary)
            Text(
                text = "Se exporta lo que ves ahora (respeta la búsqueda y los filtros). El archivo se guarda donde elijas.",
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
        val argb = item.colorArgb
        if (argb != null) {
            Box(
                Modifier
                    .padding(end = Spacing.sm)
                    .size(width = 4.dp, height = 40.dp)
                    .background(Color(argb))
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = item.quote ?: item.label,
                style = AppTheme.typography.body,
                color = colors.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.note != null) {
                Text(
                    text = "Nota: ${item.note}",
                    style = AppTheme.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${item.type.label} · ${item.bookTitle} · ${formatDate(item.createdAt)}",
                style = AppTheme.typography.caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AppTextAction("⋯", onMore, color = colors.textSecondary, description = "Más acciones")
    }
}
