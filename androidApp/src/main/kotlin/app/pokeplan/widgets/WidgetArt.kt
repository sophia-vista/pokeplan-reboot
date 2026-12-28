package app.pokeplan.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.graphics.toArgb
import app.pokeplan.app.ReactionIcon
import app.pokeplan.ui.Footing
import app.pokeplan.ui.Ground
import app.pokeplan.ui.SHADOW_ALPHA
import app.pokeplan.ui.SpriteShadow
import app.pokeplan.ui.StatusKind
import app.pokeplan.ui.emote
import app.pokeplan.ui.footing
import app.pokeplan.ui.lineInside
import app.pokeplan.ui.olderFooting
import app.pokeplan.ui.olderShadow
import app.pokeplan.ui.standingCentre
import app.pokeplan.ui.status
import kotlin.math.roundToInt

object WidgetArt {
    private val cache = LinkedHashMap<String, Bitmap>()

    private const val RESOURCES = "composeResources/res/files"

    private const val MAX_BITMAP_BYTES = 512 * 1024
    private const val MAX_CACHE_BYTES = 16L * 1024 * 1024
    private var cachedBytes = 0L

    private fun asset(context: Context, path: String): Bitmap? = try {
        context.assets.open("$RESOURCES/$path").use { BitmapFactory.decodeStream(it) }
    } catch (e: Exception) {
        null
    }

    @Synchronized
    private fun remember(key: String, make: () -> Bitmap?): Bitmap? {
        cache[key]?.let { return it }
        val bitmap = make() ?: return null
        val capped = capped(bitmap)
        cache[key] = capped
        cachedBytes += capped.byteCount.toLong()
        while (cachedBytes > MAX_CACHE_BYTES && cache.size > 1) {
            val oldest = cache.keys.first()
            cachedBytes -= (cache.remove(oldest)?.byteCount ?: 0).toLong()
        }
        return capped
    }

