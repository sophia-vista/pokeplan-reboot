package app.pokeplan.ui.gear

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.min

/** GEAR 5.24: a camera with a composition guide over the live view. The photo is saved clean; the guide is only drawn on screen. */
@Composable
internal fun CompositionCameraTool(model: AppModel, onUse: () -> Unit) {
    val host = model.camera
    if (host == null || !host.hasCamera()) return Missing("No camera on this device")
    val foreground = rememberInForeground()
    var granted by remember { mutableStateOf(host.granted()) }
    var asked by remember { mutableStateOf(false) }
    LaunchedEffect(host) {
        if (host.granted()) { granted = true; asked = true } else host.ask { granted = it; asked = true }
    }
    // Coming back from the phone's settings page: look again.
    LaunchedEffect(foreground) { if (foreground) granted = host.granted() }
    if (!granted) {
        if (!asked) return Missing("Asking for the camera")
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                Text("The camera is off", style = MaterialTheme.typography.titleSmall)
                Text("This tool needs the camera to show the guide over the view. Nothing is uploaded and no location is saved.", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("Ask again", { host.ask { granted = it } }, compact = true)
                    PixelButton("Phone settings", { host.openSettings() }, color = Pixel.InkSoft, compact = true)
                }
            }
        }
        return
    }
    CameraBody(model, host, onUse, foreground)
}

