package com.ebookreader.reader

import android.view.ActionMode
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.launch
import org.readium.r2.navigator.DecorableNavigator
import org.readium.r2.navigator.Decoration
import org.readium.r2.navigator.SelectableNavigator
import com.ebookreader.domain.model.HighlightColor

import android.app.Activity
import android.view.WindowManager
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ebookreader.domain.model.Bookmark
import com.ebookreader.domain.model.ReaderFont
import com.ebookreader.domain.model.ThemeChoice
import com.ebookreader.ui.components.AppButton
import com.ebookreader.ui.components.AppDivider
import com.ebookreader.ui.components.AppTextAction
import com.ebookreader.ui.components.BookmarkButton
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.json.JSONObject
import org.readium.r2.navigator.Navigator
import org.readium.r2.navigator.OverflowableNavigator
import org.readium.r2.navigator.VisualNavigator
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.input.InputListener
import org.readium.r2.navigator.input.TapEvent
import org.readium.r2.navigator.preferences.FontFamily
import org.readium.r2.navigator.preferences.TextAlign as ReadiumTextAlign
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.navigator.util.DirectionalNavigationAdapter
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.positions

@Composable
fun ReaderScreen(onBack: () -> Unit, viewModel: ReaderViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = AppTheme.colors

    Box(Modifier.fillMaxSize().background(colors.readingBackground)) {
        when (val s = state) {
            ReaderUiState.Loading -> CenteredMessage("Abriendo…", null, onBack)
            is ReaderUiState.Error -> CenteredMessage(s.message, "Volver", onBack)
            is ReaderUiState.Ready -> ReaderContent(s, viewModel, onBack)
        }
    }
}

@Composable
private fun CenteredMessage(message: String, actionLabel: String?, onAction: () -> Unit) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(Spacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = AppTheme.typography.body,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null) {
            Spacer(Modifier.height(Spacing.lg))
            AppButton(text = actionLabel, onClick = onAction)
        }
    }
}

private fun readiumTheme(choice: ThemeChoice, systemDark: Boolean): Theme = when (choice) {
    ThemeChoice.Light -> Theme.LIGHT
    ThemeChoice.Dark -> Theme.DARK
    ThemeChoice.Sepia -> Theme.SEPIA
    ThemeChoice.System -> if (systemDark) Theme.DARK else Theme.LIGHT
}

private fun ReaderFont.toReadium(): FontFamily? = when (this) {
    ReaderFont.Book -> null
    ReaderFont.Serif -> FontFamily.SERIF
    ReaderFont.Sans -> FontFamily.SANS_SERIF
    ReaderFont.Mono -> FontFamily.MONOSPACE
    ReaderFont.OpenDyslexic -> FontFamily.OPEN_DYSLEXIC
    ReaderFont.AccessibleDfa -> FontFamily.ACCESSIBLE_DFA
    ReaderFont.IaWriter -> FontFamily.IA_WRITER_DUOSPACE
}

/** ¿El marcador guardado está en la misma "página" que la posición actual? */
private fun sameLocation(bookmark: Bookmark, current: Locator): Boolean {
    val saved = runCatching { Locator.fromJSON(JSONObject(bookmark.locatorJson)) }.getOrNull() ?: return false
    if (saved.href != current.href) return false
    val savedPosition = saved.locations.position
    val currentPosition = current.locations.position
    if (savedPosition != null && currentPosition != null) return savedPosition == currentPosition
    val savedProgress = saved.locations.progression ?: return false
    val currentProgress = current.locations.progression ?: return false
    return kotlin.math.abs(savedProgress - currentProgress) < 0.01
}

private fun bookmarkLabel(locator: Locator, isPdf: Boolean): String {
    val percent = locator.locations.totalProgression?.let { "${(it * 100).toInt()} %" }
    return if (isPdf) {
        locator.locations.position?.let { "Página $it" } ?: "Marcador"
    } else {
        listOfNotNull(locator.title?.takeIf { it.isNotBlank() }, percent)
            .joinToString(" · ")
            .ifEmpty { "Marcador" }
    }
}

