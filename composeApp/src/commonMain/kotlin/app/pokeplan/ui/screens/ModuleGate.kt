package app.pokeplan.ui.screens

import app.pokeplan.app.platform.DeviceGate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import app.pokeplan.ui.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.theme.LoadingScreen
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.pokemon.label

internal val gateableModules = listOf(Module.CARE, Module.HEAL, Module.BASE, Module.LINK)

private fun locked(model: AppModel, gate: DeviceGate, key: String, now: Long): Boolean {
    val unlocked = model.moduleUnlockedAt[key] ?: 0L
    val away = maxOf(gate.leftAt(), model.moduleLeftAt[key] ?: 0L)
    return unlocked == 0L || (away > unlocked && now - away > DeviceGate.GRACE_MILLIS)
}

@Composable
internal fun ModuleGate(model: AppModel, module: Module, content: @Composable () -> Unit) =
    ScreenLockGate(model, module, module.name in model.data.settings.lockedModules) { ModuleOpening(model, module, content) }

/**
 * A module's screens wait here until its store is open (DATA_AND_MIGRATIONS.md 13.4A), and a module whose sealed rows
 * cannot be opened on this run (no Keystore key) shows a locked state instead: nothing is read or written for it, the
 * rest of the app keeps working, and the rows open at the next start that has the key (10.4.1).
 */
@Composable
internal fun ModuleOpening(model: AppModel, module: Module, content: @Composable () -> Unit) {
    if (module in model.lockedModules) {
        val back = { model.module = null }
        BackHandler(enabled = true, onBack = back)
        Column(Modifier.fillMaxWidth().padding(Spacing.L)) { TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                PixelTitle("${module.label} cannot open")
                Text(
                    "Its rows are sealed with this phone's key, and the key is not available right now. Nothing was changed or lost; it opens again when the phone's key is back.",
                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                )
                PixelButton("Back", back, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
        } }
        return
    }
    if (model.isReady(module)) content() else LoadingScreen(module.label, status = "Opening ${module.label}…")
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ScreenLockGate(model: AppModel, module: Module, on: Boolean, content: @Composable () -> Unit) {
    val gate = model.gate
    val key = module.name
    if (gate == null || !on || !gate.available()) { content(); return }
    var isLocked by remember { mutableStateOf(locked(model, gate, key, model.store.nowMillis)) }
    var failed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { model.moduleLeftAt[key] = model.store.nowMillis } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(isLocked) {
        while (!isLocked) {
            val now = model.store.nowMillis
            if (locked(model, gate, key, now)) isLocked = true
            else if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) model.moduleUnlockedAt[key] = now
            kotlinx.coroutines.delay(1_000)
        }
    }
    if (!isLocked) { content(); return }
    fun ask() { gate.authenticate { ok -> if (ok) { model.moduleUnlockedAt[key] = model.store.nowMillis; failed = false; isLocked = false } else failed = true } }
    LaunchedEffect(Unit) { ask() }
    val toModules = { model.module = null }
    BackHandler(enabled = true, onBack = toModules)
    Column(Modifier.fillMaxWidth().padding(Spacing.L)) { TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("${module.label} is locked")
            if (failed) Report(model, "That did not open it.", tone = NoticeTone.WARNING)
            PixelButton("Unlock", ::ask, Modifier.fillMaxWidth(), module.look.accent)
            PixelButton("Back", toModules, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    } }
}
