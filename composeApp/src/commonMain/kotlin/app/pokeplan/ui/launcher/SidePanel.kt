package app.pokeplan.ui.launcher

import app.pokeplan.ui.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.TaskState
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import app.pokeplan.app.plan.todayTasks

internal class PanelStart(val layoutId: String? = null, val editing: Boolean = false, val layouts: Boolean = false, val adding: Boolean = false, val configId: String? = null, val query: String = "")

internal class PanelEnv(
    val w: WidgetEnv, val layoutId: String, val editing: Boolean,
    val edit: ((PanelState) -> PanelState) -> Unit,
    val close: () -> Unit, val allApps: () -> Unit,
    val configure: (String) -> Unit = {},
) {
    val model get() = w.model
    val pixel get() = w.pixel
    val host get() = w.host
    val apps get() = w.apps
    val state: PanelState get() = w.prefs.panelState
    val layout: PanelLayout get() = state.layouts.firstOrNull { it.id == layoutId } ?: state.active

    fun todayCount(): Int {
        val today = model.store.today
        return model.store.todayTasks().count { it.state == TaskState.OPEN } + model.data.events.sumOf { it.occurrences(today, today).size } + w.today.device.count { it.isOn(today) }
    }

    fun clock(): Triple<Long, Int, Int> {
        val at = Instant.fromEpochMilliseconds(model.store.nowMillis).toLocalDateTime(TimeZone.currentSystemDefault())
        return Triple(at.date.toEpochDays().toLong(), at.date.dayOfWeek.ordinal + 1, at.hour * 60 + at.minute)
    }
}

@Composable
internal fun PanelLayer(
    w: WidgetEnv, progress: Animatable<Float, AnimationVector1D>, onDrag: (Float) -> Unit, onRelease: (Float) -> Unit, onClose: () -> Unit,
    start: PanelStart = PanelStart(),
) {
    val visible by remember { derivedStateOf { progress.value > 0.001f } }
    if (!visible) return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panelWidth = minOf(maxWidth * 0.82f, 360.dp)
        val widthPx = with(LocalDensity.current) { panelWidth.toPx() }
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = progress.value }.background(Color.Black.copy(alpha = 0.15f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close the side panel", onClick = onClose),
        )
        Box(
            Modifier.width(panelWidth).fillMaxHeight().graphicsLayer { translationX = -(1f - progress.value) * widthPx }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { dx -> onDrag(dx / widthPx) },
                    onDragStopped = { v -> onRelease(v / widthPx) },
                )
                .background(Pixel.Night.copy(alpha = 0.95f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) { PanelSurface(w, onClose, start) }
    }
}

