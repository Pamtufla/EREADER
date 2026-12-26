package com.ebookreader.presentation.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ebookreader.domain.model.Book
import com.ebookreader.domain.model.FileAvailability
import com.ebookreader.domain.model.LibraryCategory
import com.ebookreader.domain.model.LibraryViewMode
import com.ebookreader.ui.components.AppButton
import com.ebookreader.ui.components.AppDivider
import com.ebookreader.ui.components.AppSearchField
import com.ebookreader.ui.components.AppTab
import com.ebookreader.ui.components.AppTextAction
import com.ebookreader.ui.components.CoverImage
import com.ebookreader.ui.components.topAndSideInsets
import com.ebookreader.ui.theme.AppShapes
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.EaseInOutSoft
import com.ebookreader.ui.theme.Spacing

@Composable
fun LibraryScreen(
    onOpenBook: (Long) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val colors = AppTheme.colors
    val motion = AppTheme.motion
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    var searchText by remember { mutableStateOf(viewModel.currentSearch) }
    var sheetBookId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showOptions by rememberSaveable { mutableStateOf(false) }
    var removeCandidateId by rememberSaveable { mutableStateOf<Long?>(null) }
    var relinkTargetId by rememberSaveable { mutableStateOf<Long?>(null) }

    val importLauncher = rememberLauncherForActivityResult(OpenBooksContract()) { uris ->
        viewModel.onImport(uris)
    }
    val relinkLauncher = rememberLauncherForActivityResult(OpenBookContract()) { uri ->
        val id = relinkTargetId
        if (uri != null && id != null) viewModel.relink(id, uri)
        relinkTargetId = null
    }
    val addBooks = { importLauncher.launch(BookMimeTypes) }

    val sheetBook = state.books.firstOrNull { it.id == sheetBookId }
    val removeCandidate = state.books.firstOrNull { it.id == removeCandidateId }

    Box(Modifier.fillMaxSize().background(colors.background)) {
        Column(Modifier.fillMaxSize().topAndSideInsets()) {
            Column(Modifier.padding(horizontal = Spacing.lg).padding(top = Spacing.md)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Biblioteca",
                        modifier = Modifier.weight(1f),
                        style = AppTheme.typography.display,
                        color = colors.textPrimary,
                    )
                    AppButton(text = "Añadir", onClick = { addBooks() })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppSearchField(
                        value = searchText,
                        onValueChange = {
                            searchText = it
                            viewModel.onSearchChange(it)
                        },
                        hint = "Buscar por título, autor o archivo",
                        modifier = Modifier.weight(1f),
                    )
                    AppTextAction("Opciones", { showOptions = true })
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    LibraryCategory.entries.forEach { category ->
                        AppTab(
                            label = category.label,
                            selected = category == state.category,
                            onClick = { viewModel.onCategoryChange(category) },
                        )
                    }
                }
            }
            AppDivider()

            AnimatedVisibility(
                visible = importState != null,
                enter = fadeIn(motion.interfaceIn<Float>()) + expandVertically(motion.interfaceIn<IntSize>()),
                exit = fadeOut(motion.interfaceOut<Float>()) + shrinkVertically(motion.interfaceOut<IntSize>()),
            ) {
                val progress = importState
                Column {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Spacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (progress != null) "Importando ${minOf(progress.done + 1, progress.total)} de ${progress.total}…" else "",
                            modifier = Modifier.weight(1f),
                            style = AppTheme.typography.label,
                            color = colors.textSecondary,
                        )
                        AppTextAction("Cancelar", { viewModel.cancelImport() })
                    }
                    AppDivider()
                }
            }

            val kind = when {
                state.isLoading -> 0
                state.totalCount == 0 -> 1
                state.books.isEmpty() -> 2
                else -> 3
            }
            AnimatedContent(
                targetState = kind,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    fadeIn(motion.interfaceIn<Float>()) togetherWith fadeOut(motion.interfaceOut<Float>())
                },
                label = "library-content",
            ) { k ->
                when (k) {
                    0 -> LoadingGrid()
                    1 -> EmptyState(onAdd = { addBooks() })
                    2 -> NoResults()
                    else -> BookCollection(
                        books = state.books,
                        viewMode = state.viewMode,
                        onOpen = { book ->
                            if (book.availability == FileAvailability.Unavailable) {
                                sheetBookId = book.id
                            } else {
                                viewModel.onBookOpened(book.id)
                                onOpenBook(book.id)
                            }
                        },
                        onMore = { sheetBookId = it.id },
                    )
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

    if (sheetBook != null) {
        BookActionsSheet(
            book = sheetBook,
            onDismiss = { sheetBookId = null },
            onOpen = {
                sheetBookId = null
                viewModel.onBookOpened(sheetBook.id)
                onOpenBook(sheetBook.id)
            },
            onToggleFavorite = { viewModel.toggleFavorite(sheetBook); sheetBookId = null },
            onToggleFinished = { viewModel.setFinished(sheetBook, !sheetBook.isFinished); sheetBookId = null },
            onReset = { viewModel.resetProgress(sheetBook); sheetBookId = null },
            onRelink = {
                relinkTargetId = sheetBook.id
                sheetBookId = null
                relinkLauncher.launch(BookMimeTypes)
            },
            onRemove = {
                removeCandidateId = sheetBook.id
                sheetBookId = null
            },
        )
    }

    if (showOptions) {
        ViewAndSortSheet(
            viewMode = state.viewMode,
            sortField = state.sortField,
            ascending = state.sortAscending,
            formatFilter = state.formatFilter,
            authorFilter = state.authorFilter,
            authors = state.authors,
            onDismiss = { showOptions = false },
            onViewMode = { viewModel.setViewMode(it) },
            onSort = { field, asc -> viewModel.setSort(field, asc) },
            onFormat = { viewModel.onFormatFilter(it) },
            onAuthor = { viewModel.onAuthorFilter(it) },
        )
    }

    if (removeCandidate != null) {
        AlertDialog(
            onDismissRequest = { removeCandidateId = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            shape = AppShapes.medium,
            title = { Text("Quitar de la biblioteca", style = AppTheme.typography.title) },
            text = {
                Text(
                    "Se quitará «${removeCandidate.title}» de tu biblioteca junto con su progreso y sus anotaciones. " +
                        "El archivo original no se elimina.",
                    style = AppTheme.typography.body,
                )
            },
            confirmButton = {
                AppTextAction("Quitar", {
                    viewModel.remove(removeCandidate)
                    removeCandidateId = null
                })
            },
            dismissButton = {
                AppTextAction("Cancelar", { removeCandidateId = null }, color = colors.textSecondary)
            },
        )
    }
}

@Composable
private fun BookCollection(
    books: List<Book>,
    viewMode: LibraryViewMode,
    onOpen: (Book) -> Unit,
    onMore: (Book) -> Unit,
) {
    when (viewMode) {
        LibraryViewMode.Grid -> LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 120.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            items(books, key = { it.id }) { book ->
                BookCard(book, onClick = { onOpen(book) }, onMore = { onMore(book) })
            }
        }
        LibraryViewMode.Rows -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Spacing.lg),
        ) {
            items(books, key = { it.id }) { book ->
                BookRow(book, onClick = { onOpen(book) }, onMore = { onMore(book) })
                AppDivider()
            }
        }
    }
}

