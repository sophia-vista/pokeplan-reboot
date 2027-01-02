package app.pokeplan.ui.screens

import app.pokeplan.ui.LocalPageBackdrop
import app.pokeplan.ui.PageSlide
import app.pokeplan.ui.pageBack
import app.pokeplan.ui.pageFade
import app.pokeplan.ui.pageSpot
import app.pokeplan.ui.rememberPageSpot
import app.pokeplan.ui.theme.LocalChromeColor
import app.pokeplan.ui.theme.LocalPageActive
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.mutableStateListOf
import app.pokeplan.ui.theme.Sizes
import androidx.compose.runtime.remember
import app.pokeplan.ui.pressScale
import app.pokeplan.ui.PixelGlide
import app.pokeplan.ui.pageSlide
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import app.pokeplan.ui.BackHandler
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.CountBadge
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.dialogueBox
import app.pokeplan.ui.theme.frameToneOf
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.GroupLine
import app.pokeplan.ui.theme.IconTile
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.ui.pokemon.label

data class MenuEntry(val key: String, val icon: String, val title: String, val detail: String = "", val badge: Int = 0, val tint: Color = Pixel.Blue,
    val pending: Boolean = false,
    val group: String? = null,
    val sound: app.pokeplan.ui.Sfx = app.pokeplan.ui.Sfx.CURSOR,
    val wide: Boolean = false,
    val count: String = "",
)

private val menuShape = DialogueShape

@Composable
fun MenuGrid(entries: List<MenuEntry>, onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        val rows = mutableListOf<List<MenuEntry>>()
        var pair = mutableListOf<MenuEntry>()
        entries.forEach { e ->
            if (e.wide) { if (pair.isNotEmpty()) rows += pair.also { pair = mutableListOf() }; rows += listOf(e) }
            else { pair += e; if (pair.size == 2) rows += pair.also { pair = mutableListOf() } }
        }
        if (pair.isNotEmpty()) rows += pair
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                row.forEach { e -> if (row.size == 1) MenuCard(e, Modifier.fillMaxWidth(), wide = true) { onOpen(e.key) } else MenuCard(e, Modifier.weight(1f)) { onOpen(e.key) } }
            }
        }
    }
}

@Composable
fun MenuList(entries: List<MenuEntry>, tiles: Boolean = false, onOpen: (String) -> Unit) = GroupBox { MenuRows(entries, tiles, onOpen) }

@Composable
fun MenuRows(entries: List<MenuEntry>, tiles: Boolean = false, onOpen: (String) -> Unit) {
    val ui = app.pokeplan.ui.LocalUiSound.current
    val large = LocalDensity.current.fontScale > 1.3f
    val stacked = LocalDensity.current.fontScale > 1.5f
    Column {
        entries.forEachIndexed { i, e ->
            val newGroup = e.group != null && e.group != entries.getOrNull(i - 1)?.group
            if (i > 0 && !newGroup) GroupLine((if (tiles) Sizes.TileM else Sizes.Icon) + Spacing.M)
            if (newGroup) {
                Text(e.group.orEmpty(), Modifier.fillMaxWidth().padding(top = Spacing.M, bottom = Spacing.S).semantics { heading() }, style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
                GroupLine()
            }
            Row(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).focusRing(menuShape)
                    .clickable(role = Role.Button, enabled = !e.pending) { ui(e.sound); onOpen(e.key) }
                    .semantics(mergeDescendants = true) { contentDescription = listOf(e.title, e.detail, e.count).filter { it.isNotEmpty() }.joinToString(", ") }
                    .padding(vertical = Spacing.M),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                if (tiles) IconTile(e.icon, e.tint) else ItemIcon(e.icon, size = Sizes.Icon, description = null)
                Column(Modifier.weight(1f)) {
                    Text(e.title, style = MaterialTheme.typography.bodyLarge)
                    if (e.detail.isNotEmpty()) Text(e.detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = if (stacked) 4 else if (large) 2 else 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (stacked && e.count.isNotEmpty()) Text(e.count, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                if (e.badge > 0) CountBadge(e.badge)
                if (!stacked && e.count.isNotEmpty()) Text(e.count, style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
                app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
            }
        }
    }
}

@Composable
private fun MenuCard(entry: MenuEntry, modifier: Modifier, wide: Boolean = false, onClick: () -> Unit) {
    val ui = app.pokeplan.ui.LocalUiSound.current
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier
            .let { if (entry.pending) it.alpha(0.5f) else it.pressScale(source) }
            .dialogueBox(tone = frameToneOf(entry.tint))
            .clip(menuShape)
            .focusRing(menuShape)
            .clickable(interactionSource = source, indication = androidx.compose.foundation.LocalIndication.current, role = Role.Button, enabled = !entry.pending) { ui(entry.sound); onClick() }
            .semantics { if (entry.pending) contentDescription = entry.title + ", coming later" else if (entry.detail.isNotEmpty()) contentDescription = entry.title + ", " + entry.detail }
            .padding(horizontal = Spacing.XL, vertical = Spacing.XL),
    ) {
        val picture = @Composable {
            Box(Modifier.size(Sizes.SpriteM).background(entry.tint.copy(alpha = 0.12f), app.pokeplan.ui.theme.PixelDisc), contentAlignment = Alignment.Center) {
                ItemIcon(entry.icon, size = Sizes.SpriteS, description = null)
            }
        }
        if (wide) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
            picture()
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                PixelTitle(entry.title, maxLines = 2)
            }
        } else Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            picture()
            PixelTitle(entry.title, maxLines = 2)
        }
        if (entry.badge > 0) CountBadge(entry.badge, Modifier.align(Alignment.TopEnd))
    }
}