@Composable
private fun PanelSurface(w: WidgetEnv, onClose: () -> Unit, start: PanelStart) {
    val first = remember {
        val (day, iso, minute) = PanelEnv(w, "", false, {}, {}, {}).clock()
        w.prefs.panelState.effective(day, iso, minute).id
    }
    var shown by remember { mutableStateOf(start.layoutId ?: first) }
    var editing by remember { mutableStateOf(start.editing) }
    var layoutsOpen by remember { mutableStateOf(start.layouts) }
    var adding by remember { mutableStateOf(start.adding) }
    var partId by remember { mutableStateOf(start.configId) }
    var query by remember { mutableStateOf(start.query) }
    var actionsOpen by remember { mutableStateOf(false) }
    var undo by remember { mutableStateOf<Pair<String, PanelState>?>(null) }
    val edit: ((PanelState) -> PanelState) -> Unit = { f -> w.onPrefs(w.prefs.withPanel(f(w.prefs.panelState))) }
    val layout = w.prefs.panelState.layouts.firstOrNull { it.id == shown } ?: w.prefs.panelState.active
    val pe = PanelEnv(w, layout.id, editing, edit, onClose, w.onAllApps) { partId = it }
    val part = partId?.let { layout.component(it) }
    val searchable = part == null && !actionsOpen && !layoutsOpen && !editing
    fun remove(c: PanelComponent) {
        undo = (c.label.ifBlank { c.kind.label }) to w.prefs.panelState
        edit { it.remove(layout.id, c.id) }
        partId = null
    }
    BackHandler(enabled = part != null || actionsOpen || layoutsOpen || adding || editing || query.isNotEmpty()) {
        if (query.isNotEmpty()) query = "" else if (part != null) partId = null else if (adding) adding = false else if (actionsOpen) actionsOpen = false else if (layoutsOpen) layoutsOpen = false else editing = false
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalPlainBand provides Color.Transparent) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = Spacing.BoxX, end = Spacing.M, top = Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
                if (part != null || actionsOpen) {
                    PanelText(pe, "Back", Modifier.offset(x = -Spacing.S)) { if (part != null) partId = null else actionsOpen = false }
                    Box(Modifier.weight(1f).padding(start = Spacing.M).semantics { heading() }) { PmdText(part?.let { it.label.ifBlank { it.kind.label } } ?: "Quick actions", pe.pixel) }
                } else {
                    Row(
                        Modifier.weight(1f).height(Spacing.Target).clickable(role = Role.Button, onClickLabel = "Choose a layout") { layoutsOpen = !layoutsOpen; adding = false }
                            .semantics(mergeDescendants = true) { heading(); contentDescription = if (layoutsOpen) "Layouts" else "${layout.name}, layouts" },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        PmdText(if (layoutsOpen) "Layouts" else layout.name, pe.pixel)
                        Glyph(if (layoutsOpen) "chevron-up" else "chevron-down", Color.White, size = 24.dp)
                    }
                    PanelText(pe, if (editing || layoutsOpen) "Done" else "Edit") {
                        if (layoutsOpen) layoutsOpen = false else editing = !editing
                        adding = false
                    }
                }
                PanelIcon("close", "Close the side panel", onClick = onClose)
            }
            PmdRule(pe.pixel, Modifier.padding(horizontal = Spacing.BoxX))
            if (searchable) PmdField(query, { query = it.take(40) }, "Search apps", Modifier.padding(horizontal = Spacing.BoxX, vertical = Spacing.S))
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = Spacing.S)) {
                when {
                    searchable && query.isNotBlank() -> SearchResults(pe, query)
                    part != null -> PartPage(part, pe, onRemove = { remove(part) })
                    actionsOpen -> layout.components.filter { it.kind == PanelKind.ACTION }.forEach { c ->
                        PanelLine(pe, c.label.ifBlank { PanelTarget.of(c.arg)?.label ?: c.kind.label }, "") { partId = c.id }
                    }
                    layoutsOpen -> LayoutsPage(pe, onShown = { shown = it })
                    editing && adding -> AddPicker(pe, onAdded = { id, needsChoice -> adding = false; if (needsChoice) partId = id }, onCancel = { adding = false })
                    editing -> EditList(pe, onPart = { partId = it }, onActions = { actionsOpen = true }, onAdd = { adding = true })
                    else -> PanelParts(pe) { editing = true; adding = true }
                }
                Spacer(Modifier.height(Spacing.L))
            }
            undo?.let { (name, before) ->
                Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.12f)).padding(horizontal = Spacing.BoxX, vertical = Spacing.XS), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Box(Modifier.weight(1f)) { PmdText("Removed $name", pe.pixel, maxLines = 2) }
                    PanelChip(pe, "Undo") { w.onPrefs(w.prefs.withPanel(before)); undo = null }
                }
            }
        }
    }
}

@Composable
private fun PanelParts(pe: PanelEnv, onAdd: () -> Unit) {
    val components = pe.layout.components.filter { it.visibility != PanelVisibility.HIDDEN && (it.visibility != PanelVisibility.RELEVANT || panelHasContent(it, pe)) }
    if (components.isEmpty()) {
        PmdText("Nothing here yet.", pe.pixel, Modifier.padding(horizontal = Spacing.BoxX, vertical = Spacing.M), alpha = 0.8f, maxLines = 3)
        Box(Modifier.padding(horizontal = Spacing.BoxX)) { PanelChip(pe, "Add a part", modifier = Modifier.fillMaxWidth(), onClick = onAdd) }
        return
    }
    val room = if (pe.layout.density == PanelDensity.COMPACT) Spacing.S else Spacing.L
    val actions = components.filter { it.kind == PanelKind.ACTION }
    if (actions.isNotEmpty()) {
        Box(Modifier.padding(bottom = room)) { FlushRows { IconRow(actions.mapNotNull { shortcutOf(it.kind, it.arg, it.label, pe) }, pe) } }
        PmdRule(pe.pixel, Modifier.padding(horizontal = Spacing.BoxX))
    }
    PanelRows.pack(components.filter { it.kind != PanelKind.ACTION }).forEach { row ->
        val own = if (row.any { it.kind == PanelKind.AGENDA }) Spacing.S else 0.dp
        Row(Modifier.fillMaxWidth().padding(vertical = room - own), verticalAlignment = Alignment.Top) {
            row.forEach { c -> androidx.compose.runtime.key(c.id) { Box(Modifier.weight(1f)) { FlushRows { PanelTile(c, pe) } } } }
            if (row.size == 1 && row[0].size == PanelSize.HALF) Spacer(Modifier.weight(1f))
        }
        PmdRule(pe.pixel, Modifier.padding(horizontal = Spacing.BoxX))
    }
}

