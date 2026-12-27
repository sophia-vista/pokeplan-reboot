package app.pokeplan.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.pokeplan.ui.theme.Caption
import app.pokeplan.ui.theme.KeyFace

private val CALENDAR_DAY = Regex("""\d{1,2} \w{3} \d{4}""")

private class Placed(val box: Rect, val key: Boolean, val label: String, val caption: Boolean = false, val tab: Boolean = false)

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
internal fun crowdedKeys(scene: ImageComposeScene, density: Float): List<String> = scene.semanticsOwners.flatMap { owner ->
    val placed = mutableListOf<Placed>()
    fun words(n: SemanticsNode): String = (n.config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty() +
        n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()).joinToString(" ").ifEmpty { n.children.joinToString(" ") { words(it) }.trim() }
    fun walk(n: SemanticsNode) {
        val face = n.config.getOrNull(KeyFace)
        val box = n.boundsInRoot
        val shown = box.width > 0f && box.height > 0f && box.height >= n.size.height - 1
        if (face != null) {
            val inset = if (face > 0f) ((box.height - face * density) / 2).coerceAtLeast(0f) else 0f
            val tab = n.config.getOrNull(SemanticsProperties.Role) == androidx.compose.ui.semantics.Role.Tab
            if (shown) placed += Placed(Rect(box.left, box.top + inset, box.right, box.bottom - inset), true, words(n), tab = tab)
            return
        }
        if (shown && SemanticsProperties.Text in n.config) placed += Placed(box, false, words(n), Caption in n.config)
        n.children.forEach { walk(it) }
    }
    walk(owner.unmergedRootSemanticsNode)
    placed.filter { it.key }.flatMap { k ->
        placed.mapNotNull { o ->
            if (o === k || (k.tab && o.tab) || (CALENDAR_DAY.containsMatchIn(k.label) && CALENDAR_DAY.containsMatchIn(o.label)) || (o.caption && o.box.bottom <= k.box.top + 1)) return@mapNotNull null
            val across = minOf(k.box.right, o.box.right) - maxOf(k.box.left, o.box.left)
            val down = minOf(k.box.bottom, o.box.bottom) - maxOf(k.box.top, o.box.top)
            val gap = when {
                across > 0f && down <= 0f -> -down
                down > 0f && across <= 0f && o.key -> -across
                else -> return@mapNotNull null
            } / density
            if (gap >= 6.5f) null else "${"%.0f".format(gap)}dp between '${k.label.take(30)}' and '${o.label.take(30)}'"
        }
    }.distinct()
}
