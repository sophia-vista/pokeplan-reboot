package app.pokeplan.ui.world

import app.pokeplan.world.DiveAct
import app.pokeplan.world.DiveHit
import app.pokeplan.world.DiveSpot
import app.pokeplan.world.DiveState
import app.pokeplan.world.DiveUnit
import app.pokeplan.ui.SpriteAction
import kotlin.math.roundToInt

internal const val STEP_MILLIS = 140
private const val WINDUP_MILLIS = 150
private const val HURT_MILLIS = 320
private const val EFFECT_MOST = 450
private const val TURN_MOST = 1800
private const val HERO = 0

internal class DiveBeat(val act: DiveAct, val start: Int, val hitAt: Int, val hurtAt: Int, val end: Int, private val effectMillis: Int) {
    fun effect(now: Int): Int? = if (now !in hitAt until hurtAt) null else ((now - hitAt).toFloat() / (hurtAt - hitAt) * effectMillis).toInt()
}

internal class DivePlay(val beats: List<DiveBeat>, private val glideAt: Int, val total: Int) {
    val restAt: Int = (total - STEP_MILLIS / 2).coerceAtLeast(0)

    fun glide(now: Int): Float = ((now - glideAt).toFloat() / STEP_MILLIS).coerceIn(0f, 1f)

    fun acting(id: Int, now: Int): DiveBeat? = beats.firstOrNull { it.act.by == id && now in it.start until it.end }

    fun struck(id: Int, now: Int): Pair<DiveBeat, DiveHit>? =
        beats.firstOrNull { now in it.hurtAt until it.end && it.act.hits.any { hit -> hit.id == id } }?.let { beat -> beat to beat.act.hits.first { it.id == id } }

    fun health(id: Int, now: Int, before: Int, after: Int): Int {
        val hits = beats.filter { beat -> beat.act.hits.any { it.id == id } }
        if (hits.isEmpty() || now >= hits.last().end) return after
        return hits.lastOrNull { now >= it.hurtAt }?.act?.hits?.last { it.id == id }?.left ?: before
    }

    fun gone(id: Int, now: Int): Boolean = now >= (beats.lastOrNull { beat -> beat.act.hits.any { it.id == id } }?.end ?: 0)
}

internal fun divePlay(acts: List<DiveAct>, effectMillis: (Int) -> Int): DivePlay {
    val first = acts.takeWhile { it.by == HERO }
    val lasts = acts.map { WINDUP_MILLIS + effectMillis(it.move).coerceAtMost(EFFECT_MOST) + HURT_MILLIS }
    val pace = minOf(1f, TURN_MOST.toFloat() / lasts.sum().coerceAtLeast(1))
    fun paced(millis: Int) = (millis * pace).roundToInt()
    val beats = ArrayList<DiveBeat>()
    var clock = 0
    var glideAt = 0
    acts.forEachIndexed { i, act ->
        if (i == first.size) { glideAt = clock; clock += STEP_MILLIS }
        val raw = effectMillis(act.move)
        val hitAt = clock + paced(WINDUP_MILLIS)
        val hurtAt = hitAt + paced(raw.coerceAtMost(EFFECT_MOST))
        val end = hurtAt + paced(HURT_MILLIS)
        beats += DiveBeat(act, clock, hitAt, hurtAt, end, raw)
        clock = end
    }
    if (first.size == acts.size) { glideAt = clock; clock += STEP_MILLIS }
    return DivePlay(beats, glideAt, clock)
}

internal fun fallen(state: DiveState, before: DiveState?): List<DiveUnit> {
    val hit = state.acts.flatMap { act -> act.hits.filter { it.left == 0 }.map { it.id } }.toSet()
    return before?.foes.orEmpty().filter { was -> was.id in hit && state.foes.none { it.id == was.id } }
}

internal fun walking(way: DiveSpot): SpriteAction = if (way.x != 0) SpriteAction.WALK_SIDE else if (way.y < 0) SpriteAction.WALK_UP else SpriteAction.WALK_DOWN

internal fun attacking(way: DiveSpot): SpriteAction = if (way.x != 0) SpriteAction.ATTACK_SIDE else if (way.y < 0) SpriteAction.ATTACK_UP else SpriteAction.ATTACK

internal fun flinching(way: DiveSpot): SpriteAction = if (way.x != 0) SpriteAction.HURT_SIDE else SpriteAction.HURT
