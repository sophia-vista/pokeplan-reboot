package app.pokeplan.ui.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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

internal class PanelStart(val layoutId: String? = null, val editing: Boolean = false, val layouts: Boolean = false, val adding: Boolean = false, val configId: String? = null)

/** What every tile and editor of the side panel needs: the launcher's widget environment, the layout being shown and the ways to change it. */
internal class PanelEnv(
    val w: WidgetEnv, val layoutId: String, val editing: Boolean,
    val edit: ((PanelState) -> PanelState) -> Unit,
    val close: () -> Unit, val allApps: () -> Unit,
) {
    val model get() = w.model
    val pixel get() = w.pixel
    val host get() = w.host
    val apps get() = w.apps
    val state: PanelState get() = w.prefs.panelState
    val layout: PanelLayout get() = state.layouts.firstOrNull { it.id == layoutId } ?: state.active

    /** Events and open tasks today: what the Agenda card would list. */
    fun todayCount(): Int {
        val today = model.store.today
        return model.store.todayTasks().count { it.state == TaskState.OPEN } + model.data.events.sumOf { it.occurrences(today, today).size } + w.today.device.count { it.isOn(today) }
    }

    /** The moment as the schedule reads it: epoch day, ISO weekday, minute of the day. */
    fun clock(): Triple<Long, Int, Int> {
        val at = Instant.fromEpochMilliseconds(model.store.nowMillis).toLocalDateTime(TimeZone.currentSystemDefault())
        return Triple(at.date.toEpochDays().toLong(), at.date.dayOfWeek.ordinal + 1, at.hour * 60 + at.minute)
    }
}

/**
 * The side panel over the launcher (`FEATURES/LAUNCHER.md` 8.5). [progress] is 0 (closed) to 1 (open); the launcher moves it with the edge drag,
 * the handle and the gesture job, and this layer draws the dimmed page, the sliding panel and everything in it. Nothing is composed while closed.
 */
@Composable
internal fun PanelLayer(
    w: WidgetEnv, progress: Animatable<Float, AnimationVector1D>, onDrag: (Float) -> Unit, onRelease: (Float) -> Unit, onClose: () -> Unit,
    /** Where the panel starts: the screenshots open it already editing, with a layout, a settings box or the picker showing. */
    start: PanelStart = PanelStart(),
) {
    val visible by remember { derivedStateOf { progress.value > 0.001f } }
    if (!visible) return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panelWidth = minOf(maxWidth * 0.82f, 360.dp)
        val widthPx = with(LocalDensity.current) { panelWidth.toPx() }
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = progress.value }.background(Color.Black.copy(alpha = 0.5f))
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
    var configId by remember { mutableStateOf(start.configId) }
    var undo by remember { mutableStateOf<Pair<String, PanelState>?>(null) }
    val edit: ((PanelState) -> PanelState) -> Unit = { f -> w.onPrefs(w.prefs.withPanel(f(w.prefs.panelState))) }
    val layout = w.prefs.panelState.layouts.firstOrNull { it.id == shown } ?: w.prefs.panelState.active
    val pe = PanelEnv(w, layout.id, editing, edit, onClose, w.onAllApps)
    val pad = if (layout.density == PanelDensity.COMPACT) Spacing.S else Spacing.M

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = pad, end = Spacing.XS, top = Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).defaultMin().clickable(role = Role.Button, onClickLabel = "Choose a layout") { layoutsOpen = !layoutsOpen }.semantics(mergeDescendants = true) { heading(); contentDescription = "${layout.name}, layouts" },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                PmdText(layout.name, pe.pixel)
                Glyph(if (layoutsOpen) "chevron-up" else "chevron-down", Color.White, size = 24.dp)
            }
            PanelIcon("pencil", if (editing) "Done editing" else "Edit the panel", selected = editing) { editing = !editing; if (!editing) { adding = false; configId = null } }
            PanelIcon("close", "Close the side panel", onClick = onClose)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = pad, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(if (layout.density == PanelDensity.COMPACT) Spacing.XS else Spacing.S)) {
            if (layoutsOpen) {
                LayoutSwitcher(pe, onPick = { id ->
                    val (day, iso, minute) = pe.clock()
                    edit { it.pick(id, day, iso, minute) }
                    shown = id; configId = null; layoutsOpen = false
                })
                if (editing) LayoutManager(pe, onShown = { shown = it })
            }
            val components = layout.components.filter { editing || (it.visibility != PanelVisibility.HIDDEN && (it.visibility != PanelVisibility.RELEVANT || panelHasContent(it, pe))) }
            if (editing) {
                PmdText("Press and hold a grip, then drag. Or use the arrows.", pe.pixel, alpha = 0.7f, maxLines = 3)
                components.forEach { c ->
                    androidx.compose.runtime.key(c.id) {
                        EditableTile(c, pe, configId == c.id, onConfig = { configId = if (configId == c.id) null else c.id }, onRemove = {
                            undo = (c.label.ifBlank { c.kind.label }) to w.prefs.panelState
                            edit { it.remove(layout.id, c.id) }
                            if (configId == c.id) configId = null
                        })
                    }
                }
            } else {
                if (components.isEmpty()) PmdText("Nothing here yet. Press the pencil to add something.", pe.pixel, alpha = 0.8f, maxLines = 3)
                PanelRows.pack(components).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Top) {
                        row.forEach { c -> androidx.compose.runtime.key(c.id) { Box(Modifier.weight(1f)) { PanelTile(c, pe) } } }
                        if (row.size == 1 && row[0].size == PanelSize.HALF) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (editing) {
                if (adding) AddPicker(pe, onAdded = { id, needsChoice -> adding = false; if (needsChoice) configId = id }, onCancel = { adding = false })
                else PanelChip(pe, if (layout.components.size >= PanelState.MAX_COMPONENTS) "This layout is full" else "Add something", modifier = Modifier.fillMaxWidth()) {
                    if (layout.components.size < PanelState.MAX_COMPONENTS) adding = true
                }
            }
            Spacer(Modifier.height(Spacing.L))
        }
        undo?.let { (name, before) ->
            Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.12f)).padding(horizontal = pad, vertical = Spacing.XS), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Box(Modifier.weight(1f)) { PmdText("Removed $name", pe.pixel, maxLines = 2) }
                PanelChip(pe, "Undo") { w.onPrefs(w.prefs.withPanel(before)); undo = null }
            }
        }
    }
}

