package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.quietClickable

private const val PAGE = 24
private const val ACROSS = 4
private const val TYPES_ACROSS = 3
private const val QUERY_MOST = 30

internal class TeamFace(
    val id: String, val formId: Int, val shiny: Boolean, val name: String, val species: String, val types: List<PokemonType>,
    val level: Int = 0, val cosmetic: String? = null, val note: String = "", val taken: String = "",
) {
    fun named(query: String): Boolean = name.contains(query, ignoreCase = true) || species.contains(query, ignoreCase = true)
}

internal fun teamFace(p: OwnedPokemon, note: String = ""): TeamFace =
    TeamFace(p.id, p.shownForm.id, p.isShiny, p.nickname.ifEmpty { p.species.name }, p.species.name, p.form.types, p.level, CosmeticForms.artKey(p), note)

internal enum class TeamSort(val label: String) { BEST("Best first"), LEVEL("By level"), NAME("By name") }

internal fun teamFound(faces: List<TeamFace>, sort: TeamSort, type: PokemonType?, query: String): List<TeamFace> {
    val wanted = query.trim()
    val found = faces.filter { (type == null || type in it.types) && (wanted.isEmpty() || it.named(wanted)) }
    return when (sort) {
        TeamSort.BEST -> found
        TeamSort.LEVEL -> found.sortedByDescending { it.level }
        TeamSort.NAME -> found.sortedBy { it.name.lowercase() }
    }
}

@Composable
private fun Tile(face: TeamFace?, on: Boolean, tick: Boolean, free: String, says: String, modifier: Modifier, onClick: () -> Unit) {
    val open = face == null || face.taken.isEmpty() || on
    Box(modifier.pickFrame(on).quietClickable(enabled = open, onClick = onClick).semantics { if (tick) selected = on; if (face != null && !open) stateDescription = face.taken }) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.XS).alpha(if (open) 1f else DIMMED).clearAndSetSemantics { contentDescription = says },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            val side = pagePortraitSize()
            if (face == null) Box(Modifier.size(side), contentAlignment = Alignment.Center) { Glyph("plus", Pixel.InkSoft, size = Sizes.IconS) }
            else Portrait(face.formId, face.shiny, "", size = side, cosmetic = face.cosmetic)
            Text(face?.name ?: free, style = MaterialTheme.typography.bodySmall, color = if (face == null) Pixel.InkSoft else Pixel.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (face != null && face.note.isNotEmpty()) Text(face.note, style = MaterialTheme.typography.bodySmall, color = Pixel.Green, maxLines = 1)
        }
        if (tick && on) Box(Modifier.align(Alignment.TopEnd).size(Spacing.XL).background(Module.WORLD.look.accent), contentAlignment = Alignment.Center) { Glyph("check", Color.White, size = Spacing.L) }
    }
}

@Composable
internal fun TeamSlots(team: List<TeamFace>, places: Int, free: String = "Free", onTap: (TeamFace) -> Unit) {
    val across = if (places == ACROSS) (if (wideText()) ACROSS / 2 else ACROSS) else minOf(places, ACROSS - 1)
    EvenGrid(places, across) { at, modifier ->
        val face = team.getOrNull(at)
        Tile(face, face != null, false, free, if (face == null) "$free place ${at + 1}" else "Take ${face.name} off the team", modifier) { face?.let(onTap) }
    }
}

@Composable
internal fun TeamGrid(faces: List<TeamFace>, picked: Collection<String> = emptyList(), one: Boolean = false, best: String = TeamSort.BEST.label, empty: String = "No one found.", onTap: (TeamFace) -> Unit) {
    var sort by remember { mutableStateOf(TeamSort.BEST) }
    var type by remember { mutableStateOf<PokemonType?>(null) }
    var query by remember { mutableStateOf<String?>(null) }
    var choosing by remember { mutableStateOf(false) }
    var most by remember(sort, type, query) { mutableIntStateOf(PAGE) }
    val accent = Module.WORLD.look.accent
    val levelled = faces.any { it.level > 0 }
    val found = teamFound(faces, sort, type, query.orEmpty())
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton(if (sort == TeamSort.BEST) best else sort.label, {
                val sorts = TeamSort.entries.filter { it != TeamSort.LEVEL || levelled }
                sort = sorts[(sorts.indexOf(sort) + 1) % sorts.size]
            }, Modifier.weight(1f), color = accent, compact = true)
            PixelButton(type?.label ?: "Any type", { choosing = true }, Modifier.weight(1f), color = if (type == null) Pixel.InkSoft else accent, compact = true)
            PixelButton("Search", { query = if (query == null) "" else null }, Modifier.weight(1f), color = if (query == null) Pixel.InkSoft else accent, compact = true)
        }
        query?.let { typed -> PixelField(typed, { query = it.take(QUERY_MOST) }, Modifier.fillMaxWidth(), singleLine = true, placeholder = "Search Pokémon") }
        if (found.isEmpty()) Text(empty, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val across = if (wideText() || maxWidth < Spacing.L * PAGE_NARROW) ACROSS - 1 else ACROSS
            val shown = found.take(most)
            EvenGrid(shown.size, across) { at, modifier ->
                val face = shown[at]
                val types = face.types.joinToString(", ") { it.label }
                Tile(face, face.id in picked, !one, "", "${face.name}, $types" + (if (face.level > 0) ", level ${face.level}" else "") + if (face.note.isEmpty()) "" else ", ${face.note}", modifier) { onTap(face) }
            }
        }
        if (found.size > most) PixelButton("Show ${minOf(PAGE, found.size - most)} more", { most += PAGE }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
    }
    if (choosing) NavSheet("Which type?", { choosing = false }) {
        val kinds = PokemonType.entries.filter { kind -> faces.any { kind in it.types } }
        EvenGrid(kinds.size, if (wideText()) TYPES_ACROSS - 1 else TYPES_ACROSS) { at, modifier ->
            val kind = kinds[at]
            Box(
                modifier.defaultMinSize(minHeight = Spacing.Target).pickFrame(kind == type).quietClickable { type = kind; choosing = false }.semantics { contentDescription = kind.label; selected = kind == type },
                contentAlignment = Alignment.Center,
            ) { TypePlate(kind, Modifier.clearAndSetSemantics {}) }
        }
        PixelButton("Any type", { type = null; choosing = false }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
    }
}

private const val PAGE_NARROW = 20
