package app.pokeplan.ui.world

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleTabs
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DigCave
import app.pokeplan.world.DigFind
import app.pokeplan.world.DigHelper
import app.pokeplan.world.DigProgress
import app.pokeplan.world.DigSort
import app.pokeplan.world.DigState
import app.pokeplan.world.DigUpgrade
import app.pokeplan.world.Underground

private const val LOCKED = 0.4f

private enum class DigTab(val label: String) { HELPERS("Helpers"), UPGRADES("Upgrades"), FINDS("Finds") }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DigCamp(progress: DigProgress, open: DigState?, onDig: () -> Unit, onResume: () -> Unit, onChange: ((DigProgress) -> DigProgress) -> Unit) {
    var tab by remember { mutableStateOf(DigTab.HELPERS) }
    var asking by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<DigFind?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Text(if (progress.best == 0) "No wall cleared yet" else "Best: wall ${progress.best}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            DigPicture(DigFind.SMALL_PRISM, Sizes.IconS)
            Text("${progress.spheres}", Modifier.semantics { contentDescription = "${progress.spheres} spheres" }, style = MaterialTheme.typography.titleMedium)
        }
        Box(Modifier.fillMaxWidth().height(Sizes.SpriteS * 2).clipToBounds(), contentAlignment = Alignment.BottomCenter) {
            CaveBackdrop(open?.cave ?: DigCave.EARTH, Modifier.matchParentSize())
            Row(Modifier.padding(bottom = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
                progress.crew.forEach { AnimatedSprite(Dex.defaultForm(it.species).id, false, Dex.species(it.species).name, size = Sizes.SpriteS * 3 / 2, ground = 0.dp, fixedScale = 3) }
            }
        }
        if (open != null) PixelButton("Go on at wall ${open.wall}", onResume, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
        if (asking) Confirm("Start over? The wall ${open?.wall} run is left behind. Finds are kept.", "Start over", "Keep it", { asking = false; onDig() }, { asking = false })
        else PixelButton(if (open != null) "Start over at wall 1" else "Start digging", { if (open != null) asking = true else onDig() }, Modifier.fillMaxWidth(), color = if (open != null) Pixel.InkSoft else Module.WORLD.look.accent, main = open == null)
        ModuleTabs(DigTab.entries.map { it.label }, tab.ordinal, Module.WORLD.look.accent) { tab = DigTab.entries[it] }
        when (tab) {
            DigTab.HELPERS -> Column {
                Text("${progress.crew.size} of ${Underground.CREW} going", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                DigHelper.entries.forEach { helper ->
                    val joined = helper in Underground.joined(progress)
                    val going = helper in progress.crew
                    FactRow(
                        "${Dex.species(helper.species).name}: ${helper.move}", if (joined) helper.detail else "Joins after wall ${helper.wall}",
                        lead = { Box(Modifier.alpha(if (joined) 1f else LOCKED)) { Portrait(Dex.defaultForm(helper.species).id, false, "", size = pagePortraitSize()) } },
                        value = if (going) "Going" else "", onClick = if (joined) ({ onChange { Underground.swap(it, helper) } }) else null,
                    )
                }
            }
            DigTab.UPGRADES -> Column {
                DigUpgrade.entries.forEach { upgrade ->
                    val level = progress.level(upgrade)
                    val price = Underground.price(progress, upgrade)
                    Row(Modifier.padding(vertical = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        UpgradeIcon(upgrade)
                        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            Text("${upgrade.label}, $level of ${upgrade.max}", style = MaterialTheme.typography.bodyLarge)
                            Text(upgrade.detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            PixelBar(level.toFloat() / upgrade.max, color = Module.WORLD.look.accent)
                        }
                        if (level < upgrade.max) PixelButton("Buy $price", { onChange { Underground.buy(it, upgrade) } }, color = Module.WORLD.look.accent, enabled = progress.spheres >= price, compact = true)
                    }
                }
            }
            DigTab.FINDS -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                DigSort.entries.forEach { sort ->
                    val all = DigFind.entries.filter { it.sort == sort }
                    WorldHead("${sort.label}, ${all.count { it in progress.finds }} of ${all.size}")
                    picked?.takeIf { it.sort == sort }?.let { find ->
                        val count = progress.finds[find] ?: 0
                        FactRow(if (count > 0) find.label else "Not found yet", if (count > 0) about(find, count) else "Keep digging.", lead = { DigPicture(find, Sizes.SpriteS, count > 0) })
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        all.forEach { find ->
                            val count = progress.finds[find] ?: 0
                            Column(
                                Modifier.clickable(role = Role.Button) { picked = find.takeIf { it != picked } }
                                    .semantics(mergeDescendants = true) { contentDescription = if (count > 0) "${find.label}, $count" else "Not found yet" },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                DigPicture(find, Sizes.SpriteS, count > 0)
                                Text(if (count > 0) "$count" else "-", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun about(find: DigFind, count: Int): String {
    val found = "Dug up $count."
    Items.fossils[find.item]?.let { return "$found Revives into ${Dex.species(it).name}." }
    if (find.item !in Items.fossilHalves) return found
    val pairs = Items.fossilPairs.filterKeys { it.first == find.item || it.second == find.item }
    return "$found " + pairs.entries.joinToString(" ") { (halves, species) ->
        "With ${Items.name(if (halves.first == find.item) halves.second else halves.first)}: ${Dex.species(species).name}."
    }
}

@Composable
private fun UpgradeIcon(upgrade: DigUpgrade) {
    when (upgrade) {
        DigUpgrade.WALL -> DigPicture("rock_vertical_line", Sizes.IconL)
        DigUpgrade.PICK -> DigPicture("tool_pick", Sizes.IconL)
        DigUpgrade.HAMMER -> DigPicture("tool_hammer", Sizes.IconL)
        DigUpgrade.RADAR -> ItemIcon("poke-radar", size = Sizes.IconL, description = null)
    }
}
