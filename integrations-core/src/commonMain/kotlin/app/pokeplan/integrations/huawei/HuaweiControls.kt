package app.pokeplan.integrations.huawei

object HuaweiControls {
    private fun id(n: ScreenNode) = n.viewId.substringAfter(":id/")
    private fun name(n: ScreenNode) = id(n).ifBlank { n.type }

    private val WALKED = HuaweiWalk.CARDS.flatMap { it.titles }.map(HuaweiWalk::canonical).toSet()
    private val OTHERS = listOf("Health Clovers", "Skin temperature", "Activity rings", "Emotional wellbeing", "SpO2", "Cycle Calendar")

    data class CardCheck(val title: String, val walked: Boolean, val tapVia: String)

    fun cards(seen: HuaweiSeen): List<CardCheck> {
        val found = LinkedHashMap<String, String>()
        for (s in seen.screens) for (n in s.nodes) if (id(n) == "function_set_items_title") {
            val t = HuaweiWalk.canonical(n.text)
            if (t.isNotEmpty() && (found[t].isNullOrEmpty())) found[t] = n.tapVia
        }
        return found.map { (t, via) -> CardCheck(t, t in WALKED, via) }
    }

    fun lines(seen: HuaweiSeen): List<String> = buildList {
        if (seen.screens.isEmpty()) { add("No pages seen yet. Read Huawei Health first."); return@buildList }
        seen.screens.forEachIndexed { i, s ->
            val taps = s.nodes.filter { it.clickable }
            val labelled = s.nodes.filter { !it.clickable && it.tapVia.isNotBlank() && (it.text.isNotBlank() || it.description.isNotBlank()) }
            val scrollers = s.nodes.filter { it.scrollable }
            add("Page ${i + 1} ${s.title.ifBlank { "untitled" }}: ${taps.size} tappable, ${labelled.size} labels reach a tap, ${scrollers.size} scrollable")
            scrollers.forEach { add("  scroll  ${name(it)}") }
            taps.take(MAX_LISTED).forEach { add("  tap  ${name(it)}${it.text.takeIf { t -> t.isNotBlank() }?.let { t -> "  \"$t\"" }.orEmpty()}") }
        }
        val steps = seen.screens.flatMap { it.nodes }.filter { id(it) == HuaweiWalk.STEPS_ID }
        if (steps.isNotEmpty()) add("Steps summary: ${if (steps.any { it.tapVia.isNotBlank() }) "tap via ${steps.first { it.tapVia.isNotBlank() }.tapVia}" else "NOT tappable"}")
        val cards = cards(seen)
        if (cards.isNotEmpty()) {
            add("Cards:")
            cards.forEach { add("  ${if (it.walked) "WALK " else "other"}  ${it.title}: ${if (it.tapVia.isBlank()) "NOT tappable" else "tap via ${it.tapVia}"}") }
        }
        val missing = HuaweiWalk.CARDS.map { HuaweiWalk.canonical(it.title) }.filter { t -> cards.none { it.title == t } }
        if (missing.isNotEmpty()) add("Not seen on any page: ${missing.joinToString()}")
    }

    fun placed(node: ScreenNode, left: Int, top: Int, right: Int, bottom: Int, width: Int, height: Int): String {
        fun across(x: Int) = if (width > 0) x * 100 / width else 0
        fun down(y: Int) = if (height > 0) y * 100 / height else 0
        val words = listOf(node.text, node.description).filter { it.isNotBlank() }.distinct().joinToString(" | ").take(MAX_WORDS)
        val tap = if (node.clickable) " tap" else ""
        return "  at ${across(left)}-${across(right)}% across, ${down(top)}-${down(bottom)}% down$tap  ${name(node)}  ${HuaweiHealth.hideNumbers(words)}".trimEnd()
    }

    fun summary(seen: HuaweiSeen): String = buildString {
        append("== Controls ==\n")
        lines(seen).forEach { append(HuaweiHealth.hideNumbers(it)).append('\n') }
    }

    private const val MAX_LISTED = 25
    private const val MAX_WORDS = 40
}
