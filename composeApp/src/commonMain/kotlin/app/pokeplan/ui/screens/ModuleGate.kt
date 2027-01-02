package app.pokeplan.ui.screens

import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.SceneStage
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxSize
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
internal fun ModuleGate(model: AppModel, module: Module, inPage: Boolean = false, content: @Composable () -> Unit) =
    ScreenLockGate(model, module, module.name in model.data.settings.lockedModules, inPage) { ModuleOpening(model, module, content) }

@Composable
internal fun ModuleOpening(model: AppModel, module: Module, content: @Composable () -> Unit) {
    if (module in model.lockedModules) {
        val back = { model.backOr { model.module = null } }
        val backups = model.backups
        var asking by remember(module) { mutableStateOf(false) }
        var working by remember(module) { mutableStateOf(false) }
        var note by remember(module) { mutableStateOf<String?>(null) }
        BackHandler(enabled = true, onBack = { if (asking) asking = false else back() })
        Column(Modifier.fillMaxWidth().padding(Spacing.L)) { TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                PixelTitle("${module.label} cannot open")
                if (asking) {
                    Text("Start ${module.label} fresh? It opens empty, and the old records stay on this phone, still locked. If you have a backup you saved, restore that instead.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) // copy-ok: warning or legal
                    PixelButton(if (working) "Starting…" else "Start ${module.label} fresh", { if (!working) { working = true; backups?.startFresh(module.name.lowercase()) { note = it; asking = false; working = false } } }, Modifier.fillMaxWidth(), Pixel.Danger, compact = true)
                    PixelButton("Keep it locked", { asking = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                } else {
                    Text("Your phone could not unlock its records. They are still here.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: warning or legal
                    Text("Close PokéLife and open it again first. If that does not help, restore a backup you saved with a passphrase.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: warning or legal
                    note?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
                    PixelButton("Back", back, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    if (backups?.canStartFresh == true) PixelButton("Start ${module.label} fresh", { asking = true; note = null }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
            }
        } }
        return
    }
    if (model.isReady(module)) content() else LoadingScreen(module.label, status = "Opening ${module.label}…")
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ScreenLockGate(model: AppModel, module: Module, on: Boolean, inPage: Boolean = false, content: @Composable () -> Unit) {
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
    if (inPage) { LockBox(model, module, failed, ::ask); return }
    val toModules = { model.backOr { model.module = null } }
    BackHandler(enabled = true, onBack = toModules)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(module.label, onBack = toModules, color = ModuleAccent.valueOf(module.name).header)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(Spacing.Page), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            SceneStage(module.look.scene, Sizes.LockScene) {}
            LockBox(model, module, failed, ::ask)
        }
    }
}

@Composable
private fun LockBox(model: AppModel, module: Module, failed: Boolean, ask: () -> Unit) = app.pokeplan.ui.theme.LeadBox {
    PixelTitle("${module.label} is locked")
    if (failed) Report(model, "That did not open it.", tone = NoticeTone.WARNING)
    PixelButton("Unlock", ask, Modifier.fillMaxWidth(), module.look.accent, main = true)
}
