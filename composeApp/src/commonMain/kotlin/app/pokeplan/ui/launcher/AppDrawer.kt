package app.pokeplan.ui.launcher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.BackHandler
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.LocalUiSound
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.UtilityApp
import app.pokeplan.ui.pressScale
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.theme.LocalPmdOnLight
import app.pokeplan.ui.theme.StairShape
import app.pokeplan.ui.theme.pixelRound
import app.pokeplan.ui.theme.OnBand
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.theme.focusRing
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val SUITE_TITLE = "PokéLife Suite"
private const val RECENTS_TITLE = "Recently Used"
private val searchPlate = Color.White.copy(alpha = 0.16f)
private val suiteShape = StairShape(pixelRound(8))

private sealed interface DrawerItem {
    val key: String

    data class Letter(val letter: Char) : DrawerItem {
        override val key = "#letter:$letter"
    }

    data class App(val app: LauncherApp) : DrawerItem {
        override val key = app.key
    }
}

@Composable
internal fun AppListPage(
    apps: List<LauncherApp>,
    prefs: LauncherPrefs,
    host: LauncherHost,
    onClose: () -> Unit,
    onHold: (LauncherApp) -> Unit,
    onDrawerPrefs: (DrawerPrefs) -> Unit = {},
    onLauncherSettings: () -> Unit = {},
    startHidden: Boolean = false,
    pixel: Int = 2,
    active: Boolean = true,
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var hiddenFilter by remember(startHidden) { mutableStateOf(startHidden) }
    var settings by remember { mutableStateOf(false) }
    val drawer = prefs.drawer
    val grid = drawer.view == DrawerView.GRID
    val searching = query.isNotBlank()
    val categories = remember(apps, prefs) { LauncherList.categories(apps, prefs) }
    val anyHidden = remember(apps, prefs.hidden) { apps.any { it.key in prefs.hidden } }
    val hidden = hiddenFilter && anyHidden
    val category = selectedCategory?.takeIf { it in categories }
    val shown = remember(apps, prefs, query, category, hidden) {
        LauncherList.visible(apps, prefs, query, category.takeUnless { searching }, hidden)
    }
    val places = remember(query, hidden) { if (hidden) emptyList() else LauncherSearch.find(query) }
    val suite = remember(apps, prefs) { LauncherList.suite(apps, prefs) }
    val recent = remember(apps, prefs) { LauncherList.recent(apps, prefs) }
    val letters = remember(shown, searching) { if (searching) emptyList() else LauncherList.letters(shown) }
    val rows = remember(shown, letters, grid) {
        val headings = if (grid) emptyMap() else letters.associate { (letter, index) -> index to letter }
        buildList<DrawerItem> {
            shown.forEachIndexed { index, app ->
                headings[index]?.let { add(DrawerItem.Letter(it)) }
                add(DrawerItem.App(app))
            }
        }
    }
    val showSuite = !searching && !hidden && drawer.showSuite
    val showRecent = !searching && !hidden && drawer.showRecents && recent.isNotEmpty()
    val prefixSize = listOf(showSuite, showRecent, !searching, !searching).count { it } + places.size
    val anchors = remember(letters, prefixSize, grid) {
        buildMap {
            letters.forEachIndexed { section, (letter, index) ->
                put(letter, prefixSize + index + if (grid) 0 else section)
            }
        }
    }
    val fastScroll = anchors.size > 1 && shown.size > 12
    val scroll = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var jump by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(query, category, hidden, drawer.view) { scroll.scrollToItem(0) }
    BackHandler(enabled = active) {
        if (settings) settings = false
        else if (query.isNotEmpty()) { query = ""; focus.clearFocus() }
        else onClose()
    }

    Box(Modifier.fillMaxSize()) {
        TownBackdrop(prefs.scene, Modifier.fillMaxSize().blur(8.dp))
        Box(Modifier.fillMaxSize().background(Pixel.Night.copy(alpha = 0.62f)))
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            DrawerSearch(query, { query = it }, hidden, pixel, onSettings = {
                focus.clearFocus()
                settings = true
            }, onClose = onClose)
            Box(Modifier.weight(1f).fillMaxWidth().background(Pixel.Paper)) {
                CompositionLocalProvider(LocalPmdOnLight provides !Pixel.dark) {
                    LazyVerticalGrid(
                        columns = if (grid) GridCells.Adaptive(Spacing.Target + Spacing.L) else GridCells.Fixed(1),
                        state = scroll,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = Spacing.Page,
                            end = if (fastScroll) Spacing.Target else Spacing.Page,
                            bottom = Spacing.Section,
                        ),
                    ) {
                        if (showSuite) item(key = "#suite", span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                Modifier.padding(top = Spacing.S, bottom = Spacing.S)
                                    .clip(suiteShape).background(lerp(Pixel.Panel, Pixel.Blue, 0.1f))
                                    .border(Spacing.Tight / 2, Pixel.Border, suiteShape),
                            ) {
                                PmdMenuLine(
                                    SUITE_TITLE, pixel,
                                    modifier = Modifier.semantics { stateDescription = if (drawer.suiteExpanded) "Expanded" else "Collapsed" },
                                    icon = if (drawer.suiteExpanded) "pa-chevron-down" else "pa-chevron-right",
                                ) { onDrawerPrefs(drawer.copy(suiteExpanded = !drawer.suiteExpanded)) }
                                if (drawer.suiteExpanded) {
                                    if (suite.isEmpty()) PmdMenuLine("Choose shortcuts", pixel) { settings = true }
                                    else DrawerShelf(suite, host, onHold, pixel, utilityStyle = true)
                                }
                            }
                        }
                        if (showRecent) item(key = "#recents", span = { GridItemSpan(maxLineSpan) }) {
                            Column(Modifier.padding(bottom = Spacing.S)) {
                                DrawerHeading(RECENTS_TITLE, pixel)
                                DrawerShelf(recent, host, onHold, pixel)
                            }
                        }
                        if (!searching) {
                            item(key = "#filters", span = { GridItemSpan(maxLineSpan) }) {
                                CategoryFilters(categories, category, anyHidden, hidden, pixel) { picked, showHidden ->
                                    selectedCategory = picked
                                    hiddenFilter = showHidden
                                }
                            }
                            item(key = "#installed", span = { GridItemSpan(maxLineSpan) }) {
                                DrawerHeading(if (hidden) "Hidden Apps" else "Installed Apps", pixel)
                            }
                        }
                        items(places, key = { "#place:${it.place.name}" }, span = { GridItemSpan(maxLineSpan) }) { place ->
                            DrawerDestination(place, host, pixel)
                        }
                        items(rows, key = { it.key }, span = { GridItemSpan(if (it is DrawerItem.Letter) maxLineSpan else 1) }) { row ->
                            when (row) {
                                is DrawerItem.Letter -> DrawerHeading(row.letter.toString(), pixel)
                                is DrawerItem.App -> DrawerApp(row.app, host, onHold, pixel, tile = grid)
                            }
                        }
                        if (rows.isEmpty() && places.isEmpty()) item(key = "#empty", span = { GridItemSpan(maxLineSpan) }) {
                            Column(Modifier.padding(vertical = Spacing.S)) {
                                DrawerHeading(if (searching) "No matches" else "No apps here", pixel)
                                if (!searching && (category != null || hidden)) PmdMenuLine("Show all apps", pixel) {
                                    hiddenFilter = false
                                    selectedCategory = null
                                }
                            }
                        }
                    }
                    if (fastScroll) LetterScroller(anchors.keys.toList(), pixel, Modifier.align(Alignment.CenterEnd)) { letter ->
                        anchors[letter]?.let { index ->
                            jump?.cancel()
                            jump = scope.launch { scroll.scrollToItem(index) }
                        }
                    }
                }
            }
        }

        if (settings && active) DrawerSettings(drawer, onDrawerPrefs, onClose = { settings = false }, onLauncherSettings = {
            settings = false
            onLauncherSettings()
        })
    }
}