@Composable
private fun CameraBody(model: AppModel, host: CameraHost, onUse: () -> Unit, foreground: Boolean) {
    val store = model.store
    val prefs = model.data.gear.camera
    val template = CompositionGuides.byId(prefs.template)
    val shape = PhotoShape.entries.firstOrNull { it.name == prefs.shape } ?: PhotoShape.R4_3
    val flash = CameraFlash.entries.firstOrNull { it.name == prefs.flash } ?: CameraFlash.OFF
    val orientation = if (template == null) 0 else prefs.orientation.mod(template.orientations)
    val levelOn = prefs.levelLine ?: template?.levelByDefault ?: false
    val starred = template != null && template.id in prefs.favourites

    var front by remember { mutableStateOf(false) }
    var controller by remember { mutableStateOf<CameraController?>(null) }
    var status by remember { mutableStateOf(CameraStatus()) }
    var filter by remember { mutableStateOf(GuideFilter.ALL) }
    var note by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var lastPhoto by remember { mutableStateOf<PhotoSaved?>(null) }
    var focus by remember { mutableStateOf<Offset?>(null) }
    var exposure by remember { mutableStateOf(0f) }
    var roll by remember { mutableStateOf<Float?>(null) }
    val latest by rememberUpdatedState(status)

    fun save(change: (CameraPrefs) -> CameraPrefs) = store.changeCamera(change)

    LaunchedEffect(controller, flash) { controller?.setFlash(flash) }
    LaunchedEffect(front) { focus = null; exposure = 0f }
    LaunchedEffect(note) { if (note != null) { delay(3500); note = null } }
    LaunchedEffect(focus) { if (focus != null) { delay(3000); focus = null } }

    // The level line reads the phone's gravity only while this tool is on screen, in front, and the line is on.
    val feed = model.sensors
    DisposableEffect(feed, levelOn, foreground) {
        var stop: (() -> Unit)? = null
        if (feed != null && levelOn && foreground) {
            stop = feed.gravity { g -> CameraLevel.rollDegrees(g)?.let { r -> roll = roll?.let { p -> p + (r - p) * 0.3f } ?: r } }
        } else roll = null
        onDispose { stop?.invoke() }
    }

    fun choose(t: GuideTemplate?) {
        when {
            t == null -> save { it.copy(template = "", orientation = 0) }
            t.id == prefs.template -> {
                val next = t.next(orientation)
                save { it.copy(orientation = next) }
                if (t.orientations > 1) note = "${t.name}, ${next + 1} of ${t.orientations}"
            }
            else -> {
                save { it.copy(template = t.id, orientation = 0) }
                if (prefs.suggestZoom) ZoomChips.suggest(t.suggestedZoom, status.zoomMin, status.zoomMax)?.let { z ->
                    controller?.setZoom(z)
                    note = "Applied the suggested zoom for ${t.name}"
                }
            }
        }
    }

    val win = LocalWindowInfo.current.containerSize
    val portrait = win.height >= win.width
    val aspect = shape.frameAspect(portrait)
    val measurer = rememberTextMeasurer()
    val labelSize = MaterialTheme.typography.labelLarge.fontSize

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Box(Modifier.fillMaxWidth().aspectRatio(aspect).background(Color.Black)) {
            host.Viewfinder(CameraSettings(front, shape, portrait), Modifier.fillMaxSize(), { controller = it }, { status = it })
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
                if (template != null) drawGuides(template.guides(orientation, aspect), Color.White, 2.dp.toPx(), measurer, labelSize)
                if (levelOn) roll?.let { drawLevel(it, measurer, labelSize) }
                focus?.let { drawFocus(it, exposure) }
            }
            note?.let {
                Text(
                    it,
                    Modifier.align(Alignment.TopCenter).padding(Spacing.S).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = Spacing.M, vertical = Spacing.S)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                )
            }
            status.problem?.let {
                Text(it, Modifier.align(Alignment.Center).padding(Spacing.L), color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
            val chips = ZoomChips.build(status.zoomMin, status.zoomMax, status.zoom)
            if (chips.size > 1) Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.S).background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(28.dp)).padding(horizontal = Spacing.XS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                chips.forEach { chip ->
                    Box(
                        Modifier.sizeIn(minWidth = Spacing.Target, minHeight = Spacing.Target)
                            .clickable(role = Role.Button, onClickLabel = "Zoom ${chip.label}") { controller?.setZoom(chip.ratio) }
                            .semantics { selected = chip.selected; contentDescription = "Zoom ${chip.label}" },
                        contentAlignment = Alignment.Center,
                    ) { Text(chip.label, color = if (chip.selected) Pixel.Yellow else Color.White, style = MaterialTheme.typography.titleSmall) }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            if (status.hasFlash) PixelIconButton("zap", flash.label, { save { it.copy(flash = flash.next().name) } }, if (flash != CameraFlash.OFF) Pixel.Tone else Pixel.InkSoft)
            PixelIconButton("sliders", if (levelOn) "Level line on" else "Level line off", { save { it.copy(levelLine = !levelOn) } }, if (levelOn) Pixel.Tone else Pixel.InkSoft)
            PixelButton(shape.label, { save { it.copy(shape = shape.next().name) } }, color = Pixel.InkSoft, compact = true)
            PixelIconButton("reload", if (front) "Use the back camera" else "Use the front camera", { front = !front })
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelIconButton(
                    "heart", if (starred) "Remove ${template?.name} from favourites" else "Add the guide to favourites",
                    { template?.let { t -> save { p -> p.copy(favourites = if (t.id in p.favourites) p.favourites - t.id else p.favourites + t.id) } } },
                    if (starred) Pixel.Tone else Pixel.InkSoft, enabled = template != null,
                )
                PixelIconButton("info-box", "About this guide", { info = !info }, if (info) Pixel.Tone else Pixel.InkSoft, enabled = template != null)
            }
            Shutter(enabled = controller != null && status.ready && !saving) {
                val c = controller ?: return@Shutter
                saving = true
                c.capture { saved, problem ->
                    saving = false
                    if (saved != null) { lastPhoto = saved; note = "Saved to ${saved.place}"; onUse() } else note = problem ?: "The photo could not be saved."
                }
            }
            Spacer(Modifier.width(Spacing.Target * 2 + Spacing.S))
        }

        lastPhoto?.let { p ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Text("Last photo: ${p.place}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 2)
                PixelButton("Open", { host.view(p.uri) }, color = Pixel.InkSoft, compact = true)
            }
        }

        if (info && template != null) TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(template.name, style = MaterialTheme.typography.titleSmall)
                Text(template.tip, style = MaterialTheme.typography.bodyMedium)
                Text(template.description, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (template.orientations > 1) Text("Tap the guide again to change it (${template.orientations} ways).", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Text("Common photographic practice; the lines are drawn on screen and never saved in the photo.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelButton(if (prefs.suggestZoom) "Suggest a zoom: on" else "Suggest a zoom: off", { save { it.copy(suggestZoom = !prefs.suggestZoom) } }, color = Pixel.InkSoft, compact = true)
            }
        }

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            GuideFilter.entries.forEach { f -> PixelButton(f.label, { filter = f }, color = if (f == filter) Pixel.Tone else Pixel.InkSoft, compact = true) }
        }
        val strip = CompositionGuides.strip(filter, prefs.favourites)
        if (strip.isEmpty()) Text("No favourites yet. Tap the heart on a guide you like.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            item(key = "none") { GuideCell(null, prefs.template.isEmpty(), false) { choose(null) } }
            items(strip, key = { it.id }) { t -> GuideCell(t, t.id == prefs.template, t.id in prefs.favourites) { choose(t) } }
        }
    }
}

