package app.pokeplan.ui.screens

import androidx.compose.runtime.Composable

/** The desktop scene (tests and pictures) adds no window motion or dim of its own. */
@Composable
internal actual fun MenuWindow(shown: () -> Float) = Unit
