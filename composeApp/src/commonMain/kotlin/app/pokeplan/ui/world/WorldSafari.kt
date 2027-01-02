package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.core.dex.Dex
import app.pokeplan.link.LinkRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariPlace
import app.pokeplan.world.SafariResident
import kotlin.random.Random

private const val MONEY = "\u20BD"
private const val FRIEND_DAYS = 3

private fun name(resident: SafariResident): String = Dex.species(resident.species).name

private fun name(park: SafariPark, resident: SafariResident): String = Dex.species(Safari.species(park, resident)).name

internal fun friendVisit(model: AppModel, park: SafariPark): SafariGuestFriend? {
    val random = Random(park.seed * 211 + park.day)
    if (!model.link.safariOn || random.nextInt(FRIEND_DAYS) != 0) return null
    val person = model.linkData.people.filter { !it.isMe && !it.archived && model.link.safariPool(it.id).isNotEmpty() }.randomOrNull(random) ?: return null
    return SafariGuestFriend(model.link.safariPool(person.id).first().speciesId, LinkRules.displayName(person))
}

internal fun safariMoney(value: Int): String {
    val digits = kotlin.math.abs(value).toString().reversed().chunked(3).joinToString(",").reversed()
    return if (value < 0) "-$MONEY$digits" else "$MONEY$digits"
}

@Composable
internal fun ParkPurse(park: SafariPark) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Purse(safariMoney(park.money), "park money")
        StarRow(park.stars, "${park.stars} of ${Safari.STAR_FAME.size} park stars", Pixel.Yellow, Color.White)
    }
}

@Composable
private fun StarRow(stars: Int, spoken: String, on: Color, off: Color, of: Int = Safari.STAR_FAME.size) {
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }) {
        repeat(of) { i -> SafariStar(if (i < stars) on else off, Spacing.L, Modifier.padding(Spacing.Tight).alpha(if (i < stars) 1f else FAINT)) }
    }
}

private const val FAINT = 0.35f

@Composable
private fun MoodBar(mood: Int) {
    Row(Modifier.semantics { contentDescription = "Mood $mood of ${Safari.MOOD_MOST}" }, horizontalArrangement = Arrangement.spacedBy(Spacing.Tight)) {
        repeat(Safari.MOOD_MOST) { i -> Box(Modifier.size(Spacing.L, Spacing.S).background(if (i >= mood) Pixel.Border else if (mood >= Safari.HAPPY) Pixel.Green else Pixel.Warning)) }
    }
}

@Composable
private fun ResidentFace(park: SafariPark, resident: SafariResident) =
    Portrait(Dex.defaultForm(Safari.species(park, resident)).id, resident in park.shiny, "", size = pagePortraitSize())

@Composable
internal fun SafariChoices(park: SafariPark, plot: Int, modifier: Modifier, onClose: () -> Unit, onPick: ((SafariPark) -> SafariPark) -> Unit) {
    val here = park.plots[plot]
    fun price(cost: Int, stars: Int): String = if (park.stars < stars) "At $stars ${if (stars == 1) "star" else "stars"}" else "$cost"
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Text("Choose a resident", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            PixelButton("Close", onClose, color = Pixel.InkSoft, compact = true)
        }
        here?.place?.let { place ->
            Safari.levelPrice(park, place)?.let { cost ->
                val ready = park.money >= cost && park.stars >= Safari.levelStars(park, place)
                FactRow("Nicer ${place.label.lowercase()}", "Lifts the mood there", action = "Improve $cost".takeIf { ready }, value = if (ready) "" else price(cost, Safari.levelStars(park, place)), onClick = if (ready) ({ onPick { Safari.improve(it, place) } }) else null)
            }
        }
        val team = park.team.filter { it != here?.resident }
        val owned = park.team.map { it.line }.toSet()
        val (unlocked, locked) = SafariResident.invitations.filterNot { it in owned }.partition { park.stars >= it.stars }
        val (readyNow, saving) = unlocked.partition { park.money >= it.price }
        val (placed, free) = team.partition { resident -> park.plots.values.any { it.resident == resident } }
        @Composable
        fun Member(resident: SafariResident, value: String) =
            FactRow(name(park, resident), likes(resident), lead = { ResidentFace(park, resident) }, value = value, below = { MoodBar(Safari.moodAt(park, resident, plot)) }, onClick = { onPick { Safari.settleIn(it, resident, plot) } })
        if (free.isNotEmpty()) WorldHead("Owned, ready to settle")
        free.forEach { Member(it, "Settle in") }
        if (placed.isNotEmpty()) WorldHead("Owned, in another habitat")
        placed.forEach { Member(it, "Move here") }
        if (here != null) PixelButton("Leave it free", { onPick { Safari.clear(it, plot) } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
        WorldHead("Attractions")
        SafariPlace.entries.filter { !it.home && it != here?.place }.forEach { place ->
            val have = park.built[place] ?: 0
            if (have > 0) FactRow(place.label, value = if (park.plots.values.count { it.place == place } < have) "Settle in" else "Move here", onClick = { onPick { Safari.setUp(it, place, plot) } })
            Safari.placePrice(park, place)?.let { cost ->
                val ready = park.money >= cost && park.stars >= place.stars
                FactRow(if (have > 0) "Another ${place.label.lowercase()}" else place.label, if (place == SafariPlace.STALL) "Guests buy lunch" else "Draws more guests", action = "Build $cost".takeIf { ready }, value = if (ready) "" else price(cost, place.stars), onClick = if (ready) ({ onPick { Safari.build(it, place, plot) } }) else null)
            }
        }
        @Composable
        fun Invitations(title: String, residents: List<SafariResident>, ready: Boolean = false) {
            if (residents.isEmpty()) return
            WorldHead(title)
            residents.forEach { resident ->
                val cost = safariMoney(resident.price)
                FactRow(name(resident), "${resident.home.label}, likes ${name(resident.friend)}",
                    lead = { ResidentFace(park, resident) }, below = { MoodBar(Safari.moodAt(park, resident, plot)) },
                    action = "Invite $cost".takeIf { ready }, value = if (ready) "" else cost,
                    onClick = if (ready) ({ onPick { Safari.invite(it, resident, plot) } }) else null)
            }
        }
        Invitations("Invite now", readyNow, true)
        Invitations("Save up", saving)
        locked.groupBy { it.stars }.forEach { (stars, residents) ->
            Invitations("Unlock at $stars ${if (stars == 1) "star" else "stars"}", residents)
        }
    }
}

private fun likes(resident: SafariResident): String = "Likes ${name(resident.friend)}"
