package app.pokeplan.ui.gear

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.theme.focusRing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import app.pokeplan.app.CameraPrefs
import app.pokeplan.app.gear.changeCamera
import app.pokeplan.app.platform.SensorFeed
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min

/** GEAR 5.24: the Composition Camera as a GEAR tool. It reads and writes the app's own save; the camera screen itself is [CompositionCamera]. */
@Composable
internal fun CompositionCameraTool(model: AppModel, onUse: () -> Unit, extras: @Composable () -> Unit = {}) {
    val host = model.camera
    if (host == null || !host.hasCamera()) return Missing("No camera on this device")
    val prefs = model.data.gear.camera
    val settings = model.data.settings
    LaunchedEffect(host, prefs, settings.haptics, settings.reduceMotion) { host.keepPrefs(prefs, settings.haptics, settings.reduceMotion) }
    PixelTheme(dark = true) {
        Box(Modifier.fillMaxSize().background(CameraInk).systemBarsPadding()) {
            CameraPermission(host) {
                CompositionCamera(host, prefs, { change -> model.store.changeCamera(change) }, model.sensors, settings.haptics, settings.reduceMotion, onUse, extras = extras)
            }
        }
    }
}

/** Asks for the camera when it is first shown and shows [content] once it is given; otherwise says so, with a way to ask again or open the phone's settings. */
@Composable
fun CameraPermission(host: CameraHost, content: @Composable () -> Unit) {
    val foreground = rememberInForeground()
    var granted by remember { mutableStateOf(host.granted()) }
    var asked by remember { mutableStateOf(false) }
    LaunchedEffect(host) {
        if (host.granted()) { granted = true; asked = true } else host.ask { granted = it; asked = true }
    }
    // Coming back from the phone's settings page: look again.
    LaunchedEffect(foreground) { if (foreground) granted = host.granted() }
    if (granted) { content(); return }
    if (!asked) return Missing("Asking for the camera")
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Text("The camera is off", style = MaterialTheme.typography.titleSmall)
            Text("This tool needs the camera to show the guide over the view. Nothing is uploaded.", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelButton("Ask again", { host.ask { granted = it } }, compact = true)
                PixelButton("Phone settings", { host.openSettings() }, color = Pixel.InkSoft, compact = true)
            }
        }
    }
}

/** The whole screen of the camera's own activity (GEAR 5.24A.4): the theme, a scrolling page and the camera behind its permission. */
@Composable
fun CameraScreen(
    host: CameraHost,
    prefs: CameraPrefs,
    change: ((CameraPrefs) -> CameraPrefs) -> Unit,
    sensors: SensorFeed?,
    hapticsOn: Boolean,
    reduceMotion: Boolean,
    dark: Boolean,
    onOpenApp: (() -> Unit)?,
    startFront: Boolean,
) {
    // The camera is dark whatever the app's look is ([dark] is the app's, and the view needs none of it).
    PixelTheme(dark = true) {
        CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
            Box(Modifier.fillMaxSize().background(CameraInk).systemBarsPadding()) {
                CameraPermission(host) { CompositionCamera(host, prefs, change, sensors, hapticsOn, reduceMotion, onOpenApp = onOpenApp, startFront = startFront) }
            }
        }
    }
}

/**
 * The camera screen (GEAR 5.24, 5.24A): the live view with the guide over it, the controls and the guide strip. It knows nothing of the
 * save: [prefs] come in and [change] sends a change out, so the same screen runs in the app and in the camera's own fast activity
 * (which, over the lock screen, never opens the save). [onUse] is told when a photo was taken; [onOpenApp] adds a button that opens the app.
 */
