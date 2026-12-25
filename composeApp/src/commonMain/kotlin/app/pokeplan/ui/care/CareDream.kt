package app.pokeplan.ui.care

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.focusAction
import androidx.compose.foundation.layout.offset
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.care.CareAction
import app.pokeplan.care.CarePlay
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.care.PlayActivity
import app.pokeplan.care.PlayReaction
import app.pokeplan.care.Visitors
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.CosmeticForms
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.app.ExactInput
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.StatusIcon
import app.pokeplan.ui.StatusKind
import app.pokeplan.ui.pokemon.CarePartyPanel
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.theme.ModuleAccent
import kotlinx.datetime.TimeZone
import kotlin.math.roundToInt
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.screens.PixelDropdown
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.VisitorScene
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short
import app.pokeplan.app.careBuddy

internal enum class CareStage { DREAM, CALM, VISITORS }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CareScene(model: AppModel, openPokemon: (String) -> Unit, stage: CareStage, days: @Composable () -> Unit = {}) {
    val care = model.care
    androidx.compose.runtime.LaunchedEffect(care.today) { care.arrive() }
    val buddy = model.store.careBuddy ?: model.data.player.buddy
    val dream = stage == CareStage.DREAM
    val all = model.careData.visitors
    val meadow = if (dream) emptyList() else Visitors.meadow(all)
    val waiting = Visitors.queue(all).size
    val reunion = if (dream) null else model.careData.reunion
    var panel by remember { mutableStateOf<String?>(null) }
    var line by remember { mutableStateOf<String?>(null) }
    var speaker by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf<Int?>(null) }
    var timeWith by remember { mutableStateOf<String?>(null) }
    var awake by remember { mutableStateOf<String?>(null) }
    val visit = model.careData.visit
    val cooldown = remember { mutableStateOf(mapOf<String, Long>()) }
    val calm = model.stillMotion()
    androidx.compose.runtime.LaunchedEffect(awake) { if (awake != null) { kotlinx.coroutines.delay(AWAKE_MS); awake = null } }
    if (timeWith != null) UpTo { timeWith = null } else if (panel != null) UpTo { panel = null }

    fun tap(key: String, speciesId: Int) {
        val last = cooldown.value[key] ?: 0L
        val t = model.store.nowMillis
        if (t - last < TAP_COOLDOWN_MS) return
        cooldown.value = cooldown.value + (key to t)
        awake = key
        model.haptic(); model.cry(speciesId)
    }

    val pixel = springPixel()
    val spots = listOf(211 to 253, 308 to 253, 212 to 200, 300 to 200)
    val sceneWidth = if (dream) MIST_WIDTH else SPRING_WIDTH
    val bottom = if (dream) MIST_HEIGHT - MIST_DROP else SPRING_HEIGHT - SHORT_DROP
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(Sizes.PageScene).clip(PixelShape).border(Sizes.Hairline, Pixel.Border, PixelShape)) {
        if (dream) SceneImage(MIST_RISE, Modifier.matchParentSize(), DREAM_DARKNESS, scale = pixel, drop = MIST_SHORT_DROP)
        else SpringScene(Modifier.matchParentSize(), pixel, drop = SHORT_DROP)
        val art = with(androidx.compose.ui.platform.LocalDensity.current) { pixel.toDp() }
        @Composable
        fun Resident(id: Int, shiny: Boolean, name: String, key: String, speciesId: Int, x: Int, y: Int, size: Int, cosmetic: String? = null) {
            val left = this@BoxWithConstraints.maxWidth / 2 + art * (x - sceneWidth / 2)
            val floor = Sizes.PageScene - art * (bottom - y)
            val asleep = dream && awake != key
            AnimatedSprite(
                id, shiny, if (asleep) "$name, asleep" else name,
                Modifier.align(Alignment.TopStart).offset(x = left - (size / 2).dp, y = floor - size.dp)
                    .combinedClickable(
                        onClickLabel = "Hear $name", onLongClickLabel = "Details of $name",
                        onClick = { tap(key, speciesId) }, onLongClick = { panel = key },
                        role = Role.Button,
                    )
                    .semantics { customActions = listOf(CustomAccessibilityAction("Details of $name") { panel = key; true }) },
                size = size.dp, animate = !calm, fixedScale = pixel,
                action = if (asleep) SpriteAction.SLEEP else SpriteAction.IDLE, cosmetic = cosmetic,
                soak = !dream, ground = if (dream) 12.dp else 0.dp,
            )
            if (asleep && !calm) StatusIcon(
                StatusKind.SLEEP, pixel,
                Modifier.align(Alignment.TopStart).padding(start = left + (size / 10).dp, top = (floor - (size * 0.62f).dp - 30.dp).coerceAtLeast(0.dp)), loop = true, animate = true,
            )
        }
        if (buddy != null) Resident(buddy.shownForm.id, buddy.isShiny, buddy.nickname, buddy.id, buddy.speciesId, if (dream) sceneWidth / 2 else SPRING_POOL_X, if (dream) 279 else 227, 120, cosmetic = CosmeticForms.artKey(buddy))
        val found = careFound(model, if (dream) PokemonMethod.DREAM_WORLD else PokemonMethod.HOT_SPRING)
        if (found != null && stage != CareStage.VISITORS) found.options.first().let { o ->
            Resident(
                Dex.form(o.formIdentifier)?.id ?: Dex.defaultForm(o.speciesId).id, false, Dex.species(o.speciesId).name, found.id, o.speciesId,
                if (dream) DREAMER_X else if (dream) DREAMER_X else BATHER_X, if (dream) DREAMER_Y else BATHER_Y, 72,
            )
        }
        reunion?.friend?.let { f ->
            Resident(
                Dex.form(f.formIdentifier)?.id ?: Dex.defaultForm(f.speciesId).id, false, "${Dex.species(f.speciesId).name}, back to say hello",
                f.visitorId, f.speciesId, RETURNING_X, RETURNING_Y, 72, cosmetic = CosmeticForms.visitorArtKey(f.speciesId, f.visitorId),
            )
        }
        meadow.zip(spots).forEach { (v, p) ->
            Resident(Dex.form(v.formIdentifier)?.id ?: Dex.defaultForm(v.speciesId).id, false, Dex.species(v.speciesId).name, v.id, v.speciesId, p.first, p.second, 72, cosmetic = CosmeticForms.visitorArtKey(v.speciesId, v.id))
        }
        if (!dream) Text(
            if (waiting == 0) "No one waiting" else "$waiting waiting",
            style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.align(Alignment.TopStart).padding(Spacing.XS).clip(PixelShape).background(Pixel.Scrim.copy(alpha = 0.5f)).padding(horizontal = Spacing.S, vertical = Spacing.XS)
                .semantics { contentDescription = if (waiting == 0) "No visitors waiting" else "$waiting visitors waiting for a place" },
        )
    }
    line?.let { SpeakerBox(speaker, it) }
    reunion?.let { r ->
        val name = Dex.species(r.friend.speciesId).name
        SpeakerBox(name, "$name came back to say hello.")
        PixelButton("Say hello", { speaker = name; line = model.care.greetReunion(); model.cry(r.friend.speciesId) }, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent, main = true)
    }
    meadow.firstOrNull { it.speciesId == (visit?.speciesId ?: playing) }?.let { open ->
        VisitorScene(model, open, visit?.takeIf { it.speciesId == open.speciesId }, { line = it; speaker = Dex.species(open.speciesId).name }) { playing = null }
    }
    val key = panel
    if (key != null) {
        val visitor = meadow.firstOrNull { it.id == key }
        val owned = model.data.player.pokemon.firstOrNull { it.id == key }
        val speciesId = visitor?.speciesId ?: owned?.speciesId
        if (speciesId != null) {
            val action: Pair<String, () -> Unit>? = when {
                visitor == null -> if (dream) null else "Spend time" to { timeWith = key; panel = null }
                visit?.speciesId == visitor.speciesId -> null
                model.care.canVisit(visitor) -> "Visit" to {
                    if (model.care.startVisit(visitor.speciesId) != null) { playing = null; line = null; panel = null; model.haptic(); model.cry(visitor.speciesId) } else { speaker = null; line = "Not now." }
                }
                visit == null -> "Play" to { playing = visitor.speciesId; line = null; panel = null; model.haptic() }
                else -> null
            }
            PokemonPlayPanel(model, key, Dex.species(speciesId).name, owned?.nickname, visitor?.let { it.progress to Visitors.FRIEND_PROGRESS }, { panel = null }, action)
        }
    }
    if (dream) { CareMethodBox(model, PokemonMethod.DREAM_WORLD); days(); return }
    if (stage == CareStage.VISITORS) PixelButton("Notebook", { model.carePage = CarePage.Notebook() }, Modifier.fillMaxWidth(), Pixel.InkSoft)
    if (stage == CareStage.CALM) {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = "Spend time with them", role = Role.Button) { model.carePage = CarePage.Visitors }.heightIn(min = Spacing.Target),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (meadow.size == 1) "1 visitor" else "${meadow.size} visitors", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text("Spend time", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
        }
        HorizontalDivider(color = Pixel.Border)
        timeWith?.let { chosen ->
            androidx.compose.runtime.key(chosen) { PlayView(model, chosen.ifEmpty { null }) }
            PixelButton("Close", { timeWith = null }, color = Pixel.InkSoft, compact = true)
        }
        return
    }
    val chosen = timeWith
    if (chosen == null) PixelButton("Spend time", { timeWith = "" }, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent)
    else {
        androidx.compose.runtime.key(chosen) { PlayView(model, chosen.ifEmpty { null }) }
        PixelButton("Close", { timeWith = null }, color = Pixel.InkSoft, compact = true)
    }
    DreamersCard(model, playing, { playing = it }, { line = it })
    if (model.data.player.partyOf(app.pokeplan.core.pokemon.PartyIds.CARE).isNotEmpty()) CarePartyPanel(model, openPokemon)
}