    private fun capped(bitmap: Bitmap): Bitmap {
        if (bitmap.byteCount <= MAX_BITMAP_BYTES) return bitmap
        val scale = kotlin.math.sqrt(MAX_BITMAP_BYTES.toDouble() / bitmap.byteCount).toFloat()
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, false)
    }

    fun wallpaper(context: Context, name: String, width: Int, height: Int, radius: Float, density: Float, roundBottom: Boolean = true): Bitmap? =
        remember("wall:$name:$width:$height:$radius:$roundBottom:$density") {
            val source = asset(context, "backgrounds/$name.png") ?: return@remember null
            val inner = Bitmap.createBitmap(source, FRAME, FRAME, source.width - 2 * FRAME, source.height - 2 * FRAME)
            val step = (3 * density).roundToInt().coerceAtLeast(1)
            val tileW = inner.width * step
            val tileH = inner.height * step
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.clipPath(roundedPath(width.toFloat(), height.toFloat(), radius, roundBottom))
            val paint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
            var row = 0
            var y = 0
            while (y < height) {
                var column = 0
                var x = 0
                while (x < width) {
                    canvas.save()
                    canvas.translate(x.toFloat(), y.toFloat())
                    canvas.scale(if (column % 2 == 0) 1f else -1f, if (row % 2 == 0) 1f else -1f, tileW / 2f, tileH / 2f)
                    canvas.drawBitmap(inner, null, RectF(0f, 0f, tileW.toFloat(), tileH.toFloat()), paint)
                    canvas.restore()
                    x += tileW
                    column++
                }
                y += tileH
                row++
            }
            out
        }

    private fun roundedPath(width: Float, height: Float, radius: Float, roundBottom: Boolean) = Path().apply {
        val bottom = if (roundBottom) radius else 0f
        addRoundRect(RectF(0f, 0f, width, height), floatArrayOf(radius, radius, radius, radius, bottom, bottom, bottom, bottom), Path.Direction.CW)
    }

    fun scene(context: Context, name: String, darkness: Float, width: Int, height: Int, radius: Float, roundBottom: Boolean = true): Bitmap? {
        val tint = (darkness.coerceIn(0f, 1f) * 20).toInt()
        return remember("scene:$name:$tint:$width:$height:$radius:$roundBottom") {
            val source = asset(context, "scenes/$name.png") ?: return@remember null
            val scale = maxOf(width.toFloat() / source.width, height.toFloat() / source.height)
            val srcW = (width / scale).toInt().coerceAtMost(source.width)
            val srcH = (height / scale).toInt().coerceAtMost(source.height)
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.clipPath(roundedPath(width.toFloat(), height.toFloat(), radius, roundBottom))
            canvas.drawBitmap(
                source, android.graphics.Rect((source.width - srcW) / 2, source.height - srcH, (source.width - srcW) / 2 + srcW, source.height),
                RectF(0f, 0f, width.toFloat(), height.toFloat()), Paint().apply { isFilterBitmap = true },
            )
            if (tint > 0) canvas.drawColor(Color.argb((tint / 20f * 255).toInt(), 0x10, 0x1C, 0x3C))
            out
        }
    }

    private const val CANVAS = 192

    private const val LINE = CANVAS - 12
    private const val PMD_PIXEL = LINE / 32

    private fun standing(sprite: Bitmap, scale: Int, foot: Footing, shadow: SpriteShadow, shadowPixel: Int): Bitmap {
        val out = Bitmap.createBitmap(CANVAS, CANVAS, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val dark = Paint().apply { color = Color.argb((SHADOW_ALPHA * 255).roundToInt(), 0, 0, 0); isAntiAlias = false }
        shadow.rows.forEachIndexed { row, wide ->
            val left = foot.shadowX - wide / 2 * shadowPixel
            val top = foot.shadowY + (row - shadow.half) * shadowPixel
            canvas.drawRect(left.toFloat(), top.toFloat(), (left + wide * shadowPixel).toFloat(), (top + shadowPixel).toFloat(), dark)
        }
        canvas.drawBitmap(Bitmap.createScaledBitmap(sprite, sprite.width * scale, sprite.height * scale, false), foot.left.toFloat(), foot.top.toFloat(), Paint().apply { isFilterBitmap = false })
        return out
    }

    private fun standingOlder(sprite: Bitmap, scale: Int): Bitmap =
        standing(sprite, scale, olderFooting(sprite.width, sprite.height, CANVAS / 2, LINE, scale, PMD_PIXEL), olderShadow(sprite.width, scale, PMD_PIXEL), PMD_PIXEL)

    fun still(context: Context, formId: Int, shiny: Boolean, cosmetic: String? = null): Bitmap? =
        remember("still:$formId:$shiny:$cosmetic") {
            pmdFrames(context, formId, shiny, cosmetic)?.first()?.let { return@remember it }
            val sprite = cosmetic?.let { key -> (if (shiny) asset(context, "cosmetic/$key-shiny.png") else null) ?: asset(context, "cosmetic/$key.png") }
                ?: asset(context, "sprites/${if (shiny) "$formId-shiny" else "$formId"}.png")
                ?: return@remember null
            standingOlder(drawnPart(sprite), 2)
        }

    private fun pmdFrames(context: Context, formId: Int, shiny: Boolean, cosmetic: String?): List<Bitmap>? {
        val id = artId(context, formId, shiny, cosmetic) ?: return null
        return animation(context, id)?.takeIf { it.dir == "pmd" && (!shiny || it.hasShiny) }?.let { frames(context, shiny, it) }
    }

    private fun artId(context: Context, formId: Int, shiny: Boolean, cosmetic: String?): Int? {
        if (cosmetic == null) return formId
        val variant = variants(context)[cosmetic]?.takeIf { id -> animation(context, id)?.let { it.dir == "pmd" && (!shiny || it.hasShiny) } == true }
        if (variant != null) return variant
        return if (asset(context, "cosmetic/$cosmetic.png") != null) null else formId
    }

    private fun drawnPart(sprite: Bitmap): Bitmap {
        val pixels = IntArray(sprite.width * sprite.height)
        sprite.getPixels(pixels, 0, sprite.width, 0, 0, sprite.width, sprite.height)
        val columns = (0 until sprite.width).filter { x -> (0 until sprite.height).any { y -> pixels[y * sprite.width + x] ushr 24 != 0 } }
        val rows = (0 until sprite.height).filter { y -> (0 until sprite.width).any { x -> pixels[y * sprite.width + x] ushr 24 != 0 } }
        if (columns.isEmpty()) return sprite
        return Bitmap.createBitmap(sprite, columns.first(), rows.first(), columns.last() - columns.first() + 1, rows.last() - rows.first() + 1)
    }

    private class Sheet(val dir: String, val art: Int, val width: Int, val height: Int, val times: IntArray, val hasShiny: Boolean, groundRow: String? = null) {
        val ground: Ground? by lazy { groundRow?.let { Ground.of(it, dir) } }
    }

    private var animations: Map<Int, Sheet>? = null

    private fun rows(context: Context, path: String): List<List<String>> = try {
        context.assets.open("$RESOURCES/$path").bufferedReader().readLines().filter { it.isNotBlank() }.map { it.split('\t') }
    } catch (e: Exception) {
        emptyList()
    }

    private var variantIds: Map<String, Int>? = null

    private fun variants(context: Context): Map<String, Int> =
        variantIds ?: rows(context, "pmd/variants.tsv").associate { it[0] to it[1].toInt() }.also { variantIds = it }

    private var groundRows: Map<Int, String>? = null

    private fun groundRows(context: Context): Map<Int, String> = groundRows ?: try {
        context.assets.open("$RESOURCES/pmd/ground.tsv").use { Ground.rows(it.bufferedReader().readText()) }
    } catch (e: Exception) {
        emptyMap()
    }.also { groundRows = it }

    private fun table(context: Context, dir: String, file: String): Map<Int, Sheet> {
        val grounds = if (dir.startsWith("pmd")) groundRows(context) else emptyMap()
        val sheets = rows(context, "$dir/$file").associate { c ->
            val id = c[0].toInt()
            id to Sheet(dir, id, c[2].toInt(), c[3].toInt(), c[4].split(',').map { it.toInt() }.toIntArray(), c[5] == "1", grounds[id])
        }
        if (!dir.startsWith("pmd")) return sheets
        return sheets + rows(context, "pmd/standins.tsv").mapNotNull { (form, art) ->
            sheets[art.toInt()]?.takeIf { form.toInt() !in sheets }?.let { form.toInt() to it }
        }
    }

    private fun animation(context: Context, id: Int): Sheet? {
        if (animations == null) animations = table(context, "animated", "animated.tsv") + table(context, "pmd", "pmd.tsv")
        return animations?.get(id)
    }

    fun idleFrames(context: Context, formId: Int, shiny: Boolean, cosmetic: String? = null): List<Bitmap>? {
        val sheet = artId(context, formId, shiny, cosmetic)?.let { animation(context, it) } ?: return null
        if (sheet.dir == "pmd" && shiny && !sheet.hasShiny) return null
        return frames(context, shiny, sheet)
    }

    private var sleeping: Map<Int, Sheet>? = null

    fun sleepFrames(context: Context, formId: Int, shiny: Boolean, cosmetic: String? = null): List<Bitmap>? {
        if (sleeping == null) sleeping = table(context, "pmd/sleep", "sleep.tsv")
        val id = artId(context, formId, shiny, cosmetic) ?: return null
        val a = sleeping?.get(id)?.takeIf { !shiny || it.hasShiny } ?: return null
        return frames(context, shiny, a)
    }

    private fun frames(context: Context, shiny: Boolean, a: Sheet): List<Bitmap>? {
        val (w, h, times) = Triple(a.width, a.height, a.times)
        val sheet = asset(context, "${a.dir}/${if (shiny) "${a.art}-shiny" else "${a.art}"}.png") ?: asset(context, "${a.dir}/${a.art}.png") ?: return null
        val total = times.sum()
        val count = minOf(MAX_FRAMES, (total + FLIP_MILLIS - 1) / FLIP_MILLIS).coerceAtLeast(1)
        val ground = if (a.dir.startsWith("pmd")) a.ground ?: Ground.under(w) else null
        val fit = LINE / maxOf(w, h + (ground?.raised ?: 0).coerceAtLeast(0))
        val scale = (if (ground != null) minOf(fit, PMD_PIXEL) else fit).coerceAtLeast(1)
        return (0 until count).map { j ->
            val at = (j.toLong() * total / count).toInt()
            var index = 0
            var elapsed = 0
            while (index < times.size - 1 && elapsed + times[index] <= at) { elapsed += times[index]; index++ }
            val picture = Bitmap.createBitmap(sheet, index * w, 0, w, h)
            if (ground == null) standingOlder(picture, scale)
            else standing(picture, scale, footing(ground, h, index, standingCentre(CANVAS, w, ground, scale), lineInside(LINE, CANVAS, ground, scale), scale, reach = 0), ground.shadow, scale)
        }
    }

    const val FLIP_MILLIS = 200
    private const val MAX_FRAMES = 20

    fun item(context: Context, id: String, scale: Int): Bitmap? = remember("item:$id:$scale") {
        val icon = asset(context, "items/$id.png") ?: return@remember null
        Bitmap.createScaledBitmap(icon, icon.width * scale, icon.height * scale, false)
    }

    fun reaction(context: Context, icon: ReactionIcon, targetPx: Int): Bitmap? = remember("reaction:${icon.key}:$targetPx") {
        val kind = icon.status()
        val (source, tint) = if (kind != null) {
            val strip = asset(context, "status/${kind.file}.png") ?: return@remember null
            val frame = when (kind) { StatusKind.SLEEP -> kind.frames - 1; StatusKind.TWINKLE -> 1; else -> kind.frames / 3 }
            Bitmap.createBitmap(strip, frame * kind.cell, 0, kind.cell, strip.height) to null
        } else {
            val emote = icon.emote() ?: return@remember null
            if (emote.item != null) (asset(context, "items/${emote.item}.png") ?: return@remember null) to null
            else (asset(context, "pixelarticons/${emote.glyph}.png") ?: return@remember null) to emote.tint.toArgb()
        }
        val scale = (targetPx / maxOf(source.width, source.height)).coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, source.width * scale, source.height * scale, false)
        if (tint == null) scaled else Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawBitmap(scaled, 0f, 0f, Paint().apply { colorFilter = android.graphics.PorterDuffColorFilter(tint, android.graphics.PorterDuff.Mode.SRC_IN) })
        }
    }

    private const val FRAME = 2
}