@Composable
private fun DrawerSearch(query: String, onQuery: (String) -> Unit, hidden: Boolean, pixel: Int, onSettings: () -> Unit, onClose: () -> Unit) {
    val focus = LocalFocusManager.current
    val label = if (hidden) "Search hidden apps" else "Search apps and PokéLife"
    Row(
        Modifier.padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.S, bottom = Spacing.S),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        BasicTextField(
            query, onQuery, modifier = Modifier.weight(1f).semantics { contentDescription = label },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
            cursorBrush = SolidColor(Color.White),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            decorationBox = { input ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = Spacing.Target).background(searchPlate, DialogueShape).padding(horizontal = Spacing.M),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) PmdText(label, pixel, Modifier.clearAndSetSemantics {}, alpha = 0.8f, maxLines = 2)
                    input()
                }
            },
        )
        OnBand(Pixel.Night) {
            GlyphKey("settings-cog", "Drawer settings", onSettings)
            GlyphKey("close", "Close drawer", onClose, sound = Sfx.BACK)
        }
    }
}

@Composable
private fun DrawerSettings(prefs: DrawerPrefs, onPrefs: (DrawerPrefs) -> Unit, onClose: () -> Unit, onLauncherSettings: () -> Unit) {
    NavSheet("Drawer settings", onClose) {
        PixelChoice(DrawerView.entries, prefs.view, { it?.label.orEmpty() }, { view ->
            if (view != null) onPrefs(prefs.copy(view = view))
        }, label = "App view")
        Column {
            ToggleRow("Show $SUITE_TITLE", prefs.showSuite) { onPrefs(prefs.copy(showSuite = it)) }
            ToggleRow("Show $RECENTS_TITLE", prefs.showRecents) { onPrefs(prefs.copy(showRecents = it)) }
        }
        if (prefs.showSuite) Column {
            SectionLabel("Suite shortcuts")
            UtilityApp.entries.forEach { utility ->
                ToggleRow(utility.label, utility in prefs.shortcuts) { onPrefs(prefs.withShortcut(utility, it)) }
            }
        }
        PixelButton("Launcher settings", onLauncherSettings)
    }
}