@Composable
private fun ReaderContent(ready: ReaderUiState.Ready, viewModel: ReaderViewModel, onBack: () -> Unit) {
    val colors = AppTheme.colors
    val motion = AppTheme.motion
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val typographyState by viewModel.typography.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val typography = typographyState.effective
    val publication = ready.publication
    val isEpub = publication.conformsTo(Publication.Profile.EPUB)
    val isPdf = publication.conformsTo(Publication.Profile.PDF)
    val systemDark = isSystemInDarkTheme()

    var navigator by remember { mutableStateOf<Navigator?>(null) }
    var current by remember { mutableStateOf<Locator?>(null) }
    var positions by remember { mutableStateOf<List<Locator>>(emptyList()) }
    val positionCount = positions.size
    var seek by remember { mutableStateOf<Float?>(null) }
    var controls by rememberSaveable { mutableStateOf(false) }
    var showContents by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val toggleControls = rememberUpdatedState { controls = !controls }

    val onNavigator: (Navigator) -> Unit = { found -> if (navigator !== found) navigator = found }

    // ---------- Subrayados, notas, búsqueda y diccionario (EPUB) ----------
    val highlights by viewModel.highlights.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var editingHighlightId by rememberSaveable { mutableStateOf<Long?>(null) }
    var noteEditorId by rememberSaveable { mutableStateOf<Long?>(null) }
    var activeSearchLocator by remember { mutableStateOf<Locator?>(null) }

    val selectionAction = rememberUpdatedState<(Int, ActionMode) -> Unit>({ itemId, mode ->
        val selectable = navigator as? SelectableNavigator
        if (selectable == null) {
            mode.finish()
        } else {
            scope.launch {
                val selection = selectable.currentSelection()
                val text = selection?.locator?.text?.highlight?.trim().orEmpty()
                if (selection != null && text.isNotEmpty()) {
                    when (itemId) {
                        SelectionMenu.COPY -> copyToClipboard(context, text)
                        SelectionMenu.SHARE -> shareText(context, text)
                        SelectionMenu.DEFINE -> openDictionary(context, text)
                        SelectionMenu.NOTE ->
                            viewModel.addHighlight(selection.locator, text, HighlightColor.Yellow) { id -> noteEditorId = id }
                        else -> SelectionMenu.colorFor(itemId)?.let { color ->
                            viewModel.addHighlight(selection.locator, text, color)
                        }
                    }
                }
                selectable.clearSelection()
                mode.finish()
            }
        }
    })
    val selectionCallback = remember { SelectionMenuCallback { itemId, mode -> selectionAction.value(itemId, mode) } }

    // Dibuja los subrayados guardados y, aparte, el resultado de búsqueda elegido.
    LaunchedEffect(navigator, highlights) {
        val decorable = navigator as? DecorableNavigator ?: return@LaunchedEffect
        val decorations = highlights.mapNotNull { h ->
            val locator = runCatching { Locator.fromJSON(JSONObject(h.locatorJson)) }.getOrNull()
                ?: return@mapNotNull null
            Decoration(id = h.id.toString(), locator = locator, style = Decoration.Style.Highlight(tint = h.color.argb))
        }
        decorable.applyDecorations(decorations, "highlights")
    }
    val searchTint = colors.accent.toArgb()
    LaunchedEffect(navigator, activeSearchLocator) {
        val decorable = navigator as? DecorableNavigator ?: return@LaunchedEffect
        val list = activeSearchLocator?.let { locator ->
            listOf(Decoration(id = "search-hit", locator = locator, style = Decoration.Style.Highlight(tint = searchTint)))
        }.orEmpty()
        decorable.applyDecorations(list, "search")
    }

    LaunchedEffect(publication) { positions = publication.positions() }

    // Toque en los bordes: pasar de página. Toque en el centro: mostrar u ocultar los controles.
    LaunchedEffect(navigator) {
        val nav = navigator ?: return@LaunchedEffect
        (nav as? OverflowableNavigator)?.addInputListener(DirectionalNavigationAdapter(nav))
        (nav as? VisualNavigator)?.addInputListener(object : InputListener {
            override fun onTap(event: TapEvent): Boolean {
                toggleControls.value()
                return true
            }
        })
    }

    // Guardado automático del progreso (con una breve espera para no escribir en cada fotograma).
    LaunchedEffect(navigator) {
        val nav = navigator ?: return@LaunchedEffect
        nav.currentLocator.collectLatest { locator ->
            current = locator
            delay(400)
            viewModel.saveProgress(locator)
        }
    }
    DisposableEffect(navigator) {
        onDispose { current?.let { viewModel.saveProgress(it) } }
    }

    // Brillo propio del lector (se restablece al salir).
    val activity = LocalContext.current as? Activity
    DisposableEffect(activity, prefs.readerBrightness) {
        val window = activity?.window
        if (window != null) {
            val params = window.attributes
            params.screenBrightness = if (prefs.readerBrightness >= 0.01f) {
                prefs.readerBrightness
            } else {
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
            window.attributes = params
        }
        onDispose {
            if (window != null) {
                val params = window.attributes
                params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = params
            }
        }
    }

    // Tema y tipografía del EPUB (globales o propias del libro).
    val epubPreferences = EpubPreferences(
        theme = readiumTheme(prefs.theme, systemDark),
        fontSize = typography.fontScale,
        scroll = typography.scroll,
        fontFamily = typography.font.toReadium(),
        publisherStyles = typography.useBookStyles,
        lineHeight = typography.lineHeight,
        pageMargins = typography.pageMargins,
        paragraphSpacing = typography.paragraphSpacing,
        textAlign = if (typography.justify) ReadiumTextAlign.JUSTIFY else ReadiumTextAlign.START,
    )
    LaunchedEffect(navigator, epubPreferences) {
        (navigator as? EpubNavigatorFragment)?.submitPreferences(epubPreferences)
    }

    val matchingBookmarks = remember(current, bookmarks) {
        current?.let { locator -> bookmarks.filter { sameLocation(it, locator) } }.orEmpty()
    }
    val isBookmarked = matchingBookmarks.isNotEmpty()

    val progressLabel = remember(current, positionCount, isPdf) {
        val locator = current
        when {
            locator == null -> ""
            isPdf -> locator.locations.position?.let { p ->
                if (positionCount > 0) "Página $p de $positionCount" else "Página $p"
            } ?: ""
            else -> locator.locations.totalProgression?.let { "${(it * 100).toInt()} %" } ?: ""
        }
    }
    val fraction = (current?.locations?.totalProgression ?: 0.0).toFloat().coerceIn(0f, 1f)

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        when {
            isEpub -> EpubNavigatorHost(publication, ready.initialLocator, selectionCallback, onNavigator)
            isPdf -> PdfNavigatorHost(publication, ready.initialLocator, onNavigator)
            else -> CenteredMessage("Este formato no es compatible.", "Volver", onBack)
        }

        AnimatedVisibility(
            visible = controls,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(motion.interfaceIn<Float>()),
            exit = fadeOut(motion.interfaceOut<Float>()),
        ) {
            Column(Modifier.fillMaxWidth().background(colors.readingBackground)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppTextAction("‹ Volver", onBack)
                    Text(
                        text = ready.book.title,
                        modifier = Modifier.weight(1f).padding(horizontal = Spacing.sm),
                        style = AppTheme.typography.label,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    BookmarkButton(
                        active = isBookmarked,
                        onClick = {
                            val locator = current
                            if (isBookmarked) {
                                matchingBookmarks.forEach { viewModel.deleteBookmark(it.id) }
                            } else if (locator != null) {
                                viewModel.addBookmark(locator, bookmarkLabel(locator, isPdf))
                            }
                        },
                    )
                    if (isEpub) {
                        AppTextAction("Buscar", {
                            activeSearchLocator = null
                            showSearch = true
                        })
                    }
                    AppTextAction("Contenido", { showContents = true })
                }
                AppDivider()
            }
        }

        AnimatedVisibility(
            visible = controls,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(motion.interfaceIn<Float>()),
            exit = fadeOut(motion.interfaceOut<Float>()),
        ) {
            Column(Modifier.fillMaxWidth().background(colors.readingBackground)) {
                Slider(
                    value = seek ?: fraction,
                    onValueChange = { seek = it },
                    onValueChangeFinished = {
                        val target = seek
                        if (target != null && positions.isNotEmpty()) {
                            val index = (target * positions.lastIndex).roundToInt().coerceIn(0, positions.lastIndex)
                            navigator?.go(positions[index])
                        }
                        seek = null
                    },
                    enabled = positions.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md),
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.divider,
                    ),
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = seek?.let { "${(it * 100).toInt()} %" } ?: progressLabel,
                        modifier = Modifier.weight(1f).padding(start = Spacing.sm),
                        style = AppTheme.typography.label,
                        color = colors.textSecondary,
                    )
                    AppTextAction("Ajustes", { showSettings = true })
                }
            }
        }
    }

    if (showContents) {
        ContentsSheet(
            publication = publication,
            bookmarks = bookmarks,
            highlights = highlights,
            showHighlights = isEpub,
            onDismiss = { showContents = false },
            onSelectLink = { link ->
                navigator?.go(link)
                showContents = false
                controls = false
            },
            onSelectBookmark = { bookmark ->
                runCatching { Locator.fromJSON(JSONObject(bookmark.locatorJson)) }.getOrNull()?.let { locator ->
                    navigator?.go(locator)
                }
                showContents = false
                controls = false
            },
            onDeleteBookmark = { viewModel.deleteBookmark(it.id) },
            onSelectHighlight = { highlight ->
                runCatching { Locator.fromJSON(JSONObject(highlight.locatorJson)) }.getOrNull()?.let { locator ->
                    navigator?.go(locator)
                }
                showContents = false
                controls = false
            },
            onEditHighlight = { highlight ->
                showContents = false
                editingHighlightId = highlight.id
            },
        )
    }

    if (showSettings) {
        ReaderSettingsSheet(
            theme = prefs.theme,
            typography = typography,
            perBook = typographyState.perBook,
            isEpub = isEpub,
            onDismiss = { showSettings = false },
            onTheme = viewModel::setTheme,
            brightness = prefs.readerBrightness,
            onBrightness = viewModel::setBrightness,
            onTypography = viewModel::updateTypography,
            onPerBook = viewModel::setPerBook,
        )
    }

    if (showSearch) {
        SearchSheet(
            state = searchState,
            onSearch = { viewModel.search(it) },
            onMore = { viewModel.loadMoreResults() },
            onSelect = { hit ->
                navigator?.go(hit.locator)
                activeSearchLocator = hit.locator
                showSearch = false
                controls = false
            },
            onDismiss = { showSearch = false },
        )
    }

    val editingHighlight = highlights.firstOrNull { it.id == editingHighlightId }
    if (editingHighlight != null) {
        HighlightEditSheet(
            highlight = editingHighlight,
            onDismiss = { editingHighlightId = null },
            onColor = { viewModel.setHighlightColor(editingHighlight.id, it) },
            onNote = {
                viewModel.setHighlightNote(editingHighlight.id, it)
                editingHighlightId = null
            },
            onDelete = {
                viewModel.deleteHighlight(editingHighlight.id)
                editingHighlightId = null
            },
            onGo = {
                runCatching { Locator.fromJSON(JSONObject(editingHighlight.locatorJson)) }.getOrNull()?.let { locator ->
                    navigator?.go(locator)
                }
                editingHighlightId = null
                controls = false
            },
        )
    }

    if (noteEditorId != null) {
        val targetId = noteEditorId
        NoteEditorSheet(
            initial = "",
            onDismiss = { noteEditorId = null },
            onSave = { note ->
                if (targetId != null) viewModel.setHighlightNote(targetId, note)
                noteEditorId = null
            },
        )
    }
}