@Composable
fun CompositionCamera(
    host: CameraHost,
    prefs: CameraPrefs,
    change: ((CameraPrefs) -> CameraPrefs) -> Unit,
    sensors: SensorFeed?,
    hapticsOn: Boolean,
    reduceMotion: Boolean,
    onUse: () -> Unit = {},
    onOpenApp: (() -> Unit)? = null,
    startFront: Boolean = false,
    /** What the screen around the camera adds under Camera settings (GEAR's helper and star). */
    extras: @Composable () -> Unit = {},
) {
    val foreground = rememberInForeground()
    val locked = host.locked
    val template = CompositionGuides.byId(prefs.template)
    val shape = PhotoShape.entries.firstOrNull { it.name == prefs.shape } ?: PhotoShape.R4_3
    val flash = CameraFlash.entries.firstOrNull { it.name == prefs.flash } ?: CameraFlash.OFF
    val enhance = CameraEnhance.entries.firstOrNull { it.name == prefs.enhance } ?: CameraEnhance.OFF
    val orientation = if (template == null) 0 else prefs.orientation.mod(template.orientations)
    val levelOn = prefs.levelLine ?: template?.levelByDefault ?: false
    val starred = template != null && template.id in prefs.favourites

    var front by remember { mutableStateOf(startFront) }
    var controller by remember { mutableStateOf<CameraController?>(null) }
    var status by remember { mutableStateOf(CameraStatus()) }
    var filter by remember { mutableStateOf(GuideFilter.entries.firstOrNull { it.sceneId != null && it.sceneId == prefs.scene } ?: GuideFilter.ALL) }
    var note by remember { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf(CameraSheet.NONE) }
    var saving by remember { mutableStateOf(false) }
    var blink by remember { mutableStateOf(false) }
    var lastPhoto by remember { mutableStateOf<PhotoSaved?>(null) }
    var thumb by remember { mutableStateOf<ImageBitmap?>(null) }
    var focus by remember { mutableStateOf<Offset?>(null) }
    var exposure by remember { mutableStateOf(0f) }
    var roll by remember { mutableStateOf<Float?>(null) }
    val latest by rememberUpdatedState(status)
    val liveController by rememberUpdatedState(controller)
    val scope = rememberCoroutineScope()
    val turns = status.turns.mod(4)
    // Icons and words stay upright to the person holding the phone; the picture and the guide do not move.
    val upright = Modifier.graphicsLayer { rotationZ = -90f * turns }

    fun save(update: (CameraPrefs) -> CameraPrefs) = change(update)

    LaunchedEffect(controller, flash) { controller?.setFlash(flash) }
    LaunchedEffect(controller, prefs.feedback, hapticsOn, prefs.shutterSound) { controller?.setFeedback(prefs.feedback && hapticsOn, prefs.shutterSound) }
    LaunchedEffect(controller, prefs.location) {
        controller?.setLocation(prefs.location && !locked) { given -> if (!given) save { it.copy(location = false) } }
    }
    LaunchedEffect(front) { focus = null; exposure = 0f }
    LaunchedEffect(note) { if (note != null) { delay(3500); note = null } }
    LaunchedEffect(focus) { if (focus != null) { delay(3000); focus = null } }
    LaunchedEffect(lastPhoto) { lastPhoto?.let { p -> thumb = withContext(Dispatchers.Default) { host.thumbnail(p.uri, 160) } } }

    // The level line reads the phone's gravity only while this tool is on screen, in front, and the line is on; it ticks once on reaching level.
    val watch = remember { LevelWatch() }
    DisposableEffect(sensors, levelOn, foreground) {
        var stop: (() -> Unit)? = null
        if (sensors != null && levelOn && foreground) {
            stop = sensors.gravity { g ->
                val r = CameraLevel.rollDegrees(g)
                val next = if (r == null) roll else roll?.let { p -> p + (r - p) * 0.3f } ?: r
                roll = next
                if (watch.update(next)) liveController?.feedback(CameraEffect.LEVEL)
            }
        } else { roll = null; watch.update(null) }
        onDispose { stop?.invoke() }
    }

    fun apply(t: GuideTemplate) {
        save { it.copy(template = t.id, orientation = 0) }
        if (prefs.suggestZoom) ZoomChips.suggest(t.suggestedZoom, status.zoomMin, status.zoomMax)?.let { z ->
            controller?.setZoom(z)
            note = "Applied the suggested zoom for ${t.name}"
        }
    }

    fun choose(t: GuideTemplate?) {
        when {
            t == null -> save { it.copy(template = "", orientation = 0) }
            t.id == prefs.template -> {
                val next = t.next(orientation)
                save { it.copy(orientation = next) }
                if (t.orientations > 1) note = "${t.name}, ${next + 1} of ${t.orientations}"
            }
            else -> apply(t)
        }
    }

    fun pick(f: GuideFilter) {
        filter = f
        if (f.sceneId != null || prefs.scene.isNotEmpty()) save { it.copy(scene = f.sceneId ?: "") }
        val scene = f.sceneId?.let { CompositionGuides.scene(it) } ?: return
        if (scene.front) front = true
        CompositionGuides.byId(scene.guideIds.firstOrNull().orEmpty())?.takeIf { it.id != prefs.template }?.let { apply(it) }
    }

    val win = LocalWindowInfo.current.containerSize
    val portrait = win.height >= win.width
    val aspect = shape.frameAspect(portrait)
    // The guide is built for the shape of the saved photo, then laid onto the window for how the phone is held.
    val guideAspect = shape.frameAspect(DeviceTurns.photoPortrait(portrait, turns))
    val measurer = rememberTextMeasurer()
    val labelSize = MaterialTheme.typography.labelLarge.fontSize

    val openSheet = { next: CameraSheet -> sheet = if (sheet == next) CameraSheet.NONE else next }
    // Sideways the window is too short for a fixed column, so the page scrolls instead.
    val fixed = portrait
    val inset = Modifier.padding(horizontal = Spacing.L)
    Column(
        Modifier.fillMaxSize().then(if (fixed) Modifier else Modifier.verticalScroll(rememberScrollState())).padding(bottom = Spacing.S),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.S), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TopKey(flash.label, enabled = status.hasFlash, onClick = { save { it.copy(flash = flash.next().name) } }, modifier = upright) {
                Glyph("zap", if (!status.hasFlash) Pixel.Border else if (flash != CameraFlash.OFF) Pixel.Yellow else Color.White, size = Sizes.Icon)
            }
            TopKey("Photo shape ${shape.label}", onClick = { save { it.copy(shape = shape.next().name) } }, modifier = upright) {
                Text(shape.label, color = Color.White, style = MaterialTheme.typography.titleSmall)
            }
            TopKey(if (levelOn) "Level line on" else "Level line off", onClick = { save { it.copy(levelLine = !levelOn) } }, modifier = upright) {
                Text("Level", color = if (levelOn) Pixel.Yellow else Color.White, style = MaterialTheme.typography.titleSmall)
            }
            TopKey("Camera settings", onClick = { openSheet(CameraSheet.SETTINGS) }, modifier = upright) {
                Glyph("settings-cog", if (sheet == CameraSheet.SETTINGS) Pixel.Yellow else Color.White, size = Sizes.Icon)
            }
        }

        Box((if (fixed) Modifier.weight(1f) else Modifier.height(SIDEWAYS_VIEW)).fillMaxWidth().clipToBounds(), contentAlignment = Alignment.Center) {
            val cropped = fixed && sheet != CameraSheet.NONE
            Box((if (cropped) Modifier.fillMaxWidth().wrapContentHeight(unbounded = true).aspectRatio(aspect) else Modifier.aspectRatio(aspect)).background(Color.Black)) {
                host.Viewfinder(CameraSettings(front, shape, portrait, enhance), Modifier.fillMaxSize(), { controller = it }, { status = it })
                Canvas(
                    Modifier.fillMaxSize()
                        .pointerInput(controller) {
                            detectTapGestures { p ->
                                val nx = (p.x / size.width).coerceIn(0f, 1f); val ny = (p.y / size.height).coerceIn(0f, 1f)
                                focus = Offset(nx, ny); exposure = 0f
                                controller?.focus(nx, ny); controller?.setExposure(0)
                            }
                        }
                        .pointerInput(controller) {
                            detectTransformGestures { _, _, zoom, _ ->
                                if (zoom != 1f) { val s = latest; controller?.setZoom((s.zoom * zoom).coerceIn(s.zoomMin, s.zoomMax.coerceAtLeast(s.zoomMin))) }
                            }
                        }
                        .pointerInput(focus != null, controller) {
                            if (focus != null) detectVerticalDragGestures { _, dy ->
                                exposure = (exposure - dy / (size.height * 0.5f)).coerceIn(-1f, 1f)
                                val s = latest
                                controller?.setExposure(FrameFit.exposureIndex(exposure, s.exposureLow, s.exposureHigh))
                            }
                        },
                ) {
                    if (template != null) drawGuides(DeviceTurns.onWindow(template.guides(orientation, guideAspect), turns), Color.White, 2.dp.toPx(), measurer, labelSize, turns)
                    if (levelOn) roll?.let { drawLevel(it, turns, measurer, labelSize) }
                    focus?.let { drawFocus(it, exposure) }
                }
                if (blink) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)))
                note?.let {
                    Text(
                        it,
                        Modifier.align(Alignment.TopCenter).padding(Spacing.S).then(upright).background(Color.Black.copy(alpha = 0.6f), PixelShape).padding(horizontal = Spacing.M, vertical = Spacing.S)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                    )
                }
                status.problem?.let {
                    Text(it, Modifier.align(Alignment.Center).padding(Spacing.L).then(upright), color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                }
                val chips = ZoomChips.build(status.zoomMin, status.zoomMax, status.zoom)
                if (chips.size > 1 && sheet == CameraSheet.NONE) Row(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    chips.forEach { chip ->
                        Box(
                            Modifier.sizeIn(minWidth = Spacing.Target, minHeight = Spacing.Target)
                                .clickable(role = Role.Button, onClickLabel = "Zoom ${chip.label}") { controller?.setZoom(chip.ratio) }
                                .semantics { selected = chip.selected; contentDescription = "Zoom ${chip.label}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(ZOOM_DOT).background(Color.Black.copy(alpha = 0.55f), CircleShape), contentAlignment = Alignment.Center) {
                                Text(chip.label, upright, color = if (chip.selected) Pixel.Yellow else Color.White, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        if (sheet == CameraSheet.SETTINGS) Column(
            (if (fixed) Modifier.weight(2.4f).verticalScroll(rememberScrollState()) else Modifier).fillMaxWidth().then(inset),
        ) {
            Text("Camera settings", Modifier.padding(vertical = Spacing.S), style = MaterialTheme.typography.titleMedium, color = Color.White)
            SettingSwitch("Buzz and blink", "When a photo is taken and level is reached", prefs.feedback) { on -> save { it.copy(feedback = on) } }
            SettingSwitch("Shutter sound", "Silent when the phone is", prefs.shutterSound) { on -> save { it.copy(shutterSound = on) } }
            SettingSwitch("Level line", null, levelOn) { on -> save { it.copy(levelLine = on) } }
            SettingSwitch("Zoom to suit the guide", null, prefs.suggestZoom) { on -> save { it.copy(suggestZoom = on) } }
            if (status.enhancements.isNotEmpty()) {
                val options = listOf(CameraEnhance.OFF) + status.enhancements
                CameraRow("Enhance", if (enhance == CameraEnhance.OFF) "Off" else enhance.label) { save { it.copy(enhance = options[(options.indexOf(enhance) + 1).mod(options.size)].name) } }
            }
            if (!locked) {
                SettingSwitch("Add location", "The last place the phone knew", prefs.location) { on -> save { it.copy(location = on) } }
                if (onOpenApp != null) CameraRow("Open PokéLife", "", onOpenApp)
            }
            extras()
        }

        val strip = CompositionGuides.strip(filter, prefs.favourites)
        if (sheet == CameraSheet.GUIDES) Column(Modifier.fillMaxWidth().then(inset), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            // A handle that puts the panel away (the drawing has no Close key).
            Box(
                Modifier.fillMaxWidth().height(Spacing.XL).clickable(role = Role.Button) { openSheet(CameraSheet.GUIDES) }
                    .semantics { contentDescription = "Close all guides" },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(Spacing.Target, Spacing.XS).background(CameraLine)) }
            // The chosen group leads the row, the rest follow round.
            val groups = remember { GuideFilter.entries.let { all -> all.drop(all.indexOf(filter)) + all.take(all.indexOf(filter)) } }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                groups.forEach { f -> FilterKey(f.label, f == filter) { pick(f) } }
            }
            if (strip.isEmpty()) Text("No favourites yet. Tap the heart on a guide you like.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Column(Modifier.heightIn(max = GRID_HEIGHT).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                (listOf<GuideTemplate?>(null) + strip).chunked(GUIDES_PER_ROW).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { t -> GuideCell(t, t?.id.orEmpty() == prefs.template, t != null && t.id in prefs.favourites) { choose(t) } }
                        repeat(GUIDES_PER_ROW - row.size) { Spacer(Modifier.width(GUIDE_WIDTH)) }
                    }
                }
            }
            if (template != null) {
                HorizontalDivider(color = CameraLine)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(template.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(template.tip + if (template.orientations > 1) " Tap it again to turn it." else "", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    TopKey(
                        if (starred) "Remove ${template.name} from favourites" else "Add the guide to favourites",
                        onClick = { save { p -> p.copy(favourites = if (template.id in p.favourites) p.favourites - template.id else p.favourites + template.id) } },
                    ) { Glyph("heart", if (starred) Pixel.Yellow else Color.White, size = Sizes.Icon) }
                }
            }
        }

        if (sheet == CameraSheet.NONE) LazyRow(contentPadding = PaddingValues(horizontal = Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            item(key = "none") { GuideCell(null, prefs.template.isEmpty(), false) { choose(null) } }
            items(strip, key = { it.id }) { t -> GuideCell(t, t.id == prefs.template, t.id in prefs.favourites) { choose(t) } }
        }

        if (sheet != CameraSheet.SETTINGS) Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.XXL), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                val shot = lastPhoto
                val picture = thumb
                if (shot != null && picture != null) {
                    Image(
                        picture, if (locked) "The last photo" else "Open the last photo",
                        Modifier.size(SIDE_KEY).then(upright).border(2.dp, Color.White)
                            .then(if (locked) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = "Open the last photo") { host.view(shot.uri) }),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Shutter(enabled = controller != null && status.ready && !saving) {
                val c = controller ?: return@Shutter
                saving = true
                if (!reduceMotion) scope.launch { blink = true; delay(120); blink = false }
                c.capture { saved, problem ->
                    saving = false
                    if (saved != null) { lastPhoto = saved; note = "Saved"; onUse() } else note = problem ?: "The photo could not be saved."
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                TopKey(if (front) "Use the back camera" else "Use the front camera", { front = !front }, upright.size(SIDE_KEY).border(2.dp, CameraLine)) { Glyph("reload", Color.White, size = Sizes.Icon) }
            }
        }

        if (sheet == CameraSheet.NONE) Box(
            Modifier.fillMaxWidth().heightIn(min = Spacing.Target).clickable(role = Role.Button) { openSheet(CameraSheet.GUIDES) },
            contentAlignment = Alignment.Center,
        ) { Text(if (filter == GuideFilter.ALL) "All guides ^" else "${filter.label}, all guides ^", style = MaterialTheme.typography.bodyMedium, color = Color.White) }
    }
}

/** What is pulled up over the foot of the camera. */
private enum class CameraSheet { NONE, GUIDES, SETTINGS }

private const val GUIDES_PER_ROW = 4
private val GUIDE_WIDTH = 72.dp
private val GRID_HEIGHT = 224.dp
private val ZOOM_DOT = 40.dp
private val SIDE_KEY = 52.dp

// The camera's own near-black, its raised cells and their edges: the same in either app palette.
private val CameraInk = Color(0xFF12131A)
private val CameraCell = Color(0xFF1D1F2B)
private val CameraLine = Color(0xFF3C3F52)
private val SIDEWAYS_VIEW = 240.dp

/** A key of the row above the view: a word or a glyph on the dark, no box round it. */
@Composable
private fun TopKey(description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    Box(
        modifier.sizeIn(minWidth = Spacing.Target, minHeight = Spacing.Target).focusRing(PixelShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** One setting as a line: its name, what it does, and a square switch in the camera's yellow. */
@Composable
private fun SettingSwitch(label: String, detail: String?, on: Boolean, onChange: (Boolean) -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = SIDE_KEY).focusRing(PixelShape).toggleable(value = on, role = Role.Switch, onValueChange = onChange).padding(vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            val tone = if (on) Pixel.Yellow else Pixel.InkSoft
            Box(Modifier.size(44.dp, 24.dp).border(2.dp, tone).padding(Spacing.XS), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                Box(Modifier.size(16.dp).background(tone))
            }
        }
        HorizontalDivider(color = CameraLine)
    }
}

/** A setting line that opens or cycles: its name, the value now and a chevron. */
@Composable
private fun CameraRow(label: String, value: String, onClick: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = SIDE_KEY).focusRing(PixelShape).clickable(role = Role.Button, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Color.White)
            if (value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Glyph("chevron-right", Pixel.InkSoft, size = 16.dp)
        }
        HorizontalDivider(color = CameraLine)
    }
}

/** A group of guides to choose from, boxed, the chosen one in yellow. */
@Composable
private fun FilterKey(label: String, chosen: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = Spacing.Target).focusRing(PixelShape).clickable(role = Role.Button, onClick = onClick).semantics { selected = chosen }
            .border(2.dp, if (chosen) Pixel.Yellow else CameraLine).background(CameraCell).padding(horizontal = Spacing.M),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = MaterialTheme.typography.bodyMedium, color = if (chosen) Pixel.Yellow else Color.White) }
}

