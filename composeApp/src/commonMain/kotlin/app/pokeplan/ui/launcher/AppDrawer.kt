package app.pokeplan.ui.launcher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.BackHandler
import app.pokeplan.ui.CONTENT_MAX_WIDTH
import app.pokeplan.ui.Ease
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.LocalUiSound
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pressScale
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelDisc
import app.pokeplan.ui.theme.PmdFont
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal const val SUITE_TITLE = "PokéLife Suite"
internal const val RECENTS_TITLE = "Recently used"
private const val SUITE_PART = "#suite:"
private const val MIN_COLUMNS = 4
private const val MAX_COLUMNS = 7
private val cellWidth = Spacing.Target + Sizes.Icon
private val drawerWidth get() = CONTENT_MAX_WIDTH
private val waveDepth = Spacing.Target + Spacing.S
private val waveReach = Spacing.Target + Spacing.L
private val letterPitch = Sizes.IconL
private const val MIN_LETTERS = 5
private val plate = Pixel.Night.copy(alpha = 0.55f)

private sealed interface DrawerRow {
    val key: String

    data object Suite : DrawerRow { override val key = "#suite" }
    data object NoSuite : DrawerRow { override val key = "#nosuite" }
    data object Recents : DrawerRow { override val key = "#recents" }
    data object Installed : DrawerRow { override val key = "#installed" }
    data object Empty : DrawerRow { override val key = "#empty" }

    data class Letter(val letter: Char) : DrawerRow { override val key = "#letter:$letter" }

    data class Destination(val place: LauncherDestination) : DrawerRow { override val key = "#place:${place.place.name}" }

    data class Line(val app: LauncherApp) : DrawerRow { override val key = app.key }

    data class Tiles(val apps: List<LauncherApp>, val part: String) : DrawerRow { override val key = "$part${apps.first().key}" }
}

private class DrawerSlot(val row: DrawerRow, val first: Boolean, val last: Boolean, val panel: Boolean)

private fun MutableList<DrawerSlot>.section(rows: List<DrawerRow>, panel: Boolean = false) =
    rows.forEachIndexed { i, row -> add(DrawerSlot(row, i == 0, i == rows.lastIndex, panel)) }

private fun tiles(apps: List<LauncherApp>, columns: Int, part: String): List<DrawerRow> = apps.chunked(columns).map { DrawerRow.Tiles(it, part) }