internal class UpSlot {
    val ups = mutableStateListOf<() -> Unit>()
    val up: (() -> Unit)? get() = ups.lastOrNull()
}
private val LocalUpSlot = staticCompositionLocalOf<UpSlot?> { null }

@Composable
internal fun rememberUpSlot(): UpSlot = remember { UpSlot() }

@Composable
internal fun UpProvider(slot: UpSlot, content: @Composable () -> Unit) = CompositionLocalProvider(LocalUpSlot provides slot) { content() }

@Composable
fun UpTo(onUp: () -> Unit) {
    val slot = LocalUpSlot.current
    val current by rememberUpdatedState(onUp)
    if (slot == null) {
        BackHandler(enabled = true) { current() }
        return
    }
    DisposableEffect(slot) {
        val level = { current() }
        slot.ups.add(level)
        onDispose { slot.ups.remove(level) }
    }
}

@Composable
fun SectionGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), content = content)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SectionScaffold(
    title: String, subtitle: String?, onBack: () -> Unit, icon: String? = null, color: Color = Pixel.Chrome,
    trailing: (@Composable () -> Unit)? = null,


    scroll: Boolean = true,
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    bodyModifier: Modifier = Modifier,
    foot: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    footModifier: Modifier = Modifier,
    headFoot: (@Composable () -> Unit)? = null,
    note: app.pokeplan.ui.theme.HeaderNote = app.pokeplan.ui.theme.HeaderNote(),
    content: @Composable () -> Unit,
) {
    val slot = rememberUpSlot()
    val record = app.pokeplan.ui.LocalRecordBack.current
    val back = { slot.up?.invoke() ?: if (record != null) record(onBack) else onBack() }
    BackHandler(enabled = true, onBack = back)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title, subtitle = subtitle, footer = headFoot, onBack = back, color = color, trailing = trailing ?: {}, note = note)
        UpProvider(slot) {
            if (scroll) Column(
                Modifier.weight(1f).then(bodyModifier).verticalScroll(scrollState).pageFrame(),
                verticalArrangement = Arrangement.spacedBy(Spacing.L),
            ) {
                content()
                val inset = app.pokeplan.ui.LocalOverlayInset.current
                if (inset > 0.dp) Spacer(Modifier.height(inset))
            }
            else Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            if (foot != null) PageFoot(footModifier, content = foot)
        }
    }
}

val LocalReduceMotion = staticCompositionLocalOf { false }

@androidx.compose.runtime.Composable
fun app.pokeplan.ui.AppModel.stillMotion(): Boolean = data.settings.reduceMotion || LocalReduceMotion.current

val LocalBuddy = staticCompositionLocalOf<app.pokeplan.core.pokemon.OwnedPokemon?> { null }

@Composable
fun <T> ScreenSwitch(
    target: T, modifier: Modifier = Modifier, depth: (T) -> Int = { 0 }, key: (T) -> Any? = { it }, forgets: (T) -> Boolean = { false }, content: @Composable (T) -> Unit,
) {
    val reduce = LocalReduceMotion.current
    val saved = rememberSaveableStateHolder()
    val way = remember { IntArray(1) }
    val present = remember { mutableStateListOf<Any>() }
    val spot = rememberPageSpot()
    val backdrop = LocalPageBackdrop.current
    val chrome = LocalChromeColor.current
    AnimatedContent(
        target,
        modifier.fillMaxSize().pageSpot(spot).drawWithContent { clipRect(top = -spot.above()) { this@drawWithContent.drawContent() } },
        transitionSpec = {
            val step = depth(targetState).compareTo(depth(initialState))
            way[0] = step
            ContentTransform(EnterTransition.None, ExitTransition.None, targetContentZIndex = if (reduce) 0f else depth(targetState).toFloat(), sizeTransform = null)
        },
        contentKey = key,
        label = "screen",
    ) { page ->
        val progress = if (reduce) null else transition.animateFloat(transitionSpec = { tween(if (way[0] == 0) PixelGlide.FADE_MS else PixelGlide.PAGE_MS, easing = LinearEasing) }, label = "pixels") {
            if (it == androidx.compose.animation.EnterExitState.Visible) 1f else 0f
        }
        val exiting = transition.targetState == androidx.compose.animation.EnterExitState.PostExit
        val active = LocalPageActive.current && !exiting
        val me = remember { Any() }
        val strip = remember { arrayOfNulls<Color>(1) }
        if (active) strip[0] = chrome?.value
        DisposableEffect(me) { present.add(me); onDispose { present.remove(me) } }
        val id = key(page).toString()
        if (exiting && way[0] <= 0 && forgets(page)) SideEffect { saved.removeState(id) }
        saved.SaveableStateProvider(id) {
          CompositionLocalProvider(LocalPageActive provides active) {
            val move = when {
                progress == null -> Modifier
                way[0] == 0 -> Modifier.pageFade({ if (present.lastOrNull() === me) PageSlide.started(progress.value) else 1f }, spot::above)
                else -> Modifier.pageSlide({ if (exiting) 1f - progress.value else progress.value }, deeper = way[0] > 0, over = exiting == (way[0] < 0), above = spot::above)
            }
            Box(Modifier.fillMaxSize().then(move).pageBack(spot, backdrop, Pixel.Paper, { strip[0] }) { !reduce && present.size > 1 }) {
                content(page)
            }
          }
        }
    }
}