@Composable
private fun Shutter(enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(76.dp)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Take photo", onClick = onClick)
            .semantics { contentDescription = "Take photo" }
            .border(4.dp, if (enabled) Color.White else Pixel.InkSoft)
            .padding(Spacing.S)
            .background(if (enabled) Color.White else Pixel.InkSoft),
    )
}

/** One guide in the strip, drawn as a small picture of itself (never a photo). A null [template] is the plain view. */
@Composable
private fun GuideCell(template: GuideTemplate?, selected: Boolean, starred: Boolean, onClick: () -> Unit) {
    val name = template?.name ?: "None"
    Column(
        Modifier.width(GUIDE_WIDTH)
            .clickable(role = Role.Button, onClickLabel = "Use $name", onClick = onClick)
            .semantics { this.selected = selected; contentDescription = if (template == null) "No guide" else "$name. ${template.description}" },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        Box(Modifier.size(GUIDE_WIDTH).background(CameraCell).border(if (selected) 3.dp else 2.dp, if (selected) Pixel.Yellow else CameraLine), contentAlignment = Alignment.Center) {
            if (template != null) Canvas(Modifier.fillMaxSize().padding(Spacing.XS)) { drawGuides(template.guides(0, 0.75f), Color.White, 1.2.dp.toPx(), null, TextUnit.Unspecified) }
            else Text("Off", color = Color.White, style = MaterialTheme.typography.titleSmall)
            if (selected) Glyph("check", Color.White, Modifier.align(Alignment.TopEnd).padding(Spacing.Tight), size = 18.dp)
            if (starred) Glyph("heart", Pixel.Yellow, Modifier.align(Alignment.TopStart).padding(Spacing.Tight), size = 16.dp)
        }
        Text(name, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2, color = if (selected) Pixel.Yellow else Pixel.InkSoft)
    }
}