private fun Modifier.defaultMin(): Modifier = this.then(Modifier.height(Spacing.Target))

@Composable
internal fun PanelIcon(glyph: String, description: String, selected: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(Spacing.Target).background(if (selected) Color.White.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Glyph(glyph, Color.White.copy(alpha = if (enabled) 1f else 0.35f), size = 24.dp) }
}

/** One component while editing: its tile, then the grip, arrows, size, settings and remove controls, and its editor when open. */
@Composable
private fun EditableTile(c: PanelComponent, pe: PanelEnv, configOpen: Boolean, onConfig: () -> Unit, onRemove: () -> Unit) {
    var height by remember { mutableIntStateOf(0) }
    var drag by remember { mutableFloatStateOf(0f) }
    var held by remember { mutableStateOf(false) }
    val edit by rememberUpdatedState(pe.edit)
    val layoutId by rememberUpdatedState(pe.layoutId)
    val at = pe.layout.components.indexOfFirst { it.id == c.id }
    val last = pe.layout.components.lastIndex
    Column(
        Modifier.fillMaxWidth().onSizeChanged { height = it.height }.graphicsLayer { translationY = drag; alpha = if (c.visibility == PanelVisibility.HIDDEN) 0.5f else 1f; if (held) { scaleX = 1.02f; scaleY = 1.02f } },
        verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Box(Modifier.weight(1f)) { PanelTile(c, pe) }
            if (c.size == PanelSize.HALF) Spacer(Modifier.weight(1f))
        }
        // Six keys do not fit one row of a narrow panel: they wrap, so none is squeezed under its 48 dp target.
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Box(
                Modifier.size(Spacing.Target).background(if (held) Color.White.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.12f))
                    .semantics { contentDescription = "Reorder ${c.label.ifBlank { c.kind.label }}. Press and hold, then drag." }
                    .pointerInput(c.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { held = true; drag = 0f },
                            onDragEnd = { held = false; drag = 0f },
                            onDragCancel = { held = false; drag = 0f },
                        ) { change, delta ->
                            change.consume()
                            drag += delta.y
                            val step = height.toFloat().coerceAtLeast(1f)
                            if (drag > step * 0.6f) { edit { it.moveBy(layoutId, c.id, 1) }; drag -= step }
                            else if (drag < -step * 0.6f) { edit { it.moveBy(layoutId, c.id, -1) }; drag += step }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { Glyph("drag-and-drop", Color.White, size = 24.dp) }
            PanelIcon("chevron-up", "Move up", enabled = at > 0) { pe.edit { it.moveBy(pe.layoutId, c.id, -1) } }
            PanelIcon("chevron-down", "Move down", enabled = at in 0 until last) { pe.edit { it.moveBy(pe.layoutId, c.id, 1) } }
            if (c.kind.sizes.size > 1) PanelChip(pe, c.size.label) { pe.edit { it.cycleSize(pe.layoutId, c.id) } }
            PanelIcon("sliders", "Settings for ${c.label.ifBlank { c.kind.label }}", selected = configOpen, onClick = onConfig)
            PanelIcon("trash", "Remove ${c.label.ifBlank { c.kind.label }}", onClick = onRemove)
        }
        if (configOpen) PanelEditor(c, pe)
    }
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
