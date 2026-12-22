package app.pokeplan.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import app.pokeplan.app.BuddyReaction
import app.pokeplan.app.BuddyScene
import app.pokeplan.app.BuddyEventNow
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel

@Composable
internal fun ModuleLeadStage(model: AppModel, module: Module, lead: OwnedPokemon?, event: BuddyEventNow?, resting: Boolean = false,
    /** A page with a place of its own (REP-191): its scene, how tall it stands, and one scene pixel per whole screen pixel step. */
    scene: String = module.look.scene, height: Dp? = null,
    /** [app.pokeplan.ui.SceneImage]'s share of the art kept. A cut picture is scaled to fit, not on the whole-pixel grid. */
    keep: Float = 1f, openPokemon: (String) -> Unit) {
    val pokemon = lead ?: return
    val store = model.store
    val pixel = if (height != null && keep == 1f) LocalDensity.current.density.roundToInt().coerceAtLeast(1) else null
    BuddyStage(
        buddy = pokemon, scene = scene, darkness = BuddyScene.darkness(store.now.hour, store.now.minute),
        progress = store.levelProgress(pokemon), event = event,
        calm = model.data.settings.reduceMotion, resting = resting,
        onPet = { avoid -> store.pet(pokemon.id); model.cry(pokemon); BuddyReaction.pet(pokemon, store.now.hour, avoid = avoid) },
        onOpen = { openPokemon(pokemon.id) }, onHaptic = { model.haptic() }, onEvent = { model.cry(pokemon) },
        celebrated = model.celebratedAt, onCelebrated = { model.celebratedAt = it }, compact = true, pixel = pixel, height = height, plate = height == null, keep = keep,
    )
}