private const val AWAKE_MS = 2_500L
private const val DREAM_DARKNESS = 0.25f
private const val MIST_RISE = "fa-mist-rise-forest"
private const val MIST_WIDTH = 456
private const val MIST_HEIGHT = 312
private const val MIST_DROP = 30

private const val DREAMER_X = 290

private const val DREAMER_Y = 275

private const val BATHER_Y = 260
private const val BATHER_X = 260
private const val SPRING_POOL_X = 260

private const val RETURNING_X = 260

private const val RETURNING_Y = 190
private const val SPRING_WIDTH = 504
private const val SPRING_HEIGHT = 408

private const val SHORT_DROP = 130

private const val MIST_SHORT_DROP = 80

@Composable
private fun SpeakerBox(speaker: String?, line: String) {
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (speaker != null) PixelTitle(speaker)
            Text(line, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

@Composable
private fun DreamersCard(model: AppModel, playing: Int?, setPlaying: (Int?) -> Unit, say: (String?) -> Unit) {
    val care = model.care
    val all = model.careData.visitors
    val meadow = Visitors.meadow(all)
    val waiting = Visitors.queue(all)
    var sendAway by remember { mutableStateOf<Int?>(null) }
    var showAway by remember { mutableStateOf(false) }
    if (all.isEmpty() && model.careData.dismissed.isEmpty()) return
    val visit = model.careData.visit
    val open = meadow.firstOrNull { it.speciesId == (visit?.speciesId ?: playing) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Dreamers")
            meadow.forEachIndexed { i, v ->
                val species = Dex.species(v.speciesId)
                val resting = care.resting(v)
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                PlainRow(
                    lead = {
                        AnimatedSprite(
                            Dex.form(v.formIdentifier)?.id ?: Dex.defaultForm(v.speciesId).id, false, species.name,
                            Modifier.size(Sizes.SpriteS).clickable(onClickLabel = "Hear ${species.name}", role = Role.Button) { model.cry(v.speciesId) },
                            size = Sizes.SpriteS, animate = !model.stillMotion(), cosmetic = CosmeticForms.visitorArtKey(v.speciesId, v.id),
                        )
                    },
                    trail = {
                        when {
                            visit?.speciesId == v.speciesId -> Text("Visiting", style = MaterialTheme.typography.labelMedium, color = Pixel.Tone)
                            care.canVisit(v) -> PixelButton("Visit", {
                                if (care.startVisit(v.speciesId) == null) say("Not now.") else { setPlaying(null); say(null); model.haptic(); model.cry(v.speciesId) }
                            }, color = Pixel.InkSoft, compact = true)
                            else -> PixelButton(if (playing == v.speciesId) "Playing" else "Play", {
                                setPlaying(v.speciesId); say(null); model.haptic()
                            }, color = Pixel.InkSoft, enabled = visit == null && playing != v.speciesId, compact = true)
                        }
                    },
                ) {
                    Column {
                        Text(species.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            listOfNotNull(
                                if (Visitors.friend(v)) "ready to be a friend" else if (v.progress == 0) "Just arrived" else "${v.progress} of ${Visitors.FRIEND_PROGRESS} warm",
                                if (resting) "ready about " + app.pokeplan.ui.AppFormats.minuteOfDay(v.restUntilMillis.toLocalDateTime(TimeZone.currentSystemDefault()).let { it.hour * 60 + it.minute }) else null,
                            ).joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                        )
                    }
                }
            }
            if (waiting.isNotEmpty()) {
                SectionLabel("Waiting for a place (${waiting.size})")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    waiting.forEach { v -> Sprite(Dex.form(v.formIdentifier)?.id ?: Dex.defaultForm(v.speciesId).id, false, "${Dex.species(v.speciesId).name}, waiting for a place", size = Sizes.IconL, cosmetic = CosmeticForms.visitorArtKey(v.speciesId, v.id)) }
                }
            }
            if (open != null && visit == null) {
                if (sendAway == open.speciesId) {
                    Text("Send ${Dex.species(open.speciesId).name} away? It keeps what it has earned, and you can ask it back.", style = MaterialTheme.typography.bodyMedium) // copy-ok: result
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton("Send away", { care.dismiss(open.speciesId); sendAway = null; setPlaying(null); say(null) }, color = Pixel.InkSoft, compact = true)
                        PixelButton("Keep", { sendAway = null }, color = Pixel.InkSoft, compact = true)
                    }
                } else PixelButton("Send away", { sendAway = open.speciesId }, color = Pixel.InkSoft, compact = true)
            }
            val away = model.careData.dismissed
            if (away.isNotEmpty()) {
                PixelButton(if (showAway) "Hide sent away" else "Sent away (${away.size})", { showAway = !showAway }, color = Pixel.InkSoft, compact = true)
                if (showAway) away.asReversed().forEachIndexed { i, v ->
                    val species = Dex.species(v.speciesId)
                    if (i > 0) HorizontalDivider(color = Pixel.Border)
                    PlainRow(
                        lead = { Sprite(Dex.form(v.formIdentifier)?.id ?: Dex.defaultForm(v.speciesId).id, false, species.name, size = Sizes.IconL, cosmetic = CosmeticForms.visitorArtKey(v.speciesId, v.id)) },
                        trail = { PixelButton("Ask back", { say(if (care.restore(v.id)) "${species.name} is back, waiting for a place." else "No room just now.") }, color = Pixel.InkSoft, compact = true) },
                    ) { Text(species.name, style = MaterialTheme.typography.bodyLarge) }
                }
            }
            MetAlbum(model)
        }
    }
}