@Composable
private fun FlushRows(content: @Composable () -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(LocalFlushRows provides true, content = content)

private const val SEARCH_SHOWN = 8

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SearchResults(pe: PanelEnv, query: String) {
    val sound = app.pokeplan.ui.LocalUiSound.current
    val found = LauncherList.visible(pe.apps, pe.w.prefs, query).take(SEARCH_SHOWN)
    if (found.isEmpty()) PmdText("No app matches", pe.pixel, Modifier.padding(horizontal = Spacing.BoxX, vertical = Spacing.M), alpha = 0.8f)
    found.forEach { a ->
        Row(
            Modifier.fillMaxWidth().height(Spacing.Target + Spacing.S).combinedClickable(
                role = Role.Button, onClick = { pe.host.open(a.key); pe.close() },
                onLongClick = { sound(app.pokeplan.ui.Sfx.LONG_PRESS); pe.w.onHoldInPanel(a, null) },
            ).semantics(mergeDescendants = true) { contentDescription = a.label }.padding(horizontal = Spacing.BoxX),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            AppIcon(pe.host, a.key, 32.dp)
            Box(Modifier.weight(1f)) { PmdText(a.label, pe.pixel) }
        }
    }
}

@Composable
private fun EditList(pe: PanelEnv, onPart: (String) -> Unit, onActions: () -> Unit, onAdd: () -> Unit) {
    val units = PanelUnits.of(pe.layout.components)
    units.forEach { unit ->
        val c = unit.first()
        val actions = c.kind == PanelKind.ACTION
        androidx.compose.runtime.key(c.id) {
            val name = if (actions) "Quick actions" else c.label.ifBlank { if (c.kind == PanelKind.APP) PanelRole.of(c.arg)?.label ?: c.kind.label else c.kind.label }
            val value = when {
                actions -> "${unit.size}"
                c.visibility == PanelVisibility.HIDDEN -> "Off"
                c.kind == PanelKind.GROUP -> "${c.items.size}"
                c.kind == PanelKind.APPS -> "${c.appKeys.size}"
                else -> ""
            }
            DragLine(pe, name, value, onMove = { by -> pe.edit { it.moveUnit(pe.layoutId, c.id, by) } }) { if (actions) onActions() else onPart(c.id) }
        }
    }
    val full = pe.layout.components.size >= PanelState.MAX_COMPONENTS
    Box(Modifier.padding(horizontal = Spacing.BoxX, vertical = Spacing.M)) {
        PanelChip(pe, if (full) "This layout is full" else "Add a part", modifier = Modifier.fillMaxWidth()) { if (!full) onAdd() }
    }
    PmdText("Hold a line and drag to move it. Tap it for its options.", pe.pixel, Modifier.padding(horizontal = Spacing.BoxX), alpha = 0.7f, maxLines = 3)
}

@Composable
private fun DragLine(pe: PanelEnv, name: String, value: String, onMove: (Int) -> Unit, onClick: () -> Unit) {
    var height by remember { mutableIntStateOf(0) }
    var drag by remember { mutableFloatStateOf(0f) }
    var held by remember { mutableStateOf(false) }
    val move by rememberUpdatedState(onMove)
    Box(
        Modifier.fillMaxWidth().onSizeChanged { height = it.height }.graphicsLayer { translationY = drag }
            .background(if (held) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { held = true; drag = 0f }, onDragEnd = { held = false; drag = 0f }, onDragCancel = { held = false; drag = 0f },
                ) { change, delta ->
                    change.consume()
                    drag += delta.y
                    val step = height.toFloat().coerceAtLeast(1f)
                    if (drag > step * 0.6f) { move(1); drag -= step } else if (drag < -step * 0.6f) { move(-1); drag += step }
                }
            },
    ) { PanelLine(pe, name, value, grip = true, onClick = onClick) }
}

