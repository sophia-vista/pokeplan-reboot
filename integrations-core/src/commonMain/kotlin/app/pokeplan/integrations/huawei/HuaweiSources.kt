package app.pokeplan.integrations.huawei

import app.pokeplan.heal.Imported
import kotlinx.datetime.TimeZone

enum class HuaweiOutcome(val label: String) {
    READ("Read"),

    UNSUPPORTED("Not supported"),

    INACCESSIBLE("Can't open"),

    NO_MODEL("No record model"),
}

data class HuaweiSource(
    val id: String,
    val card: String,
    val name: String,
    val opens: String,
    val reads: String,
    val support: HuaweiOutcome,
    val blocked: HuaweiOutcome? = null,
    val pages: List<String> = emptyList(),
    val why: String = "",
)

data class HuaweiSourceReport(
    val id: String,
    val name: String,
    val outcome: HuaweiOutcome,
    val newRecords: Int = 0,
    val reason: String = "",
    val reads: String = "",
    val browse: Boolean = false,
)

data class HuaweiVisit(
    val title: String,
    val page: String = "",
    val words: Boolean = false,
    val menu: Boolean = false,
    val skipped: Boolean = false,
    val reason: String = "",
)

object HuaweiSources {
    private val BLANK = "It opened a blank window: no words the phone can read and no menu."

    val SOURCES: List<HuaweiSource> = listOf(
        HuaweiSource(
            "health", "", "Health page", "the page Huawei Health opens on",
            "the cards' readings for today, the get-up time and the step count",
            HuaweiOutcome.READ, pages = listOf("MainActivity"),
        ),
        HuaweiSource(
            "steps", HuaweiWalk.STEPS.title, "Steps", "the summary, its page and its All data",
            "today's steps and the All data steps history",
            HuaweiOutcome.READ, pages = listOf("FitnessStepDetailActivity", "PrivacyDataModelActivity"),
        ),
        HuaweiSource(
            "exercise", "Exercise records", "Exercise records", "the list of sessions",
            "workouts with their type, start, length and distance",
            HuaweiOutcome.READ, pages = listOf("SportHistoryActivity"),
        ),
        HuaweiSource(
            "heart", "Heart", "Heart", "the Heart page and its All data",
            "the day's heart-rate lows and highs and the resting heart rate",
            HuaweiOutcome.READ,
        ),
        HuaweiSource(
            "weight", "Weight", "Weight", "the page and its All data",
            "weight and body fat, each with its own date and time",
            HuaweiOutcome.READ, pages = listOf("H5proWebViewContainerActivity", "HealthDataHistoryActivity"),
        ),
        HuaweiSource(
            "sleep", "Sleep", "Sleep", "the Day view and the All data day pages",
            "today's night, nights and naps with their real times, and the sleep score",
            HuaweiOutcome.READ, pages = listOf("KnitSleepDetailActivity", "PrivacyDataModelActivity"),
        ),
        HuaweiSource(
            "sleep_stages", "", "Sleep stages", "the Sleep page's stage ring",
            "the stages of a night (deep, light, REM, awake)",
            HuaweiOutcome.NO_MODEL,
            why = "HEAL keeps a night as one start and one end: it has no stage record, so the stage minutes are not read.",
        ),
        HuaweiSource(
            "sleep_week", "", "Sleep week and month views", "the Sleep page's Week and Month tabs",
            "a week's or a month's totals and averages",
            HuaweiOutcome.UNSUPPORTED,
            why = "They are totals and averages, not one night, and HEAL does not read them as a record.",
        ),
        HuaweiSource(
            "skin", "Skin temperature", "Skin temperature", "the page and its All data",
            "today's skin temperature and the day's low-high range",
            HuaweiOutcome.READ, pages = listOf("KnitTemperatureActivity", "PrivacyDataModelActivity"),
        ),
        HuaweiSource(
            "emotional", "Emotional wellbeing", "Emotional wellbeing", "the page and its Emotion and Stress pills",
            "the day's emotion and the stress number",
            HuaweiOutcome.UNSUPPORTED, blocked = HuaweiOutcome.INACCESSIBLE,
            why = "HEAL has no parser for this page yet: it is captured so a probe can show what it holds. If it opens as a blank window with no words, there is nothing to parse. The stress number still comes from the Health page card.",
        ),
        HuaweiSource(
            "spo2", "SpO₂", "SpO₂", "the page and its All data",
            "today's blood oxygen and the day's low-high range",
            HuaweiOutcome.READ, pages = listOf("KnitBloodOxygenDetailActivity", "PrivacyDataModelActivity"),
        ),
        HuaweiSource(
            "cycle", "Cycle Calendar", "Cycle Calendar", "the calendar page and its Period records",
            "the first day of each cycle and how long it lasted",
            HuaweiOutcome.READ, pages = listOf("H5proWebViewContainerActivity"),
        ),
        HuaweiSource(
            "clovers", "Health Clovers", "Health Clovers", "not opened (the walk skips it)",
            "the day's completed tasks",
            HuaweiOutcome.NO_MODEL,
            why = "HEAL has no record for Health Clovers, so the card is never opened.",
        ),
        HuaweiSource(
            "rings", "Activity rings", "Activity rings", "not opened (the walk skips it)",
            "the day's goals reached",
            HuaweiOutcome.NO_MODEL,
            why = "HEAL has no record for Activity rings, so the card is never opened.",
        ),
        HuaweiSource(
            "insights", "", "Health insights", "the Health insights area of the Health page",
            "Huawei's own insight lines",
            HuaweiOutcome.UNSUPPORTED,
            why = "They are Huawei's summaries, not records, and HEAL keeps none of them.",
        ),
    )

