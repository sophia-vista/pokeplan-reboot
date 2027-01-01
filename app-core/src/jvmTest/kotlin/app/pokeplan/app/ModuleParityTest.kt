package app.pokeplan.app

import app.pokeplan.app.base.BaseStore
import app.pokeplan.app.care.CareStore
import app.pokeplan.app.heal.HealStore
import app.pokeplan.app.link.LinkStore
import app.pokeplan.app.mint.MintStore
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.plan.startFocus
import app.pokeplan.app.plan.tickFocus
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.HealKind
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.heal.ActivityType
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealthNote
import app.pokeplan.heal.SymptomRecord
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.TxType
import app.pokeplan.plan.Rank
import java.io.File
import java.util.Locale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import app.pokeplan.app.plan.saveCountdown

private const val HOUR = 3_600_000L
private const val REPORT_DAYS = 180
private const val SMOKE_DAYS = 14

private class Finds {
    var egg = 0
    var focusEgg = 0
    var method = 0
    var outbreak = 0
    val byMethod = sortedMapOf<PokemonMethod, Int>()
    val total get() = egg + focusEgg + method + outbreak
}

private class Parity(private val days: Int) {
    private val utc = TimeZone.UTC
    private val start = LocalDateTime(2026, 1, 5, 9, 0).toInstant(utc).toEpochMilliseconds()
    private val clock = FakeClock(start)
    private val rng = Random(68)
    private val game = GameStore(MemoryStorage(), clock, utc, rng).also { it.start("Red", 25) }
    private val care = CareStore(MemoryStorage(), clock, game, utc, rng = rng)
    private val heal = HealStore(MemoryStorage(), clock, game, utc, rng = rng)
    private val mint = MintStore(MemoryStorage(), clock, game, utc, rng = rng)
    private val base = BaseStore(MemoryStorage(), clock, game, utc, rng)
    private val link = LinkStore(MemoryStorage(), clock, game, utc, rng)

    val finds = LifeModule.entries.associateWith { Finds() }
    val paid = LifeModule.entries.associateWith { sortedMapOf<String, Int>() }

    private fun measure(module: LifeModule, focus: Boolean = false, act: () -> Unit) {
        val pokemon = game.data.player.pokemon.mapTo(HashSet()) { it.id }
        val encounters = game.data.encounters.mapTo(HashSet()) { it.id }
        val outbreaks = game.data.outbreaks.mapTo(HashSet()) { it.id }
        act()
        val f = finds.getValue(module)
        val hatched = game.data.player.pokemon.count { it.id !in pokemon }
        if (focus) f.focusEgg += hatched else f.egg += hatched
        for (e in game.data.encounters.filter { it.id !in encounters }) {
            f.method++
            f.byMethod.merge(e.method, 1, Int::plus)
        }
        f.outbreak += game.data.outbreaks.count { it.id !in outbreaks }
    }

    private fun claimAll() {
        clock.advanceHours(2)
        while (true) {
            if (game.data.encounters.none { it.isReady(clock.millis) }) clock.advanceHours(2)
            val e = game.data.encounters.firstOrNull { it.isReady(clock.millis) } ?: game.data.encounters.firstOrNull() ?: break
            val before = game.data.encounters.mapTo(HashSet()) { it.id }
            assertTrue(game.meet(e.id, e.options.first().speciesId) != null, "could not meet ${e.method}")
            for (next in game.data.encounters.filter { it.id !in before }) {
                val f = finds.getValue(next.method.module)
                f.method++
                f.byMethod.merge(next.method, 1, Int::plus)
            }
        }
        while (true) {
            val o = game.data.outbreaks.firstOrNull() ?: break
            assertTrue(game.claimOutbreak(o.id, o.options.first().speciesId) != null, "could not claim an outbreak")
        }
    }

