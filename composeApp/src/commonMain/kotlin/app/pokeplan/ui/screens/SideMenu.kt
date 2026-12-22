package app.pokeplan.ui.screens

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.pokeplan.ui.Ease
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing

internal const val SIDE_MENU_MS = 220

/** The key of the entry that sits at the foot of the menu. */
private const val SETTINGS_KEY = "SETTINGS"

/** The line icon (assets/pixelarticons) of a menu row, by module and entry key; null for a row nobody has drawn one for. */
internal fun menuGlyph(module: Module, key: String): String? = when (key) {
    "TODAY" -> "home"
    SETTINGS_KEY -> "settings-cog"
    else -> when (module) {
        Module.PLAN -> mapOf("TASKS" to "clipboard", "CALENDAR" to "calendar", "NOTES" to "pencil")
        Module.CARE -> mapOf("ROUTINES" to "repeat", "CALM" to "heart", "DREAM" to "moon")
        Module.HEAL -> mapOf("ACTIVITY" to "zap", "WELLNESS" to "user", "RECORDS" to "clipboard", "GOALS" to "flag", "CONNECTIONS" to "share")
        Module.MINT -> mapOf("ACCOUNTS" to "wallet", "ACTIVITY" to "repeat", "PLANS" to "flag")
        Module.BASE -> mapOf("CHORES" to "check", "BELONGINGS" to "grid-2x2-2", "NOTES" to "pencil")
        Module.LINK -> mapOf("PEOPLE" to "users", "MEMORIES" to "heart", "REMINDERS" to "bell")
        Module.WORLD -> mapOf("EXPLORE" to "map", "TEAMS" to "flag", "TOWN" to "map-pin", "ARCHIVE" to "clipboard", "GAMES" to "star")
    }[key]
}

/** Lets the app's window leave the motion to [SideMenu]; [shown] runs from 0 (closed) to 1 (open). */
@Composable
internal expect fun MenuWindow(shown: () -> Float)

/**
 * A panel from the right edge over a dimmed page, sliding in and out (still under Reduce motion). Back or a tap outside
 * closes it. [content] gets `close`, which slides the panel away and then runs what it is given.
 */
@Composable
internal fun SideMenu(module: Module, onClosed: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit) {
    val reduce = LocalReduceMotion.current
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    var after by remember { mutableStateOf<(() -> Unit)?>(null) }
    val close: (() -> Unit) -> Unit = { then ->
        // The first way out wins: a second tap on the leaving panel does nothing.
        if (state.targetState) { after = then; state.targetState = false }
    }
    val transition = rememberTransition(state, label = "side menu")
    val shown = transition.animateFloat(transitionSpec = { if (reduce) snap() else tween(SIDE_MENU_MS, easing = Ease.Glide) }, label = "shown") {
        if (it) 1f else 0f
    }
    LaunchedEffect(state.isIdle, state.currentState) {
        if (state.isIdle && !state.currentState && !state.targetState) { onClosed(); after?.invoke() }
    }
    Dialog({ close {} }, DialogProperties(usePlatformDefaultWidth = false)) {
        MenuWindow { shown.value }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            // The dimmed page is a sibling of the panel, not its parent, so a screen reader does not read the menu as one button.
            Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = shown.value }.background(Color.Black.copy(alpha = 0.4f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close {} }
                    .semantics { contentDescription = "Close menu" },
            )
            Column(
                Modifier.width(280.dp).fillMaxHeight().graphicsLayer { translationX = (1f - shown.value) * size.width }
                    .windowInsetsPadding(WindowInsets.safeDrawing).background(Pixel.Panel).pointerInput(Unit) { detectTapGestures {} },
            ) {
                Box(Modifier.fillMaxWidth().heightIn(min = 72.dp).background(module.look.header).padding(horizontal = Spacing.L), contentAlignment = Alignment.CenterStart) {
                    Text(module.label, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal), color = Color.White)
                }
                content(close)
            }
        }
    }
}

/** The places of a module: ruled rows with a line icon each, [current] marked, Settings held at the foot, then what the page offers. */
@Composable
internal fun androidx.compose.foundation.layout.ColumnScope.SideMenuRows(
    module: Module, entries: List<MenuEntry>, current: String, page: (@Composable () -> Unit)?, onOpen: (MenuEntry) -> Unit,
) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        val places = entries.filter { it.key != SETTINGS_KEY }
        places.forEachIndexed { i, e ->
            if (e.group != null && e.group != places.getOrNull(i - 1)?.group) {
                Text(
                    e.group, Modifier.fillMaxWidth().padding(start = Spacing.L, end = Spacing.L, top = Spacing.L, bottom = Spacing.XS).semantics { heading() },
                    style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft,
                )
                HorizontalDivider(color = Pixel.Border)
            }
            SideMenuRow(module, e, e.key == current, onOpen)
            HorizontalDivider(color = Pixel.Border)
        }
        if (page != null) Column(Modifier.fillMaxWidth().padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { page() }
    }
    entries.firstOrNull { it.key == SETTINGS_KEY }?.let {
        HorizontalDivider(color = Pixel.Border)
        SideMenuRow(module, it, it.key == current, onOpen)
    }
}

@Composable
private fun SideMenuRow(module: Module, e: MenuEntry, here: Boolean, onOpen: (MenuEntry) -> Unit) {
    val ui = app.pokeplan.ui.LocalUiSound.current
    val accent = module.look.accent
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 54.dp)
            .background(if (here) Pixel.Shade else Color.Transparent)
            .clickable(role = Role.Button, enabled = !e.pending) { ui(e.sound); onOpen(e) }
            .semantics(mergeDescendants = true) {
                contentDescription = listOf(e.title, e.count, if (here) "current section" else "").filter { it.isNotEmpty() }.joinToString(", ")
                if (here) selected = true
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The place the player is in has a bar in the module's colour and a bold title, so it reads without colour too.
        Box(Modifier.width(6.dp).fillMaxHeight().background(if (here) accent else Color.Transparent))
        Row(Modifier.weight(1f).padding(start = Spacing.M, end = Spacing.L, top = Spacing.S, bottom = Spacing.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            val glyph = menuGlyph(module, e.key)
            if (glyph != null) Glyph(glyph, if (here) accent else Pixel.InkSoft) else Box(Modifier.size(24.dp))
            Text(e.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.let { if (here) it.copy(fontWeight = FontWeight.Bold) else it })
            if (e.badge > 0) Box(Modifier.size(22.dp).background(Pixel.Red, DialogueShape), contentAlignment = Alignment.Center) {
                Text("${e.badge}", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
            if (e.count.isNotEmpty()) Text(e.count, style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        }
    }
}