// --- drawing -----------------------------------------------------------------------------------------------------------------

/** Draws [guides] over a frame of this scope's size. Dashed lines, each with a faint dark edge so they read on a bright table too. */
internal fun DrawScope.drawGuides(guides: List<Guide>, color: Color, stroke: Float, measurer: TextMeasurer?, labelSize: TextUnit, labelTurns: Int = 0) {
    val w = size.width; val h = size.height; val m = min(w, h)
    val dash = PathEffect.dashPathEffect(floatArrayOf(stroke * 6f, stroke * 4f))
    val shadow = Color.Black.copy(alpha = 0.3f)
    guides.forEach { g ->
        when (g) {
            is Guide.Line -> {
                val a = Offset(g.x1 * w, g.y1 * h); val b = Offset(g.x2 * w, g.y2 * h)
                drawLine(shadow, a, b, stroke * 2.2f, pathEffect = dash)
                drawLine(color.copy(alpha = if (g.faint) 0.35f else 0.95f), a, b, stroke, pathEffect = dash)
            }
            is Guide.Ring -> {
                val c = Offset(g.cx * w, g.cy * h); val r = g.r * m
                drawCircle(shadow, r, c, style = Stroke(stroke * 2.2f, pathEffect = dash))
                drawCircle(color, r, c, style = Stroke(stroke, pathEffect = dash))
            }
            is Guide.Box -> {
                val tl = Offset(g.left * w, g.top * h); val sz = Size((g.right - g.left) * w, (g.bottom - g.top) * h)
                drawRect(shadow, tl, sz, style = Stroke(stroke * 2.2f, pathEffect = dash))
                drawRect(color, tl, sz, style = Stroke(stroke, pathEffect = dash))
            }
            is Guide.Shade -> {
                val tl = Offset(g.left * w, g.top * h); val sz = Size((g.right - g.left) * w, (g.bottom - g.top) * h)
                drawRect(Color.Black.copy(alpha = 0.38f), tl, sz)
            }
            is Guide.Curve -> {
                val path = Path()
                g.points.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x * w, y * h) else path.lineTo(x * w, y * h) }
                drawPath(path, shadow, style = Stroke(stroke * 2.2f, pathEffect = dash))
                drawPath(path, color, style = Stroke(stroke, pathEffect = dash))
            }
            is Guide.Mark -> {
                val c = Offset(g.cx * w, g.cy * h)
                drawCircle(shadow, stroke * 3.2f, c)
                drawCircle(color, stroke * 2.2f, c)
            }
            is Guide.Label -> if (measurer != null && labelSize != TextUnit.Unspecified) {
                val at = Offset(g.x * w, g.y * h)
                rotate(-90f * labelTurns, at) { drawText(measurer, g.text, at, TextStyle(color = color, fontSize = labelSize, shadow = Shadow(Color.Black, Offset(1f, 1f), 3f))) }
            }
        }
    }
}