    fun run() {
        val routines = listOf(care.addRoutine("Morning"), care.addRoutine("Evening"))
        val account = mint.addAccount("Cash", AccountType.entries.first(), "PHP", openingMinor = 100_000_000).record!!
        val chores = listOf("Dishes", "Floors").map { base.addChore(it, Recurrence(RepeatKind.DAILY)).record!! }
        val person = link.addPerson("Sam").record!!
        game.tick()
        for (day in 0 until days) {
            clock.millis = start + day * 24 * HOUR

            measure(LifeModule.PLAN) {
                game.tick()
                game.saveCountdown(null, "Event $day", game.streakDay.plus(DatePeriod(days = 1)), 0, null, false)
                game.tick()
            }
            measure(LifeModule.PLAN) {
                repeat(3) {
                    game.completeTask(game.addTask("Task $day $it", Rank.C).id)
                    clock.advance(10_001)
                    game.tick()
                }
            }
            measure(LifeModule.PLAN, focus = true) {
                game.startFocus(50, false)
                clock.advanceMinutes(50)
                game.tickFocus()
            }

            measure(LifeModule.CARE) {
                routines.forEach { care.completeRoutine(it.id) }
                care.finishCalmBreak(180)
                care.write("Day $day")
            }

            measure(LifeModule.HEAL) {
                val now = clock.millis
                heal.logActivity(ActivityType.WALK, 30)
                repeat(HealRules.stepPayments(8_000)) {
                    game.heal(HealEvent("heal:steps:$day:$it", HealKind.STEPS, clock.millis, "steps-$day"))
                }
                heal.logSleep(now - 9 * HOUR, now - 2 * HOUR)
                heal.logDrink(250)
                heal.saveSymptom(SymptomRecord("", "Headache", clock.millis, game.streakDay))
                heal.saveHealthNote(HealthNote("", game.streakDay, "Note $day"))
            }

            measure(LifeModule.MINT) {
                repeat(3) { assertTrue(mint.record(TxType.EXPENSE, 100, account.id, payee = "Shop").record != null) }
                if (day % 7 == 6) {
                    val book = MintRules.balance(mint.data, mint.data.accounts.first()).postedMinor
                    assertTrue(mint.reconcile(account.id, book).record != null)
                }
            }

            measure(LifeModule.BASE) {
                chores.forEach { assertTrue(base.complete(it.id).record != null) }
                if (day % 2 == 0) base.cooked("soup")
            }

            measure(LifeModule.LINK) {
                val followUp = link.addFollowUp("Call $day", person.id).record!!
                assertTrue(link.complete(followUp.id).record != null)
                if (day % 2 == 0) assertTrue(link.saveMemory(null, "Memory $day", personIds = listOf(person.id)).record != null)
            }

            game.data.lifeDays[game.streakDay].orEmpty().forEach { (key, count) ->
                val (id, kind, _) = key.split(':')
                paid.getValue(LifeModule.of(id)!!).merge(kind, count, Int::plus)
            }
            claimAll()
        }
    }
}

private val ASSUMED = mapOf(
    LifeModule.PLAN to "3 rank C tasks, one 50-minute focus session, 1 one-off event (saved the day before it arrives). No note writing.",
    LifeModule.CARE to "2 routines, 1 calm break of 3 minutes, 1 journal entry.",
    LifeModule.HEAL to "1 walk of 30 minutes, 8,000 steps, 1 night, 1 drink, 2 new records (a symptom and a health note).",
    LifeModule.MINT to "3 expenses typed and dated today, 1 balance check every 7th day. No weekly review.",
    LifeModule.BASE to "2 daily chores, 1 recipe cooked every 2nd day. No upkeep, no shopping put away.",
    LifeModule.LINK to "1 follow-up finished, 1 memory every 2nd day. No Friend Safari visit.",
)

private fun byHand(): Map<LifeModule, Pair<Double, String>> {
    fun need(m: PokemonMethod) = m.needed.toDouble()
    val plan = 3.0 * Rank.C.tier / RewardEngine.EGG_METER_SIZE + 1.0 + 1.0
    val care = 2 / need(PokemonMethod.HONEY_TREE) + 1 / need(PokemonMethod.HOT_SPRING) + 1 / need(PokemonMethod.DREAM_WORLD)
    val heal = 1 / need(PokemonMethod.POKE_RADAR) + HealRules.stepPayments(8_000) / need(PokemonMethod.SAFARI_ZONE) +
        1 / need(PokemonMethod.POKEMON_SLEEP) + 1 / need(PokemonMethod.FISHING_ROD) + 2 / need(PokemonMethod.POKEMON_CENTER)
    val mint = 3 / need(PokemonMethod.GIMMIGHOUL_COINS) + RewardEngine.MINT_EGG_POINTS.values.first() / 7.0 / RewardEngine.MINT_EGG_METER_SIZE + 1 / 7.0
    val base = 2 / need(PokemonMethod.SECRET_BASE) + 0.5 / need(PokemonMethod.POKEBLOCK)
    val link = 0.5 / need(PokemonMethod.SNAP) + 1.0 / RewardEngine.LINK_EGG_METER_SIZE
    return mapOf(
        LifeModule.PLAN to (plan to "3 tasks x meter ${Rank.C.tier} / ${RewardEngine.EGG_METER_SIZE} + 1 focus egg + 1 Mystery Gift"),
        LifeModule.CARE to (care to "2/3 Honey Tree + 1/3 Hot spring + 1/3 Dream World"),
        LifeModule.HEAL to (heal to "1/2 Radar + 4/10 Safari + 1/3 Sleep + 1/3 Fishing + 2/5 Center"),
        LifeModule.MINT to (mint to "3/4 coins + Ledger Egg 2/4 a week + 1 outbreak a week"),
        LifeModule.BASE to (base to "2/5 visitor + 0.5/3 Pokéblocks"),
        LifeModule.LINK to (link to "0.5/2 Snap + follow-up 1/3 Delibird mail"),
    )
}

private fun f(x: Double) = String.format(Locale.ROOT, "%.2f", x)

