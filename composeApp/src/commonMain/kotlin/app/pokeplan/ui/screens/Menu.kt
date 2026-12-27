package app.pokeplan.ui.screens

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.mutableStateListOf
import app.pokeplan.ui.theme.Sizes
import androidx.compose.runtime.remember
import app.pokeplan.ui.pressScale
import app.pokeplan.ui.pixelDissolve
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.graphics.graphicsLayer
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
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.dialogueBox
import app.pokeplan.ui.theme.dialogueFillInsetX
import app.pokeplan.ui.theme.dialogueFillInsetY
import app.pokeplan.ui.theme.frameToneOf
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

private fun rowWash(accent: Color): Color = accent.copy(alpha = if (Pixel.dark) 0.18f else 0.13f)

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
fun MenuList(entries: List<MenuEntry>, rowTint: Boolean = false, onOpen: (String) -> Unit) {
    if (rowTint) app.pokeplan.ui.theme.TextBox(contentPadding = PaddingValues(horizontal = dialogueFillInsetX(), vertical = dialogueFillInsetY())) { MenuRows(entries, rowTint, onOpen = onOpen) }
    else app.pokeplan.ui.theme.TextBox { MenuRows(entries, rowTint, onOpen = onOpen) }
}

@Composable
fun MenuRows(entries: List<MenuEntry>, rowTint: Boolean = false, onOpen: (String) -> Unit) {
    val ui = app.pokeplan.ui.LocalUiSound.current
    Column {
        entries.forEachIndexed { i, e ->
            if (i > 0) androidx.compose.material3.HorizontalDivider(color = Pixel.Border)
            if (e.group != null && e.group != entries.getOrNull(i - 1)?.group) {
                Text(
                    e.group.uppercase(), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft,
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.S).semantics { heading() },
                )
                androidx.compose.material3.HorizontalDivider(color = Pixel.Border, modifier = Modifier.padding(top = Spacing.S))
            }
            Row(
                Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                    .then(if (rowTint) Modifier.background(rowWash(e.tint)) else Modifier)
                    .clickable(role = Role.Button, enabled = !e.pending) { ui(e.sound); onOpen(e.key) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = listOf(e.title, if (rowTint) e.detail else "", e.count).filter { it.isNotEmpty() }.joinToString(", ")
                    }
                    .padding(horizontal = if (rowTint) Spacing.L else 0.dp, vertical = Spacing.M),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                ItemIcon(e.icon, size = Sizes.Icon, description = null)
                Column(Modifier.weight(1f)) {
                    Text(e.title, style = MaterialTheme.typography.bodyLarge)
                    if (rowTint && e.detail.isNotEmpty()) Text(e.detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
                if (e.badge > 0) Box(Modifier.size(22.dp).background(Pixel.Red, DialogueShape), contentAlignment = Alignment.Center) {
                    Text("${e.badge}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
                if (e.count.isNotEmpty()) Text(e.count, style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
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
        if (entry.badge > 0) {
            Box(Modifier.align(Alignment.TopEnd).size(26.dp).background(Pixel.Red, DialogueShape), contentAlignment = Alignment.Center) {
                Text("${entry.badge}", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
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
    slim: (@Composable () -> Unit)? = null,
    headFoot: (@Composable () -> Unit)? = null,
    region: Boolean = false,
    content: @Composable () -> Unit,
) {
    val slot = rememberUpSlot()
    val record = app.pokeplan.ui.LocalRecordBack.current
    val back = { slot.up?.invoke() ?: if (record != null) record(onBack) else onBack() }
    BackHandler(enabled = true, onBack = back)
    Column(Modifier.fillMaxSize()) {
        if (region) app.pokeplan.ui.theme.RegionHeader(title, subtitle, back, color, trailing ?: {}, headFoot)
        else if (slim != null) app.pokeplan.ui.theme.SlimHeader(back, color, trailing ?: {}, slim)
        else ScreenHeader(title, subtitle = subtitle, icon = icon, footer = headFoot, onBack = back, color = color, trailing = trailing ?: {})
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

private val LocalInsideSwitch = staticCompositionLocalOf { false }

@Composable
fun <T> ScreenSwitch(target: T, modifier: Modifier = Modifier, depth: (T) -> Int = { 0 }, content: @Composable (T) -> Unit) {
    val reduce = LocalReduceMotion.current
    val saved = rememberSaveableStateHolder()
    val mode = remember { IntArray(1) }
    val outermost = !LocalInsideSwitch.current
    val above = if (outermost) WindowInsets.statusBars.getTop(LocalDensity.current) else 0
    AnimatedContent(
        target,
        modifier.fillMaxSize().drawWithContent { clipRect(top = -above.toFloat()) { this@drawWithContent.drawContent() } },
        transitionSpec = {
            val step = depth(targetState).compareTo(depth(initialState))
            mode[0] = when { step > 0 -> app.pokeplan.ui.PixelMotion.CIRCLE; step < 0 -> app.pokeplan.ui.PixelMotion.WIPE_BACK; else -> app.pokeplan.ui.PixelMotion.DISSOLVE }
            EnterTransition.None togetherWith ExitTransition.None using null
        },
        label = "screen",
    ) { page ->
        val progress = if (reduce) null else transition.animateFloat(transitionSpec = { tween(app.pokeplan.ui.PixelMotion.MS, easing = app.pokeplan.ui.Ease.Glide) }, label = "pixels") {
            if (it == androidx.compose.animation.EnterExitState.Visible) 1f else 0f
        }
        val exiting = transition.targetState == androidx.compose.animation.EnterExitState.PostExit
        val active = app.pokeplan.ui.theme.LocalPageActive.current && !exiting
        saved.SaveableStateProvider(page.toString()) {
          CompositionLocalProvider(app.pokeplan.ui.theme.LocalPageActive provides active, LocalInsideSwitch provides true) {
            Box(
                when {
                    progress == null -> Modifier.fillMaxSize()
                    mode[0] == app.pokeplan.ui.PixelMotion.DISSOLVE -> Modifier.fillMaxSize().graphicsLayer { alpha = progress.value }
                    else -> Modifier.fillMaxSize().pixelDissolve({ progress.value }, mode[0], exiting)
                },
            ) {
                content(page)
            }
          }
        }
    }
}