@Composable
private fun PlainRow(lead: @Composable () -> Unit, trail: @Composable () -> Unit, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        lead()
        Box(Modifier.weight(1f)) { content() }
        trail()
    }
}

@Composable
private fun MetAlbum(model: AppModel) {
    val met = model.careData.met.sorted()
    if (met.isEmpty()) return
    SectionLabel("Met")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        met.forEach { id -> Sprite(Dex.defaultForm(id).id, false, Dex.species(id).name, size = Sizes.IconL) }
    }
}

private const val TAP_COOLDOWN_MS = 900L

@Composable
private fun PokemonPlayPanel(model: AppModel, key: String, species: String, nickname: String?, warmth: Pair<Int, Int>?, onClose: () -> Unit, action: Pair<String, () -> Unit>?) {
    val known = model.care.discoveredLikes(key)
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle(if (nickname != null && nickname != species) "$nickname, $species" else species)
            if (warmth != null) Text("Warmth ${warmth.first} of ${warmth.second}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text(
                if (known.isEmpty()) "Likes: unknown yet"
                else "Likes: " + known.joinToString(", ") { it.playName() },
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (action != null) PixelButton(action.first, action.second, color = Pixel.Tone, compact = true)
                PixelButton("Close", onClose, color = Pixel.InkSoft, compact = true)
            }
        }
    }
}