    fun sourceOf(title: String): HuaweiSource? {
        val wanted = HuaweiWalk.canonical(title)
        if (wanted.isEmpty()) return null
        return SOURCES.firstOrNull { it.card.isNotBlank() && HuaweiWalk.canonical(it.card) == wanted }
    }

    fun byId(id: String): HuaweiSource? = SOURCES.firstOrNull { it.id == id }

    fun browseHint(id: String): String? {
        val source = byId(id)?.takeIf { it.card.isNotBlank() } ?: return null
        val menu = if (id == "cycle") "its menu (the four dots) and Period records" else "its menu and All data"
        return "Open ${source.name} on the Health page, then $menu, and scroll. HEAL only captures; nothing is tapped for you."
    }

    fun capabilities(): List<HuaweiSourceReport> = SOURCES.map { source ->
        val outcome = source.blocked ?: source.support
        HuaweiSourceReport(source.id, source.name, outcome, 0, if (outcome == HuaweiOutcome.READ) source.reads else source.why, source.reads)
    }

    fun report(seen: HuaweiSeen, newIds: Set<String>, nowMillis: Long, zone: TimeZone): List<HuaweiSourceReport> {
        val parts = HuaweiRecords.sourceRecords(seen, nowMillis, zone)
        val visits = LinkedHashMap<String, HuaweiVisit>()
        for (v in seen.visits) if (v.title.isNotBlank()) visits[HuaweiWalk.canonical(v.title)] = v
        val claimed = HashSet<String>()
        val rows0 = SOURCES.map { source ->
            val visit = source.card.takeIf { it.isNotBlank() }?.let { visits[HuaweiWalk.canonical(it)] }
            val found = parts[source.id].orEmpty()
            val fresh = if (source.support == HuaweiOutcome.READ) {
                found.map { it.id }.distinct().filter { it in newIds && claimed.add(it) }
            } else emptyList()
            when {
                visit?.skipped == true -> HuaweiSourceReport(source.id, source.name, HuaweiOutcome.READ, 0, "Not opened: Heal already has everything here.", source.reads)
                visit != null && !visit.words && found.isEmpty() -> HuaweiSourceReport(source.id, source.name, HuaweiOutcome.INACCESSIBLE, 0, visit.reason.ifBlank { BLANK }, source.reads)
                source.support == HuaweiOutcome.READ -> readRow(source, visit, found, fresh)
                else -> HuaweiSourceReport(source.id, source.name, source.support, 0, source.why, source.reads)
            }
        }
        val rows = rows0.map { r ->
            val source = byId(r.id)
            val skipped = source?.card?.takeIf { it.isNotBlank() }?.let { visits[HuaweiWalk.canonical(it)]?.skipped } == true
            val open = source != null && source.card.isNotBlank() && !skipped &&
                (r.outcome == HuaweiOutcome.INACCESSIBLE || (r.outcome == HuaweiOutcome.READ && r.newRecords == 0 && parts[r.id].isNullOrEmpty()))
            if (open) r.copy(browse = true) else r
        }
        val skippedCards = HuaweiWalk.SKIP.map(HuaweiWalk::canonical).toSet()
        val unknown = visits.values.filter { sourceOf(it.title) == null && HuaweiWalk.canonical(it.title) !in skippedCards }
        return rows + unknown.map { v ->
            HuaweiSourceReport(
                "card:${HuaweiWalk.canonical(v.title).lowercase()}", v.title,
                if (v.words) HuaweiOutcome.UNSUPPORTED else HuaweiOutcome.INACCESSIBLE, 0,
                if (v.words) "A card Heal does not know: it was opened once and not read." else v.reason.ifBlank { BLANK },
            )
        }
    }

    private fun readRow(source: HuaweiSource, visit: HuaweiVisit?, found: List<Imported>, fresh: List<String>): HuaweiSourceReport {
        val unexpected = visit != null && visit.words &&
            visit.page.isNotBlank() && source.pages.isNotEmpty() && visit.page !in source.pages
        return when {
            unexpected -> HuaweiSourceReport(source.id, source.name, HuaweiOutcome.UNSUPPORTED, 0, "It opened a page Heal does not read.", source.reads)
            visit != null && found.isEmpty() && fresh.isEmpty() -> HuaweiSourceReport(source.id, source.name, HuaweiOutcome.READ, 0, "Nothing new this time.", source.reads)
            visit == null && source.card.isNotBlank() -> HuaweiSourceReport(source.id, source.name, source.blocked ?: HuaweiOutcome.READ, 0,
                if (source.blocked != null) source.why else "Not reached this read.", source.reads)
            fresh.isNotEmpty() -> HuaweiSourceReport(source.id, source.name, HuaweiOutcome.READ, fresh.size, source.reads, source.reads)
            else -> HuaweiSourceReport(source.id, source.name, HuaweiOutcome.READ, 0, if (found.isEmpty()) source.reads else "Nothing new this time.", source.reads)
        }
    }
}
