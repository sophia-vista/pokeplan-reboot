package app.pokeplan.ui.mint

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import app.pokeplan.mint.CategoryKind
import app.pokeplan.mint.FinancialAccount
import app.pokeplan.mint.StatementImport
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.ToggleRow
import kotlinx.coroutines.launch

/** What the reader sends and where, in the words used before every send and in Settings (INTEGRATIONS_AND_PRIVACY.md 12.2). */
internal const val AI_SENDS = "Sent to Anthropic (api.anthropic.com), with your own API key: the screenshots you choose, the account's name, currency and type, and your category names. Nothing else from Mint is sent, and nothing is kept by PokéLife. Anthropic's API terms apply to what is sent, so crop out card numbers and anything else you don't want shared."

/** Mint → Settings: the opt-in switch and the sealed API key of the AI screenshot reader (REP-137). Hidden where the phone has no key store. */
@Composable
internal fun AiReaderSettings(model: AppModel) {
    val vault = model.aiKeys ?: return
    var on by remember { mutableStateOf(vault.enabled()) }
    var has by remember { mutableStateOf(vault.hasKey()) }
    var draft by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Read screenshots with AI")
            ToggleRow("Let an AI read my transaction screenshots", on) { vault.setEnabled(it); on = it; note = null }
            if (on) {
                Text(AI_SENDS, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (has) {
                    Text("An API key is saved on this phone, sealed with the phone's key store. It is not in backups.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    PixelButton("Remove the key", { vault.forget(); has = false; on = false; note = "Key removed. The reader is off." }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                } else {
                    PixelField(draft, { draft = it.trim().take(300) }, Modifier.fillMaxWidth(), label = "Anthropic API key", singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), visualTransformation = PasswordVisualTransformation())
                    PixelButton("Save key", {
                        if (vault.saveKey(draft)) { has = true; draft = ""; note = "Key saved." } else note = "This phone's key store could not keep the key."
                    }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, enabled = draft.isNotBlank())
                }
            }
            note?.let { Notice(it) }
        }
    }
}

/**
 * Mint → Import: pick screenshots, confirm what is sent, get a CSV back into the same preview as a pasted one (REP-137).
 * Reads nothing until the player has seen the confirmation for this send; a row is only saved after the usual preview.
 */
@Composable
internal fun AiReadBox(model: AppModel, account: FinancialAccount, onCsv: (csv: String, label: String) -> Unit, onNote: (String?) -> Unit) {
    val vault = model.aiKeys ?: return
    val picker = model.galleryPhotos ?: return
    if (!vault.enabled() || !vault.hasKey()) {
        Text("To have an AI read your screenshots, turn it on in Settings.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        return
    }
    val data = model.mintData
    val scope = rememberCoroutineScope()
    val client = remember { MintAiClient() }
    DisposableEffect(client) { onDispose { client.close() } }
    var pictures by remember { mutableStateOf<List<ByteArray>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    if (pictures.isEmpty()) {
        PixelButton("Read screenshots with AI", {
            onNote(null)
            picker.choose(MintAiClient.MAX_PICTURES) { picked, problem ->
                if (picked == null) onNote(problem ?: "Could not read those pictures.") else pictures = picked
            }
        }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, enabled = !busy)
        return
    }
    Notice("Send ${pictures.size} screenshot${if (pictures.size == 1) "" else "s"} to read? $AI_SENDS", tone = NoticeTone.WARNING)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton(if (busy) "Reading…" else "Send", {
            val key = vault.key()
            if (key == null) { onNote("The key could not be opened. Save it again in Settings."); pictures = emptyList(); return@PixelButton }
            val live = data.categories.filter { !it.archived }
            val prompt = StatementImport.agentPrompt(account, live.filter { it.kind == CategoryKind.EXPENSE }.map { it.name }, live.filter { it.kind == CategoryKind.INCOME }.map { it.name }, model.mint.today)
            val sent = pictures
            busy = true
            scope.launch {
                when (val reading = client.read(key, sent, prompt)) {
                    is AiReading.Failed -> onNote(reading.problem)
                    is AiReading.Text -> StatementImport.csvFromReply(reading.reply)
                        ?.let { onCsv(it, "AI reading of ${sent.size} screenshot${if (sent.size == 1) "" else "s"}") }
                        ?: onNote("The assistant did not send a list of transactions. Try again, or crop the screenshots to the list.")
                }
                busy = false
                pictures = emptyList()
            }
        }, Modifier.weight(1f), ModuleAccent.MINT.accent, enabled = !busy)
        PixelButton("Cancel", { pictures = emptyList() }, Modifier.weight(1f), Pixel.InkSoft, enabled = !busy)
    }
}
