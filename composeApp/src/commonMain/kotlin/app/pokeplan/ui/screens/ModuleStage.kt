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
import app.pokeplan.app.levelProgress
import app.pokeplan.app.pet

@Composable
internal fun ModuleLeadStage(model: AppModel, module: Module, lead: OwnedPokemon?, event: BuddyEventNow?, resting: Boolean = false,
    /** A page with a place of its own (REP-191): its scene, how tall it stands, and one scene pixel per whole screen pixel step. */
    scene: String = module.look.scene, height: Dp? = null,
    keep: Float = 1f, night: Float? = null, openPokemon: (String) -> Unit) {
    val pokemon = lead ?: model.data.player.buddy ?: return
    val store = model.store
    val pixel = if (height != null && keep == 1f) LocalDensity.current.density.roundToInt().coerceAtLeast(1) else null
    BuddyStage(
        buddy = pokemon, scene = scene, darkness = night ?: BuddyScene.darkness(store.now.hour, store.now.minute),
        progress = store.levelProgress(pokemon), event = event,
        calm = model.stillMotion(), resting = resting || model.phoneQuiet,
        onPet = { avoid -> store.pet(pokemon.id); model.cry(pokemon); BuddyReaction.pet(pokemon, store.now.hour, avoid = avoid) },
        onOpen = { openPokemon(pokemon.id) }, onHaptic = { model.haptic() }, onEvent = { model.cry(pokemon) },
        celebrated = model.celebratedAt, onCelebrated = { model.celebratedAt = it }, compact = true, pixel = pixel, height = height ?: app.pokeplan.ui.theme.Sizes.TodayScene, plate = false, keep = keep,
    )
}