@Composable
private fun DrawerHeading(label: String, pixel: Int) {
    PmdText(label, pixel, Modifier.padding(horizontal = Spacing.S, vertical = Spacing.XS).semantics { heading() }, alpha = 0.8f)
}

@Composable
private fun DrawerShelf(apps: List<LauncherApp>, host: LauncherHost, onHold: (LauncherApp) -> Unit, pixel: Int, utilityStyle: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.XS), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        apps.forEach { app ->
            DrawerApp(
                app, host, onHold, pixel, tile = true, utilityStyle = utilityStyle,
                modifier = Modifier.weight(1f),
            )
        }
        repeat(4 - apps.size) { Box(Modifier.weight(1f)) }
    }
}

@Composable
private fun DrawerApp(
    app: LauncherApp, host: LauncherHost, onHold: (LauncherApp) -> Unit, pixel: Int,
    tile: Boolean, utilityStyle: Boolean = false, modifier: Modifier = Modifier,
) {
    val utility = app.utility.takeIf { utilityStyle }
    DrawerEntry(utility?.label ?: app.label, pixel, tile, modifier, onClick = { host.open(app.key) }, onHold = { onHold(app) }) {
        if (utility == null) AppIcon(host, app.key, Sizes.IconS)
        else Box(
            Modifier.defaultMinSize(minWidth = Spacing.Target - Spacing.L, minHeight = Spacing.Target - Spacing.L)
                .background(Pixel.Panel, DialogueShape),
            contentAlignment = Alignment.Center,
        ) { ItemIcon(utility.icon, size = Sizes.IconS, description = null) }
    }
}