private fun CareAction.playName() = when (this) {
    CareAction.WORDS -> "encouragement"
    CareAction.TIME -> "toys and quiet time"
    CareAction.GIFT -> "treats"
    CareAction.SERVICE -> "grooming"
    CareAction.TOUCH -> "a gentle touch"
}

@Composable
internal fun PlayView(model: AppModel, initial: String?) {
    val care = model.care
    val all = model.data.player.pokemon
    var chosen by remember { mutableStateOf(initial ?: model.store.careBuddy?.id ?: model.data.player.buddyId ?: all.firstOrNull()?.id) }
    var activity by remember { mutableStateOf<PlayActivity?>(null) }
    var taps by remember { mutableStateOf(0) }
    var result by remember { mutableStateOf<String?>(null) }
    var inviting by remember { mutableStateOf(false) }
    var invited by remember { mutableStateOf(24) }
    val pokemon = all.firstOrNull { it.id == chosen }
    if (pokemon == null) { EmptyState("No one to spend time with yet"); return }
    val name = pokemon.nickname
    val known = care.discoveredLikes(pokemon.id)
    fun finish(done: PlayActivity) {
        val (reaction, paid) = care.playWith(pokemon.id, done)
        result = "$name ${reaction.line}" + if (paid != null && paid.isNotEmpty()) " A little something came of it." else ""
        model.cry(pokemon.speciesId); activity = null; taps = 0
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                AnimatedSprite(pokemon.shownForm.id, pokemon.isShiny, name, Modifier.size(Sizes.SpriteM), size = Sizes.SpriteM, animate = !model.stillMotion(), cosmetic = CosmeticForms.artKey(pokemon))
                Column(Modifier.weight(1f)) {
                    PixelTitle(name)
                    if (known.isNotEmpty()) Text("Likes: " + known.joinToString(", ") { it.playName() }, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                PixelButton(if (inviting) "Done" else "Someone else", { inviting = !inviting }, color = Pixel.InkSoft, compact = true)
            }
            if (inviting) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    val buddyId = model.data.player.buddyId
                    val ordered = (listOfNotNull(all.firstOrNull { it.id == buddyId }) + all.sortedByDescending { it.friendship }).distinctBy { it.id }
                    PixelDropdown(
                        ordered.take(invited), ordered.firstOrNull { it.id == chosen }, { it?.nickname ?: "" },
                        { p -> if (p != null) { chosen = p.id; inviting = false; activity = null; result = null } },
                        Modifier.fillMaxWidth(), label = "Invite from your collection",
                    )
                    if (ordered.size > invited) PixelButton("Show more", { invited += 24 }, color = Pixel.InkSoft, compact = true)
                }
            }
            val running = activity
            if (running == null) {
                val suggested = care.suggestion(pokemon.id)
                PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelDropdown(
                        PlayActivity.entries.toList(), suggested, { it?.label ?: "" },
                        { a -> if (a != null) { activity = a; taps = 0; result = null } },
                        Modifier.fillMaxWidth(), label = "Play",
                    )
                    PixelButton("Surprise me", { activity = care.surprise(pokemon.id); taps = 0; result = null }, color = Pixel.InkSoft, compact = true)
                }
            } else {
                Text("${running.label}: ${running.verb}", style = MaterialTheme.typography.bodyLarge)
                PixelBar(taps.toFloat() / running.taps, color = Pixel.Tone, label = "${running.label}: $taps of ${running.taps}")
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    PixelButton(running.verb, { model.haptic(); taps++; if (taps >= running.taps) finish(running) }, color = Pixel.Tone)
                    PixelButton("Stop for now", { activity = null; taps = 0 }, color = Pixel.InkSoft, compact = true)
                }
            }
            result?.let { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        }
    }
}