@Composable
private fun PartPage(c: PanelComponent, pe: PanelEnv, onRemove: () -> Unit) {
    PanelLine(pe, "Show", c.visibility.label) { pe.edit { it.setVisibility(pe.layoutId, c.id, PanelVisibility.entries[(c.visibility.ordinal + 1) % PanelVisibility.entries.size]) } }
    if (c.kind.sizes.size > 1) PanelLine(pe, "Width", c.size.label) { pe.edit { it.cycleSize(pe.layoutId, c.id) } }
    val move = { dir: Int -> pe.edit { s -> if (c.kind == PanelKind.ACTION) s.moveBy(pe.layoutId, c.id, dir) else s.moveUnit(pe.layoutId, c.id, dir) } }
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.BoxX), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Box(Modifier.weight(1f)) { PmdText("Move", pe.pixel) }
        listOf(Triple("chevron-up", "Move up", -1), Triple("chevron-down", "Move down", 1)).forEach { (glyph, name, dir) ->
            Box(
                Modifier.size(Spacing.Target).clickable(role = Role.Button) { move(dir) }.semantics { contentDescription = name },
                contentAlignment = Alignment.Center,
            ) { Glyph(glyph, Color.White, size = 24.dp) }
        }
    }
    PanelEditor(c, pe)
    PanelLine(pe, "Remove", "", tint = Pixel.Yellow, onClick = onRemove)
}

@Composable
internal fun PanelLine(pe: PanelEnv, name: String, value: String, grip: Boolean = false, tint: Color? = null, chevron: Boolean = true, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.BoxX)) {
        Row(
            Modifier.fillMaxWidth().height(Spacing.Target + Spacing.S).clickable(role = Role.Button, onClick = onClick).semantics(mergeDescendants = true) { contentDescription = if (value.isEmpty()) name else "$name, $value" },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            if (grip) Glyph("drag-and-drop", Color.White.copy(alpha = 0.6f), size = 20.dp)
            Box(Modifier.weight(1f)) { PmdText(name, pe.pixel, tint = tint) }
            if (value.isNotEmpty()) PmdText(value, pe.pixel, alpha = 0.75f)
            if (chevron && tint == null) Glyph("chevron-right", Color.White.copy(alpha = 0.6f), size = 20.dp)
        }
        PmdRule(pe.pixel)
    }
}

@Composable
private fun PanelText(pe: PanelEnv, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.height(Spacing.Target).clickable(role = Role.Button, onClick = onClick).padding(horizontal = Spacing.S), contentAlignment = Alignment.Center) { PmdText(text, pe.pixel) }
}

@Composable
internal fun PanelIcon(glyph: String, description: String, selected: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(Spacing.Target).background(if (selected) Color.White.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Glyph(glyph, Color.White.copy(alpha = if (enabled) 1f else 0.35f), size = 24.dp) }
}

@Composable
private fun AddPicker(pe: PanelEnv, onAdded: (id: String, needsChoice: Boolean) -> Unit, onCancel: () -> Unit) {
    fun add(kind: PanelKind, arg: String, label: String, needsChoice: Boolean) {
        val id = pe.layout.nextId()
        pe.edit { it.add(pe.layoutId, kind, arg, label) }
        onAdded(id, needsChoice)
    }
    PmdBox(pe.pixel, Modifier.fillMaxWidth(), compact = true) {
        Column(Modifier.fillMaxWidth()) {
            PmdTitle("Add to this panel", pe.pixel)
            PanelCatalog.byType().forEach { (type, choices) ->
                PmdText(type.label, pe.pixel, Modifier.padding(horizontal = Spacing.S, vertical = Spacing.XS), alpha = 0.7f)
                choices.forEach { ch ->
                    val have = pe.layout.components.any { it.kind == ch.kind && it.arg == ch.arg }
                    PmdMenuLine(ch.label + if (have) "  (added)" else "", pe.pixel, dim = have, onClick = { if (!have) add(ch.kind, ch.arg, "", false) })
                    if (!have) PmdText(ch.blurb, pe.pixel, Modifier.padding(start = Spacing.L, end = Spacing.S, bottom = Spacing.XS), alpha = 0.6f, maxLines = 2)
                }
            }
            PmdText("Needs a choice", pe.pixel, Modifier.padding(horizontal = Spacing.S, vertical = Spacing.XS), alpha = 0.7f)
            PanelCatalog.needsChoice.forEach { kind ->
                PmdMenuLine(kind.label, pe.pixel, onClick = { add(kind, "", if (kind == PanelKind.GROUP) "My group" else "", true) })
                PmdText(kind.blurb, pe.pixel, Modifier.padding(start = Spacing.L, end = Spacing.S, bottom = Spacing.XS), alpha = 0.6f, maxLines = 2)
            }
            PmdRule(pe.pixel, Modifier.padding(vertical = Spacing.XS))
            PmdMenuLine("Cancel", pe.pixel, center = true, onClick = onCancel)
        }
    }
}