/** The level line: a fixed faint reference across the middle and a line that tilts against the phone's roll (a vertical one when it is held sideways, [turns]); ticks and a word, not just colour, say it is level. */
private fun DrawScope.drawLevel(roll: Float, turns: Int, measurer: TextMeasurer, labelSize: TextUnit) {
    val level = CameraLevel.isLevel(roll)
    val c = Offset(size.width / 2, size.height / 2)
    val half = (if (turns.mod(2) == 1) size.height else size.width) * 0.22f
    val tick = 9.dp.toPx()
    val col = if (level) Pixel.Yellow else Color.White
    rotate(90f * turns.mod(2), c) {
        drawLine(Color.White.copy(alpha = 0.4f), Offset(c.x - half, c.y), Offset(c.x + half, c.y), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    }
    rotate(DeviceTurns.levelLineAngle(roll, turns), c) {
        drawLine(Color.Black.copy(alpha = 0.4f), Offset(c.x - half, c.y), Offset(c.x + half, c.y), 5.dp.toPx())
        drawLine(col, Offset(c.x - half, c.y), Offset(c.x + half, c.y), 3.dp.toPx())
        if (level) {
            drawLine(col, Offset(c.x - half, c.y - tick), Offset(c.x - half, c.y + tick), 3.dp.toPx())
            drawLine(col, Offset(c.x + half, c.y - tick), Offset(c.x + half, c.y + tick), 3.dp.toPx())
        }
    }
    val text = if (level) "Level" else "${abs(roll).toInt().coerceAtLeast(1)}° off"
    rotate(-90f * turns, c) {
        drawText(measurer, text, Offset(c.x - 24.dp.toPx(), c.y + tick + 8.dp.toPx()), TextStyle(color = col, fontSize = labelSize, shadow = Shadow(Color.Black, Offset(1f, 1f), 3f)))
    }
}

/** The focus box and, beside it, the sun that is dragged up or down to set the exposure. */
private fun DrawScope.drawFocus(at: Offset, exposure: Float) {
    val c = Offset(at.x * size.width, at.y * size.height)
    val half = 36.dp.toPx()
    drawRect(Pixel.Yellow, Offset(c.x - half, c.y - half), Size(half * 2, half * 2), style = Stroke(1.5.dp.toPx()))
    val sx = (c.x + half + 18.dp.toPx()).coerceAtMost(size.width - 14.dp.toPx())
    val span = 52.dp.toPx()
    drawLine(Pixel.Yellow.copy(alpha = 0.7f), Offset(sx, c.y - span), Offset(sx, c.y + span), 1.dp.toPx())
    val sy = c.y - exposure * span
    drawCircle(Pixel.Yellow, 5.dp.toPx(), Offset(sx, sy))
    for (i in 0 until 8) {
        val a = i * (kotlin.math.PI / 4).toFloat()
        val dx = kotlin.math.cos(a); val dy = kotlin.math.sin(a)
        drawLine(Pixel.Yellow, Offset(sx + dx * 8.dp.toPx(), sy + dy * 8.dp.toPx()), Offset(sx + dx * 11.dp.toPx(), sy + dy * 11.dp.toPx()), 1.5.dp.toPx())
    }
}
