package app.pokeplan.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Ease
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.PixelMotion

/**
 * Module identity moves between screens (owner, 4 December 2026): the module's icon, and only the icon, is the shared
 * element when a Home card, a Today row or a Modules row opens its module, and again on the way back. Content never
 * morphs; a module screen is not its card. The move is stepped like a sprite, and under Reduce motion nothing is shared.
 */
enum class IdentityLevel { TAB, MODULE }

val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalTabScope = compositionLocalOf<AnimatedVisibilityScope?> { null }
val LocalModuleScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.moduleIdentity(key: String, level: IdentityLevel): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val visible = (if (level == IdentityLevel.TAB) LocalTabScope.current else LocalModuleScope.current) ?: return this
    if (LocalReduceMotion.current) return this
    return with(shared) {
        this@moduleIdentity.sharedElement(
            rememberSharedContentState(key), visible,
            boundsTransform = { _, _ -> tween(PixelMotion.MS, easing = Ease.Pixel) },
        )
    }
}

/**
 * The module's header band (owner, 5 December 2026: "take module name and background too, make into header"): the band on a Home card,
 * or a Modules row, grows into the module screen's header, keeping its colour and name. [source] is the same key as the icon's.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.moduleHeader(key: String, level: IdentityLevel): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val visible = (if (level == IdentityLevel.TAB) LocalTabScope.current else LocalModuleScope.current) ?: return this
    if (LocalReduceMotion.current) return this
    return with(shared) {
        this@moduleHeader.sharedBounds(
            rememberSharedContentState("$key-head"), visible,
            enter = androidx.compose.animation.fadeIn(tween(PixelMotion.MS, easing = Ease.Pixel)),
            exit = androidx.compose.animation.fadeOut(tween(PixelMotion.MS, easing = Ease.Pixel)),
            boundsTransform = { _, _ -> tween(PixelMotion.MS, easing = Ease.Pixel) },
        )
    }
}

/** The module screen's own header takes the band's place, whichever of the Home card, a Today row or a Modules row opened it. */
@Composable
fun moduleHeaderBounds(model: AppModel, module: Module): Modifier {
    val source = model.identityFrom
    val level = identityLevel(source)
    val key = if (level == IdentityLevel.MODULE && identityKey(source, module) == source) source!! else "home-${module.name}"
    return Modifier.moduleHeader(key, level)
}

/** Which element opened the module last: "home-PLAN", "today-PLAN-Tasks" or "modules-PLAN". */
fun identityKey(source: String?, module: Module): String =
    if (source != null && source.split("-").getOrNull(1) == module.name) source else "mark-${module.name}"

fun identityLevel(source: String?): IdentityLevel = if (source != null && source.startsWith("modules-")) IdentityLevel.MODULE else IdentityLevel.TAB

/** The module's icon in its own header: the destination of the shared move. */
@Composable
fun ModuleMark(model: AppModel, module: Module) {
    val source = model.identityFrom
    ItemIcon(module.icon, size = 36.dp, description = null, modifier = Modifier.moduleIdentity(identityKey(source, module), identityLevel(source)))
}