@Composable
private fun DrawerDestination(place: LauncherDestination, host: LauncherHost, pixel: Int) {
    DrawerEntry(place.label, pixel, tile = false, onClick = { host.openApp(place.place) }, badge = "PokéLife") {
        ItemIcon(place.icon, size = Sizes.IconS, description = null)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerEntry(
    label: String, pixel: Int, tile: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit,
    onHold: (() -> Unit)? = null, badge: String? = null, icon: @Composable () -> Unit,
) {
    val ui = LocalUiSound.current
    val source = remember { MutableInteractionSource() }
    val hit = modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target)
        .pressScale(source).clip(DialogueShape).focusRing(DialogueShape, Pixel.Blue)
        .combinedClickable(
            interactionSource = source, indication = LocalIndication.current, role = Role.Button,
            onLongClickLabel = if (onHold != null) "App options" else null,
            onLongClick = onHold?.let { hold -> { ui(Sfx.LONG_PRESS); hold() } },
            onClick = { ui(Sfx.CONFIRM); onClick() },
        )
    if (tile) {
        Column(
            hit.padding(horizontal = Spacing.XS, vertical = Spacing.XS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.XS, Alignment.CenterVertically),
        ) {
            icon()
            PmdText(label, pixel, maxLines = 2, center = true)
        }
    } else {
        Row(hit.padding(horizontal = Spacing.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            icon()
            PmdText(label, pixel, Modifier.weight(1f))
            if (badge != null) PmdText(badge, pixel, alpha = 0.65f)
        }
    }
}

@Composable
private fun CategoryFilters(
    categories: List<AppCategory>, category: AppCategory?, anyHidden: Boolean, hidden: Boolean,
    pixel: Int, onFilter: (AppCategory?, Boolean) -> Unit,
) {
    LazyRow(
        Modifier.fillMaxWidth().padding(bottom = Spacing.S).semantics { contentDescription = "Category filters" },
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        item { DrawerChip("All", !hidden && category == null, pixel) { onFilter(null, false) } }
        items(categories, key = { it.name }) { option ->
            DrawerChip(option.label, !hidden && category == option, pixel, option.icon) { onFilter(option, false) }
        }
        if (anyHidden) item { DrawerChip("Hidden", hidden, pixel) { onFilter(null, true) } }
    }
}

@Composable
private fun DrawerChip(label: String, picked: Boolean, pixel: Int, icon: String? = null, onClick: () -> Unit) {
    val ui = LocalUiSound.current
    Box(
        Modifier.defaultMinSize(minWidth = Spacing.Target, minHeight = Spacing.Target).focusRing(DialogueShape, Pixel.Blue)
            .selectable(selected = picked, role = Role.Tab) { ui(Sfx.CURSOR); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.background(if (picked) Pixel.Blue else Pixel.Shade, DialogueShape)
                .padding(horizontal = Spacing.S, vertical = Spacing.XS),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            if (icon != null) ItemIcon(icon, size = Spacing.L, description = null)
            PmdText(label, pixel, onLight = if (picked) Pixel.dark else !Pixel.dark)
        }
    }
}

@Composable
private fun LetterScroller(letters: List<Char>, pixel: Int, modifier: Modifier, onLetter: (Char) -> Unit) {
    val currentOnLetter by rememberUpdatedState(onLetter)
    val ui = LocalUiSound.current
    var last by remember(letters) { mutableStateOf<Char?>(null) }
    fun pick(y: Float, height: Int) {
        if (height <= 0) return
        val index = (y / height * letters.size).toInt().coerceIn(0, letters.lastIndex)
        val letter = letters[index]
        if (letter != last) { last = letter; ui(Sfx.CURSOR); currentOnLetter(letter) }
    }
    BoxWithConstraints(
        modifier.width(Spacing.Target).fillMaxHeight().padding(vertical = Spacing.S)
            .pointerInput(letters) {
                detectDragGestures(
                    onDragStart = { pick(it.y, size.height) },
                    onDragEnd = { last = null },
                    onDragCancel = { last = null },
                ) { change, _ -> change.consume(); pick(change.position.y, size.height) }
            }
            .pointerInput(letters) { detectTapGestures { pick(it.y, size.height); last = null } }
            .clearAndSetSemantics {
                contentDescription = "Alphabetical fast scroll"
                customActions = letters.map { letter ->
                    CustomAccessibilityAction("Jump to $letter") { currentOnLetter(letter); true }
                }
            },
    ) {
        val step = kotlin.math.ceil(Spacing.L * letters.size / maxHeight.coerceAtLeast(Spacing.L)).toInt().coerceAtLeast(1)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            letters.chunked(step).forEach { group ->
                Box(Modifier.weight(group.size.toFloat()), contentAlignment = Alignment.Center) {
                    PmdText(group[group.size / 2].toString(), pixel, alpha = 0.85f)
                }
            }
        }
    }
}