private fun Book.subtitle(): String {
    val percent = (progress * 100).toInt()
    return listOfNotNull(
        author,
        format.label,
        if (isFinished) "Terminado" else if (percent > 0) "$percent %" else null,
    ).joinToString(" · ")
}

@Composable
private fun BookCard(book: Book, onClick: () -> Unit, onMore: () -> Unit) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = AppTheme.motion.micro<Float>(),
        label = "card-scale",
    )
    val unavailable = book.availability == FileAvailability.Unavailable
    val progressFraction = if (book.isFinished) 1f else book.progress.coerceIn(0f, 1f)

    Column(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(AppShapes.small)
                .background(colors.surface)
                .border(1.dp, colors.divider, AppShapes.small)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            val cover = book.coverPath
            if (cover != null) {
                CoverImage(
                    path = cover,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (unavailable) 0.45f else 1f },
                )
            } else Text(
                text = book.title,
                modifier = Modifier.padding(Spacing.md).graphicsLayer { alpha = if (unavailable) 0.45f else 1f },
                style = AppTheme.typography.title.copy(
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
            if (unavailable) {
                Text(
                    text = "No disponible",
                    modifier = Modifier.align(Alignment.BottomCenter),
                    style = AppTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
        }
        if (progressFraction > 0f) {
            Spacer(Modifier.height(Spacing.sm))
            Box(Modifier.fillMaxWidth().height(2.dp).background(colors.divider)) {
                Box(Modifier.fillMaxWidth(progressFraction).fillMaxHeight().background(colors.accent))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = book.subtitle(),
                modifier = Modifier.weight(1f),
                style = AppTheme.typography.caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AppTextAction("⋯", onMore, color = colors.textSecondary, description = "Más acciones")
        }
    }
}

@Composable
private fun BookRow(book: Book, onClick: () -> Unit, onMore: () -> Unit) {
    val colors = AppTheme.colors
    val unavailable = book.availability == FileAvailability.Unavailable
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
        Box(
            Modifier
                .width(44.dp)
                .aspectRatio(2f / 3f)
                .clip(AppShapes.small)
                .background(colors.surface)
                .border(1.dp, colors.divider, AppShapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Text(book.format.label, style = AppTheme.typography.caption, color = colors.textSecondary)
        }
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = book.title,
                style = AppTheme.typography.body,
                color = if (unavailable) colors.textSecondary else colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (unavailable) "Archivo no disponible" else book.subtitle(),
                style = AppTheme.typography.caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AppTextAction("⋯", onMore, color = colors.textSecondary, description = "Más acciones")
    }
}

@Composable
private fun LoadingGrid() {
    val colors = AppTheme.colors
    val motion = AppTheme.motion

    val pulse: State<Float> = if (motion.reduced) {
        remember { mutableStateOf(0.7f) }
    } else {
        rememberInfiniteTransition(label = "skeleton").animateFloat(
            initialValue = 0.45f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = EaseInOutSoft),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "skeleton-pulse",
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 120.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        userScrollEnabled = false,
    ) {
        items(6) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f)
                        .graphicsLayer { alpha = pulse.value }
                        .clip(AppShapes.small)
                        .background(colors.divider)
                )
                Spacer(Modifier.height(Spacing.sm))
                Box(
                    Modifier
                        .fillMaxWidth(0.8f)
                        .height(10.dp)
                        .graphicsLayer { alpha = pulse.value }
                        .clip(AppShapes.small)
                        .background(colors.divider)
                )
            }
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    val colors = AppTheme.colors
    val motion = AppTheme.motion
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(motion.interfaceIn<Float>()) +
                slideInVertically(motion.interfaceIn<IntOffset>()) { it / 12 },
        ) {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Tu biblioteca está vacía",
                    style = AppTheme.typography.title,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    text = "Añade un EPUB o un PDF para empezar. Tus libros se quedan donde están: la app no los copia ni los modifica.",
                    style = AppTheme.typography.body,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.lg))
                AppButton(text = "Añadir libros", onClick = onAdd)
            }
        }
    }
}

@Composable
private fun NoResults() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = "Ningún libro coincide con tu búsqueda o filtro.",
            modifier = Modifier.padding(horizontal = Spacing.xl),
            style = AppTheme.typography.body,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}
