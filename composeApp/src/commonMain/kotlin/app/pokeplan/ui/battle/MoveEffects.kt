package app.pokeplan.ui.battle

import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.MoveCategory
import app.pokeplan.ui.decodeAsset
import app.pokeplan.world.DiveMoves
import org.jetbrains.compose.resources.ExperimentalResourceApi
import res.Res
import kotlin.math.roundToInt

private const val HIT_FRAMES = 24
private const val HIT_SIZE = 72
private const val HIT_MILLIS = 30

internal class EffectStrip(
    val sheet: ImageBitmap,
    val width: Int,
    val height: Int,
    val times: List<Int>,
    val originX: Int,
    val originY: Int,
) {
    val millis = times.sum()
}

internal class MoveEffect(val strips: List<EffectStrip>) {
    val millis = strips.sumOf { it.millis }
}

private class EffectRow(val width: Int, val height: Int, val times: List<Int>, val originX: Int, val originY: Int)

private class EffectTables(val moves: Map<Int, List<String>>, val strips: Map<String, EffectRow>)

private var tables: EffectTables? = null

@OptIn(ExperimentalResourceApi::class)
private suspend fun lines(path: String) = Res.readBytes(path).decodeToString().lines().filter { it.isNotBlank() }.map { it.split('\t') }

private suspend fun effectTables(): EffectTables = tables ?: EffectTables(
    lines("files/move-fx/moves.tsv").associate { it[0].toInt() to it[2].split(',') },
    lines("files/move-fx/fx.tsv").associate { c ->
        c[0] to EffectRow(c[1].toInt(), c[2].toInt(), c[4].split(',').map { it.toInt() }, c[5].toInt(), c[6].toInt())
    },
).also { tables = it }

internal suspend fun signatureMove(form: FormInfo): Int? {
    val moves = effectTables().moves
    return DiveMoves.known(form.speciesId)
        .filter { it in moves && Dex.move(it)?.category != MoveCategory.STATUS }
        .maxByOrNull { Dex.move(it)?.power ?: 0 }
}

internal suspend fun moveEffect(move: Int?): MoveEffect? {
    val all = effectTables()
    val strips = all.moves[move].orEmpty().mapNotNull { name ->
        val row = all.strips[name] ?: return@mapNotNull null
        decodeAsset("files/move-fx/$name.png")?.let { EffectStrip(it, row.width, row.height, row.times, row.originX, row.originY) }
    }
    if (strips.isNotEmpty()) return MoveEffect(strips)
    return decodeAsset("files/world/fx/hit.png")?.let {
        MoveEffect(listOf(EffectStrip(it, HIT_SIZE, HIT_SIZE, List(HIT_FRAMES) { HIT_MILLIS }, HIT_SIZE / 2, HIT_SIZE / 2)))
    }
}

internal fun DrawScope.moveEffect(effect: MoveEffect, millis: Int, x: Float, y: Float, scale: Int) {
    var left = millis
    if (left < 0) return
    val strip = effect.strips.firstOrNull { if (left < it.millis) true else { left -= it.millis; false } } ?: return
    var frame = 0
    while (left >= strip.times[frame]) {
        left -= strip.times[frame]
        frame++
    }
    drawImage(
        strip.sheet, IntOffset(frame * strip.width, 0), IntSize(strip.width, strip.height),
        IntOffset((x - strip.originX * scale).roundToInt(), (y - strip.originY * scale).roundToInt()),
        IntSize(strip.width * scale, strip.height * scale), filterQuality = FilterQuality.None,
    )
}