@Composable
internal fun AppListPage(
    apps: List<LauncherApp>,
    prefs: LauncherPrefs,
    host: LauncherHost,
    onClose: () -> Unit,
    onHold: (LauncherApp) -> Unit,
    onDrawerPrefs: (DrawerPrefs) -> Unit = {},
    onSettings: () -> Unit = {},
    startHidden: Boolean = false,
    pixel: Int = 2,
    active: Boolean = true,
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var hiddenFilter by remember(startHidden) { mutableStateOf(startHidden) }
    val drawer = prefs.drawer
    val grid = drawer.view == DrawerView.GRID
    val searching = query.isNotBlank()
    val categories = remember(apps, prefs) { LauncherList.categories(apps, prefs) }
    val anyHidden = remember(apps, prefs.hidden) { apps.any { it.key in prefs.hidden } }
    val hidden = hiddenFilter && anyHidden
    val category = selectedCategory?.takeIf { it in categories }
    val focus = LocalFocusManager.current
    val ui = LocalUiSound.current

    BackHandler(enabled = active) {
        if (query.isNotEmpty()) { query = ""; focus.clearFocus() } else onClose()
    }

    Box(Modifier.fillMaxSize()) {
        TownBackdrop(prefs.scene, Modifier.fillMaxSize().blur(24.dp))
        Box(Modifier.fillMaxSize().background(Pixel.Night.copy(alpha = 0.6f)))
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            val shown = remember(apps, prefs, query, category, hidden) {
                LauncherList.visible(apps, prefs, query, category.takeUnless { searching || hidden }, hidden)
            }
            val letters = remember(shown) { LauncherList.letters(shown) }
            val indexed = !searching && letters.size > 1 && shown.size > 12
            val gutter = if (indexed) Spacing.Target - Spacing.S else 0.dp
            val columns = ((minOf(maxWidth, drawerWidth) - Spacing.Page * 2 - gutter) / cellWidth).toInt().coerceIn(MIN_COLUMNS, MAX_COLUMNS)
            val slots = remember(apps, prefs, shown, query, hidden, columns) {
                buildList {
                    if (searching) {
                        val places = if (hidden) emptyList() else LauncherSearch.find(query)
                        section((places.map { DrawerRow.Destination(it) } + shown.map { DrawerRow.Line(it) }).ifEmpty { listOf(DrawerRow.Empty) })
                    } else {
                        if (!hidden && drawer.showSuite) {
                            val suite = LauncherList.suite(apps, prefs)
                            section(listOf(DrawerRow.Suite) + when {
                                !drawer.suiteExpanded -> emptyList()
                                suite.isEmpty() -> listOf(DrawerRow.NoSuite)
                                else -> tiles(suite, columns, SUITE_PART)
                            }, panel = true)
                        }
                        val recent = if (!hidden && drawer.showRecents) LauncherList.recent(apps, prefs) else emptyList()
                        if (recent.isNotEmpty()) section(listOf(DrawerRow.Recents) + tiles(recent, columns, "#recent:"), panel = true)
                        section(listOf(DrawerRow.Installed) + if (shown.isEmpty()) listOf(DrawerRow.Empty) else letters.flatMapIndexed { i, (letter, from) ->
                            val group = shown.subList(from, letters.getOrNull(i + 1)?.second ?: shown.size)
                            listOf(DrawerRow.Letter(letter)) + if (grid) tiles(group, columns, "") else group.map { DrawerRow.Line(it) }
                        })
                    }
                }
            }
            val anchors = remember(slots) {
                buildMap { slots.forEachIndexed { i, slot -> (slot.row as? DrawerRow.Letter)?.let { put(it.letter, i) } } }
            }
            val installedAt = remember(slots) { slots.indexOfFirst { it.row == DrawerRow.Installed } }
            val scroll = rememberLazyListState()
            val scope = rememberCoroutineScope()
            val indexTop by remember(installedAt) {
                derivedStateOf {
                    val heading = scroll.layoutInfo.visibleItemsInfo.firstOrNull { it.index == installedAt }
                    when {
                        heading != null -> (heading.offset + heading.size).coerceAtLeast(0)
                        scroll.firstVisibleItemIndex > installedAt -> 0
                        else -> null
                    }
                }
            }
            var jump by remember { mutableStateOf<Job?>(null) }
            var heldTop by remember { mutableStateOf<Int?>(null) }
            LaunchedEffect(query, category, hidden, drawer.view) { scroll.scrollToItem(0) }

            Column(Modifier.widthIn(max = drawerWidth).fillMaxSize()) {
                DrawerSearch(query, { query = it }, hidden, pixel, onSettings = { focus.clearFocus(); onSettings() }, onClose = onClose)
                if (!searching) CategoryFilters(categories, category, anyHidden, hidden, pixel) { picked, showHidden ->
                    selectedCategory = picked
                    hiddenFilter = showHidden
                }
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    LazyColumn(
                        Modifier.fillMaxSize(), state = scroll,
                        contentPadding = PaddingValues(start = Spacing.Page, end = Spacing.Page, bottom = Spacing.Section),
                    ) {
                        items(slots, key = { it.row.key }) { slot ->
                            val beside = !slot.panel && (slot.row is DrawerRow.Letter || slot.row is DrawerRow.Line || slot.row is DrawerRow.Tiles)
                            GroupSlice(slot.first, slot.last, slot.panel, Modifier.padding(end = if (beside) gutter else 0.dp)) {
                                when (val row = slot.row) {
                                    DrawerRow.Suite -> DrawerHeading(SUITE_TITLE, pixel, expanded = drawer.suiteExpanded) { onDrawerPrefs(drawer.copy(suiteExpanded = !drawer.suiteExpanded)) }
                                    DrawerRow.NoSuite -> PmdMenuLine("Choose apps", pixel, icon = "pa-plus", onClick = onSettings)
                                    DrawerRow.Recents -> DrawerHeading(RECENTS_TITLE, pixel)
                                    DrawerRow.Installed -> Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.weight(1f)) { DrawerHeading(if (hidden) "Hidden apps" else "Installed apps", pixel) }
                                        PanelIcon(if (grid) "menu" else "grid-2x2-2", if (grid) "Show as a list" else "Show as a grid") {
                                            ui(Sfx.CURSOR)
                                            onDrawerPrefs(drawer.copy(view = if (grid) DrawerView.LIST else DrawerView.GRID))
                                        }
                                    }
                                    is DrawerRow.Letter -> Box(Modifier.height(Sizes.IconL).padding(start = Spacing.M, bottom = Spacing.S), contentAlignment = Alignment.BottomStart) {
                                        PmdText(row.letter.toString(), pixel, Modifier.semantics { heading() }, alpha = 0.75f)
                                    }
                                    is DrawerRow.Destination -> DrawerLine(row.place.label, pixel, onClick = { host.openApp(row.place.place) }, badge = "PokéLife") {
                                        ItemIcon(row.place.icon, size = Sizes.Icon, description = null)
                                    }
                                    is DrawerRow.Line -> DrawerLine(row.app.label, pixel, onClick = { host.open(row.app.key) }, onHold = { onHold(row.app) }) {
                                        AppIcon(host, row.app.key, Sizes.IconL)
                                    }
                                    is DrawerRow.Tiles -> Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.XS)) {
                                        row.apps.forEach { app ->
                                            DrawerTile(app.suite?.label?.takeIf { row.part == SUITE_PART } ?: app.label, pixel, Modifier.weight(1f), { host.open(app.key) }, { onHold(app) }) {
                                                AppIcon(host, app.key, Spacing.Target)
                                            }
                                        }
                                        repeat(columns - row.apps.size) { Box(Modifier.weight(1f)) }
                                    }
                                    DrawerRow.Empty -> Column {
                                        DrawerHeading(if (searching) "No matches" else "No apps here", pixel)
                                        if (searching) PmdMenuLine("Clear search", pixel) { query = "" }
                                        else if (category != null || hidden) PmdMenuLine("Show all apps", pixel) {
                                            hiddenFilter = false
                                            selectedCategory = null
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (indexed && (heldTop ?: indexTop) != null) LetterScroller(
                        remember(anchors) { anchors.keys.toList() }, pixel,
                        Modifier.align(Alignment.TopEnd).padding(end = Spacing.S), top = { heldTop ?: indexTop ?: 0 },
                        onHold = { heldTop = if (it) indexTop else null },
                    ) { letter ->
                        anchors[letter]?.let { index ->
                            jump?.cancel()
                            jump = scope.launch { scroll.scrollToItem(index) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSearch(query: String, onQuery: (String) -> Unit, hidden: Boolean, pixel: Int, onSettings: () -> Unit, onClose: () -> Unit) {
    val focus = LocalFocusManager.current
    val ui = LocalUiSound.current
    val label = if (hidden) "Search hidden apps" else "Search apps and PokéLife"
    Row(
        Modifier.padding(horizontal = Spacing.Page, vertical = Spacing.S),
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
                    Modifier.fillMaxWidth().heightIn(min = Spacing.Target).background(plate, DialogueShape).padding(horizontal = Spacing.M),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) PmdText(label, pixel, Modifier.clearAndSetSemantics {}, alpha = 0.8f, maxLines = 2)
                    input()
                }
            },
        )
        Row(Modifier.background(plate, DialogueShape)) {
            PanelIcon("settings-cog", "All apps settings") { ui(Sfx.CURSOR); onSettings() }
            PanelIcon("close", "Close all apps") { ui(Sfx.BACK); onClose() }
        }
    }
}

@Composable
private fun DrawerHeading(label: String, pixel: Int, expanded: Boolean? = null, onClick: (() -> Unit)? = null) {
    val fold = if (onClick == null) Modifier else Modifier.rowTap(null, onClick = onClick).semantics { stateDescription = if (expanded == true) "Expanded" else "Collapsed" }
    Row(
        Modifier.fillMaxWidth().then(fold).defaultMinSize(minHeight = Spacing.Target).padding(horizontal = Spacing.M),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PmdText(label, pixel, Modifier.weight(1f).semantics { heading() }, alpha = 0.85f)
        if (expanded != null) Glyph(if (expanded) "chevron-up" else "chevron-down", Color.White, size = Sizes.IconS)
    }
}

@Composable
private fun GroupSlice(first: Boolean, last: Boolean, panel: Boolean, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.padding(top = if (first) Spacing.M else 0.dp).fillMaxWidth().clipToBounds()) {
        if (panel) Box(
            Modifier.matchParentSize().layout { measurable, constraints ->
                val spill = Spacing.Target.roundToPx()
                val above = if (first) 0 else spill
                val below = if (last) 0 else spill
                val whole = measurable.measure(Constraints.fixed(constraints.maxWidth, constraints.maxHeight + above + below))
                layout(constraints.maxWidth, constraints.maxHeight) { whole.place(0, -above) }
            }.background(plate, DialogueShape),
        )
        Box(Modifier.padding(bottom = if (last) Spacing.S else 0.dp), content = content)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.entryTap(onClick: () -> Unit, onHold: (() -> Unit)?): Modifier {
    val ui = LocalUiSound.current
    val source = remember { MutableInteractionSource() }
    return pressScale(source).clip(DialogueShape).focusRing(DialogueShape, Color.White).combinedClickable(
        interactionSource = source, indication = LocalIndication.current, role = Role.Button,
        onLongClickLabel = if (onHold != null) "App options" else null,
        onLongClick = onHold?.let { hold -> { ui(Sfx.LONG_PRESS); hold() } },
        onClick = { ui(Sfx.CONFIRM); onClick() },
    )
}

@Composable
private fun DrawerTile(label: String, pixel: Int, modifier: Modifier, onClick: () -> Unit, onHold: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        modifier.entryTap(onClick, onHold).padding(horizontal = Spacing.XS, vertical = Spacing.S),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        icon()
        Box(Modifier.defaultMinSize(minHeight = (PmdFont.LINE * pixel / LocalDensity.current.density).dp)) { PmdText(label, pixel, maxLines = 2, center = true) }
    }
}

@Composable
private fun DrawerLine(
    label: String, pixel: Int, modifier: Modifier = Modifier, onClick: () -> Unit,
    onHold: (() -> Unit)? = null, badge: String? = null, icon: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().entryTap(onClick, onHold).padding(horizontal = Spacing.M, vertical = Spacing.S),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XL),
    ) {
        Box(Modifier.size(Sizes.IconL), contentAlignment = Alignment.Center) { icon() }
        PmdText(label, pixel, Modifier.weight(1f))
        if (badge != null) PmdText(badge, pixel, alpha = 0.75f)
    }
}

@Composable
private fun CategoryFilters(
    categories: List<AppCategory>, category: AppCategory?, anyHidden: Boolean, hidden: Boolean,
    pixel: Int, onFilter: (AppCategory?, Boolean) -> Unit,
) {
    LazyRow(
        Modifier.fillMaxWidth().semantics { contentDescription = "Category filters" },
        contentPadding = PaddingValues(horizontal = Spacing.Page),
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
        Modifier.defaultMinSize(minWidth = Spacing.Target, minHeight = Spacing.Target).focusRing(DialogueShape, Color.White)
            .selectable(selected = picked, role = Role.Tab) { ui(Sfx.CURSOR); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.defaultMinSize(minWidth = Spacing.Target).background(if (picked) Color.White else plate, DialogueShape).padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS, Alignment.CenterHorizontally),
        ) {
            if (icon != null) ItemIcon(icon, size = Spacing.L, description = null)
            PmdText(label, pixel, onLight = picked)
        }
    }
}

@Composable
private fun LetterScroller(letters: List<Char>, pixel: Int, modifier: Modifier, top: () -> Int, onHold: (Boolean) -> Unit, onLetter: (Char) -> Unit) {
    val currentOnLetter by rememberUpdatedState(onLetter)
    val currentOnHold by rememberUpdatedState(onHold)
    val ui = LocalUiSound.current
    val still = LocalReduceMotion.current
    var held by remember(letters) { mutableStateOf<Char?>(null) }
    var touchY by remember(letters) { mutableStateOf(0f) }
    val bend by animateFloatAsState(if (held != null && !still) 1f else 0f, tween(160, easing = Ease.Smooth))
    fun pick(y: Float, height: Int) {
        if (height <= 0) return
        touchY = y.coerceIn(0f, height.toFloat())
        val letter = letters[(y / height * letters.size).toInt().coerceIn(0, letters.lastIndex)]
        if (letter != held) { held = letter; ui(Sfx.CURSOR); currentOnLetter(letter) }
    }
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val room = constraints.maxHeight
        fun Density.free() = (room - top() - (Spacing.S + Spacing.Section).roundToPx()).coerceAtLeast(0)
        val step by remember(letters, room, density) {
            derivedStateOf { with(density) { ceil(Spacing.L.toPx() * letters.size / free().coerceAtLeast(1)).toInt().coerceIn(1, letters.size) } }
        }
        val groups = remember(letters, step) { letters.chunked(step) }
        if (groups.size >= MIN_LETTERS || step == 1) Box(
            Modifier.layout { measurable, constraints ->
                val free = free()
                val height = minOf((letterPitch * letters.size).roundToPx(), free)
                val placeable = measurable.measure(Constraints.fixed(Spacing.Target.roundToPx(), height))
                layout(placeable.width, constraints.maxHeight) { placeable.place(0, top() + Spacing.S.roundToPx() + (free - height) / 2) }
            },
        ) {
            var tall by remember { mutableStateOf(0) }
            Column(
                Modifier.fillMaxSize().onSizeChanged { tall = it.height }
                    .pointerInput(letters) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            currentOnHold(true)
                            try {
                                pick(down.position.y, size.height)
                                while (true) {
                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    change.consume()
                                    pick(change.position.y, size.height)
                                }
                            } finally {
                                held = null
                                currentOnHold(false)
                            }
                        }
                    }
                    .clearAndSetSemantics {
                        contentDescription = "Alphabetical fast scroll"
                        customActions = letters.map { letter ->
                            CustomAccessibilityAction("Jump to $letter") { currentOnLetter(letter); true }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                groups.forEachIndexed { i, group ->
                    Box(
                        Modifier.weight(group.size.toFloat()).graphicsLayer {
                            val pitch = tall.toFloat() / groups.size
                            val away = (pitch * (i + 0.5f) - touchY) / maxOf(waveReach.toPx(), pitch * 2)
                            translationX = -waveDepth.toPx() * bend * exp(-away * away)
                        },
                        contentAlignment = Alignment.Center,
                    ) { PmdText(group[group.size / 2].toString(), pixel, alpha = 0.9f) }
                }
            }
            held?.let { letter ->
                Box(
                    Modifier.offset { IntOffset(-(waveDepth * bend + Spacing.Target).roundToPx(), (touchY - Spacing.Target.toPx() / 2).roundToInt()) }
                        .size(Spacing.Target).background(Color.White, PixelDisc).clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) { PmdText(letter.toString(), pixel * 2, onLight = true) }
            }
        }
    }
}