private fun report(p: Parity, days: Int): String = buildString {
    val rate = LifeModule.entries.associateWith { p.finds.getValue(it).total.toDouble() / days }
    val median = rate.values.sorted().let { (it[2] + it[3]) / 2 }
    val best = rate.maxBy { it.value }
    val lagging = rate.entries.filter { it.value < median }.sortedBy { it.value }
    appendLine("# Module parity: Pokémon found on an ordinary active day (REP-068)")
    appendLine()
    appendLine("Measured with rules version ${app.pokeplan.core.reward.RewardRules.VERSION}. No rule or number was changed. Simulated $days days, one fixed random seed (68), rewards on in every module, starting from a new save.")
    appendLine()
    appendLine("## Result")
    appendLine()
    appendLine("| Module | Finds per day | Egg meter | Focus egg | Own method | Outbreak | Days per find | Share of ${best.key.label} |")
    appendLine("|---|---|---|---|---|---|---|---|")
    for (m in LifeModule.entries) {
        val x = p.finds.getValue(m)
        val r = rate.getValue(m)
        appendLine("| ${m.label} | ${f(r)} | ${f(x.egg.toDouble() / days)} | ${f(x.focusEgg.toDouble() / days)} | ${f(x.method.toDouble() / days)} | ${f(x.outbreak.toDouble() / days)} | ${f(1 / r)} | ${f(100 * r / best.value)}% |")
    }
    appendLine()
    appendLine("Lagging (below the median of ${f(median)} a day), slowest first: ${lagging.joinToString { "${it.key.label} (${f(it.value)})" }}.")
    appendLine()
    appendLine("## The assumed ordinary day")
    appendLine()
    appendLine("| Module | Each day |")
    appendLine("|---|---|")
    for (m in LifeModule.entries) appendLine("| ${m.label} | ${ASSUMED.getValue(m)} |")
    appendLine()
    appendLine("The ranking depends on these assumptions. Anything a day leaves out brings no finds here.")
    appendLine()
    appendLine("## Own method, by way ($days days)")
    appendLine()
    appendLine("| Module | Way | Found |")
    appendLine("|---|---|---|")
    for (m in LifeModule.entries) for ((way, n) in p.finds.getValue(m).byMethod) appendLine("| ${m.label} | ${way.label} | $n |")
    appendLine()
    appendLine("## Check that the day was paid")
    appendLine()
    appendLine("Actions the ledger recorded over $days days.")
    appendLine()
    appendLine("| Module | Recorded |")
    appendLine("|---|---|")
    for (m in LifeModule.entries) appendLine("| ${m.label} | ${p.paid.getValue(m).entries.joinToString { "${it.key} ${it.value}" }} |")
    appendLine()
    appendLine("## Where the numbers come from")
    appendLine()
    appendLine("**Real code (the Result tables):** `GameStore` and the Care, Heal, Mint, Base and Link stores, with their reward engine, egg meters, method thresholds, ledger and outbreaks. A find is a new Pokémon hatched, a new method encounter or a new outbreak. Waiting finds are all claimed at the end of each day, so the limit of 5 waiting never stops a way from filling.")
    appendLine()
    appendLine("**Stand-ins:** the 8,000 steps are sent to `GameStore.heal` as ${HealRules.stepPayments(8_000)} step payments (the count `HealRules.stepPayments` gives), not read through a health import. Cooking calls `BaseStore.cooked` without a saved recipe.")
    appendLine()
    appendLine("**By hand (illustration only, not a cross-check):** these calculations divide the unmultiplied actions by the thresholds and omit pace multipliers and other effects. They are not directly comparable to the simulated totals.")
    appendLine()
    appendLine("| Module | By hand, finds per day | Sum | Simulated |")
    appendLine("|---|---|---|---|")
    for ((m, hand) in byHand()) appendLine("| ${m.label} | ${f(hand.first)} | ${hand.second} | ${f(rate.getValue(m))} |")
    appendLine()
    appendLine("## Not counted")
    appendLine()
    appendLine("The one-time Pokémon for a module's first record, world visitors and befriending, Friend Safari, weekly review, upkeep (Rotom), shopping put away (fossils), and Unown (needs note writing on 7 different days).")
    appendLine()
    appendLine("## Run again")
    appendLine()
    appendLine("`PARITY_REPORT=\$PWD/docs/module-parity-report.md ./gradlew :app-core:jvmTest --tests app.pokeplan.app.ModuleParityTest --rerun`")
}

class ModuleParityTest {
    @Test
    fun anOrdinaryDayFindsPokemonInEveryModule() {
        val target = System.getProperty("parity.report") ?: System.getenv("PARITY_REPORT")
        val days = if (target == null) SMOKE_DAYS else REPORT_DAYS
        val parity = Parity(days).also { it.run() }
        val text = report(parity, days)
        println(text)
        if (target != null) File(target).writeText(text)
        for (m in LifeModule.entries) assertTrue(parity.finds.getValue(m).total > 0, "${m.label} found nothing")
    }
}