@Composable
private fun Shutter(enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(72.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Take photo", onClick = onClick)
            .semantics { contentDescription = "Take photo" }
            .border(4.dp, if (enabled) Pixel.Ink else Pixel.InkSoft, CircleShape)
            .padding(Spacing.S)
            .background(if (enabled) Pixel.Ink else Pixel.InkSoft, CircleShape),
    )
}

/** One guide in the strip, drawn as a small picture of itself (never a photo). A null [template] is the plain view. */
@Composable
private fun GuideCell(template: GuideTemplate?, selected: Boolean, starred: Boolean, onClick: () -> Unit) {
    val name = template?.name ?: "None"
    Column(
        Modifier.width(76.dp)
            .clickable(role = Role.Button, onClickLabel = "Use $name", onClick = onClick)
            .semantics { this.selected = selected; contentDescription = if (template == null) "No guide" else "$name. ${template.description}" },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        Box(Modifier.size(76.dp, 100.dp).background(Pixel.Night).border(if (selected) 3.dp else 1.dp, if (selected) Pixel.Tone else Pixel.Border), contentAlignment = Alignment.Center) {
            if (template != null) Canvas(Modifier.fillMaxSize().padding(Spacing.XS)) { drawGuides(template.guides(0, 0.75f), Color.White, 1.2.dp.toPx(), null, TextUnit.Unspecified) }
            else Text("Off", color = Color.White, style = MaterialTheme.typography.titleSmall)
            if (selected) Glyph("check", Color.White, Modifier.align(Alignment.TopEnd).padding(Spacing.Tight), size = 18.dp)
            if (starred) Glyph("heart", Pixel.Yellow, Modifier.align(Alignment.TopStart).padding(Spacing.Tight), size = 16.dp)
        }
        Text(name, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2, color = if (selected) Pixel.Ink else Pixel.InkSoft)
    }
}

// --- drawing -----------------------------------------------------------------------------------------------------------------

/** Draws [guides] over a frame of this scope's size. Dashed lines, each with a faint dark edge so they read on a bright table too. */
internal fun DrawScope.drawGuides(guides: List<Guide>, color: Color, stroke: Float, measurer: TextMeasurer?, labelSize: TextUnit) {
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
                drawText(measurer, g.text, Offset(g.x * w, g.y * h), TextStyle(color = color, fontSize = labelSize, shadow = Shadow(Color.Black, Offset(1f, 1f), 3f)))
            }
        }
    }
}

/** The level line: a fixed faint reference across the middle and a line that tilts against the phone's roll; ticks and a word, not just colour, say it is level. */
private fun DrawScope.drawLevel(roll: Float, measurer: TextMeasurer, labelSize: TextUnit) {
    val level = CameraLevel.isLevel(roll)
    val c = Offset(size.width / 2, size.height / 2)
    val half = size.width * 0.22f
    val tick = 9.dp.toPx()
    val col = if (level) Pixel.Yellow else Color.White
    drawLine(Color.White.copy(alpha = 0.4f), Offset(c.x - half, c.y), Offset(c.x + half, c.y), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    rotate(-roll, c) {
        drawLine(Color.Black.copy(alpha = 0.4f), Offset(c.x - half, c.y), Offset(c.x + half, c.y), 5.dp.toPx())
        drawLine(col, Offset(c.x - half, c.y), Offset(c.x + half, c.y), 3.dp.toPx())
        if (level) {
            drawLine(col, Offset(c.x - half, c.y - tick), Offset(c.x - half, c.y + tick), 3.dp.toPx())
            drawLine(col, Offset(c.x + half, c.y - tick), Offset(c.x + half, c.y + tick), 3.dp.toPx())
        }
    }
    val text = if (level) "Level" else "${abs(roll).toInt().coerceAtLeast(1)}° off"
    drawText(measurer, text, Offset(c.x - 24.dp.toPx(), c.y + tick + 8.dp.toPx()), TextStyle(color = col, fontSize = labelSize, shadow = Shadow(Color.Black, Offset(1f, 1f), 3f)))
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
