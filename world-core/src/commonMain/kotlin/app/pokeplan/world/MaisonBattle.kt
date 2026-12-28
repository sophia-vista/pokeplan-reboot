package app.pokeplan.world

import app.pokeplan.core.dex.Effectiveness
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.MoveCategory
import app.pokeplan.core.dex.MoveInfo
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.TypeChart
import kotlin.random.Random

object MaisonBattle {
    private const val LEVEL = 50
    private const val TURNS_MOST = 200
    private const val CRIT_ONE_IN = 24

    class Side(val form: FormInfo, val power: Double = 1.0, val bulk: Double = 1.0)

    private class Fighter(side: Side) {
        val types = side.form.types
        val stats = side.form.stats
        val moves = MaisonMoves.best(side.form)
        val power = side.power
        val most = ((hp(stats.hp) * side.bulk).toInt()).coerceAtLeast(1)
        var left = most
        val speed = stat(stats.speed)
        lateinit var damage: DoubleArray
        val alive: Boolean get() = left > 0
    }

    private fun hp(base: Int): Int = (2 * base + 31) * LEVEL / 100 + LEVEL + 10

    private fun stat(base: Int): Int = (2 * base + 31) * LEVEL / 100 + 5

    fun matchup(move: PokemonType, defender: List<PokemonType>): Double = defender.fold(1.0) { total, type ->
        total * when (TypeChart.against(move, type)) {
            Effectiveness.SUPER -> 2.0
            Effectiveness.NOT_VERY -> 0.5
            Effectiveness.IMMUNE -> 0.25
            Effectiveness.NEUTRAL -> 1.0
        }
    }

    private fun damage(move: MoveInfo, attacker: Fighter, target: Fighter): Double {
        val physical = move.category == MoveCategory.PHYSICAL
        val attack = stat(if (physical) attacker.stats.attack else attacker.stats.spAttack)
        val defence = stat(if (physical) target.stats.defense else target.stats.spDefense)
        val base = (2 * LEVEL / 5 + 2) * (move.power ?: 40) * attack / defence / 50.0 + 2
        return base * (if (move.type in attacker.types) 1.5 else 1.0) * matchup(move.type, target.types) * (move.accuracy ?: 100) / 100.0
    }

    private fun hit(attacker: Fighter, target: Fighter): Double = attacker.moves.maxOf { damage(it, attacker, target) } * attacker.power

    fun strength(attacker: FormInfo, target: FormInfo): Double {
        val me = Fighter(Side(attacker, 1.0, 1.0))
        val them = Fighter(Side(target, 1.0, 1.0))
        return matchup(me.moves.maxBy { damage(it, me, them) }.type, them.types)
    }

    fun blow(attacker: Side, target: Side): Double {
        val them = Fighter(target)
        return hit(Fighter(attacker), them) / them.most
    }

    fun faster(a: Side, b: Side): Boolean = Fighter(a).speed >= Fighter(b).speed

    fun won(active: Int, rotation: Boolean, mine: List<Side>, theirs: List<Side>, random: Random): Boolean {
        val us = mine.map(::Fighter)
        val them = theirs.map(::Fighter)
        us.forEach { u -> u.damage = DoubleArray(them.size) { hit(u, them[it]) } }
        them.forEach { t -> t.damage = DoubleArray(us.size) { hit(t, us[it]) } }
        repeat(TURNS_MOST) {
            val front = if (rotation) us.filter { it.alive }.take(ROTATING) else us.filter { it.alive }.take(active)
            val back = if (rotation) them.filter { it.alive }.take(ROTATING) else them.filter { it.alive }.take(active)
            if (front.isEmpty()) return false
            if (back.isEmpty()) return true
            if (rotation) {
                val a = rotate(front, back.first(), us, them)
                val b = rotate(back, front.first(), them, us)
                order(listOf(a, b), random).forEach { actor -> strike(actor, if (actor === a) listOf(b) else listOf(a), if (actor === a) them else us, random) }
            } else {
                order(front + back, random).forEach { actor -> strike(actor, if (actor in front) back else front, if (actor in front) them else us, random) }
            }
        }
        return us.sumOf { it.left.coerceAtLeast(0).toDouble() / it.most } > them.sumOf { it.left.coerceAtLeast(0).toDouble() / it.most }
    }

    private const val ROTATING = 3

    private fun rotate(choices: List<Fighter>, foe: Fighter, own: List<Fighter>, others: List<Fighter>): Fighter {
        val there = others.indexOf(foe)
        return choices.maxBy { c -> c.damage[there] / foe.most - foe.damage[own.indexOf(c)] / c.most }
    }

    private fun order(actors: List<Fighter>, random: Random): List<Fighter> = actors.map { it to random.nextInt() }
        .sortedWith(compareByDescending<Pair<Fighter, Int>> { it.first.speed }.thenBy { it.second }).map { it.first }

    private fun strike(actor: Fighter, targets: List<Fighter>, side: List<Fighter>, random: Random) {
        if (!actor.alive) return
        var best: Fighter? = null
        var worth = -1.0
        for (target in targets) {
            if (!target.alive) continue
            val share = actor.damage[side.indexOf(target)].coerceAtMost(target.left.toDouble()) / target.most
            if (share > worth) { worth = share; best = target }
        }
        val target = best ?: return
        val roll = (85 + random.nextInt(16)) / 100.0 * if (random.nextInt(CRIT_ONE_IN) == 0) 1.5 else 1.0
        target.left -= (actor.damage[side.indexOf(target)] * roll).toInt().coerceAtLeast(1)
    }
}
