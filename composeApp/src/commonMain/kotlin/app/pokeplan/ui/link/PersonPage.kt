package app.pokeplan.ui.link

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.theme.GlyphKey
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.link.DateKind
import app.pokeplan.link.LinkRules
import app.pokeplan.link.PartialDate
import app.pokeplan.link.Person
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.integrations.canStart
import app.pokeplan.ui.integrations.catchUpTitle
import app.pokeplan.ui.integrations.startEvent
import app.pokeplan.ui.screens.Actions
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.ToggleRow

private enum class PersonSub(val title: String) {
    LIKES("answers"), STARS("stars"), NOTES("notes"), TODO("to do"), CONNECTED("connections"), MEMORIES("memories"), SAFARI("Safari"), TEAM("team"), TEAM_ADD("add")
}

private fun subOf(tab: Int): PersonSub? = when (tab) { 1 -> PersonSub.LIKES; 2 -> PersonSub.NOTES; 3 -> PersonSub.TODO; 4 -> PersonSub.TEAM; 5 -> PersonSub.TEAM_ADD; else -> null }

@Composable
internal fun PersonScreen(model: AppModel, personId: String) {
    val p = model.linkData.people.firstOrNull { it.id == personId }
    if (p == null) {
        LaunchedEffect(personId) { model.linkPersonId = null }
        return
    }
    val close = { model.linkPersonId = null }
    var choosing by remember(p.id) { mutableStateOf(false) }
    var sub by remember(p.id) { mutableStateOf(subOf(model.linkPersonTab)) }
    var editing by remember(p.id) { mutableStateOf(false) }
    var asked by remember(p.id) { mutableStateOf<String?>(null) }
    var asking by remember(p.id) { mutableStateOf(false) }
    var archiving by remember(p.id) { mutableStateOf(false) }
    val name = LinkRules.displayName(p)
    val first = name.substringBefore(' ').let { if (it.length > 14) "Person" else it }
    val title = when {
        p.isMe -> "My profile"
        sub == PersonSub.TEAM -> "$first's team"
        sub == PersonSub.TEAM_ADD -> "Add to team"
        else -> sub?.let { "$first, ${it.title}" } ?: first
    }
    SectionScaffold(
        title, null, onBack = close, icon = LinkSection.PEOPLE.icon, color = Module.LINK.look.header,
        trailing = {
            if (sub != null) LinkMenuKey(model)
            else if (!editing && !choosing) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                GlyphKey("pencil", "Edit", { editing = true })
                PersonMenu(model, p, onArchive = { archiving = true }, onDelete = { asking = true })
            }
        },
        foot = when {
            sub == PersonSub.LIKES && asked == null -> nextQuestion(model, p)?.let { q ->
                { PixelButton("Ask the next question", { asked = q }, Modifier.weight(1f), ModuleAccent.LINK.accent, main = true) }
            }
            sub == null && !editing && !choosing && hasPokemonBar(model, p) -> ({ PokemonBar(model, p, onTeam = { sub = PersonSub.TEAM }, onAdd = { sub = PersonSub.TEAM_ADD }, onSafari = { sub = PersonSub.SAFARI }) })
            else -> null
        },
        footModifier = if (sub == null) Modifier.pokemonBarBand() else Modifier,
    ) {
        if (choosing) { UpTo { choosing = false }; PersonPicture(model, p) { choosing = false }; return@SectionScaffold }
        if (editing) { UpTo { editing = false }; GroupBox { PersonForm(model, p) { editing = false } }; return@SectionScaffold }
        val page = sub
        if (page == null && asking) DeletePerson(model, p, onKeep = { asking = false }, onClose = close)
        else if (page == null && archiving) ArchivePerson(model, p, onKeep = { archiving = false }, onClose = close)
        else if (page == null) PersonLines(model, p, onPicture = { choosing = true }, onPage = { sub = it }, onClose = close)
        else if (page != null) {
            UpTo { sub = if (page == PersonSub.TEAM_ADD) PersonSub.TEAM else null }
            when (page) {
                PersonSub.LIKES -> AnswersPage(model, p, asked) { asked = it }
                PersonSub.STARS -> PersonProfileTab(model, p, firstTab = 1)
                PersonSub.NOTES -> PersonNotes(model, p)
                PersonSub.TODO -> PersonFollowUps(model, p)
                PersonSub.CONNECTED -> PersonConnections(model, p)
                PersonSub.MEMORIES -> PersonMemories(model, p)
                PersonSub.SAFARI -> SafariPanel(model, p)
                PersonSub.TEAM -> PersonTeamPage(model, p) { sub = PersonSub.TEAM_ADD }
                PersonSub.TEAM_ADD -> TeamPicker(model, p) { sub = PersonSub.TEAM }
            }
        }
    }
}

@Composable
private fun PersonMemories(model: AppModel, p: Person) {
    val link = model.link
    var adding by rememberSaveable(p.id) { mutableStateOf(false) }
    if (adding) { FormBox { MemoryForm(model, existing = null, presetPersonId = p.id, onDone = { adding = false }) }; return }
    LinkColumn {
        PixelButton("Add memory", { adding = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        link.memoriesOf(p.id).forEach { m ->
            val label = link.memoryLabel(m)
            androidx.compose.runtime.key(m.id) {
                SwipeRow({ deleteMemory(model, m) }, "Delete memory", model.stillMotion()) {
                    RecordRow(label, LinkRules.dateLabel(m.date, app.pokeplan.ui.AppFormats.display), lead = { MemoryLead(model.linkData, m, label, 48.dp) }, onClick = { openMemory(model, m.id) }, onClickLabel = "Open the memory")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonLines(model: AppModel, p: Person, onPicture: () -> Unit, onPage: (PersonSub) -> Unit, onClose: () -> Unit) {
    val link = model.link
    val data = model.linkData
    val today = model.store.today
    val accent = ModuleAccent.LINK.accent
    var moreOpen by remember(p.id) { mutableStateOf(false) }
    var addingDate by rememberSaveable(p.id) { mutableStateOf(false) }
    var addingMemory by rememberSaveable(p.id) { mutableStateOf(false) }
    var contactOpen by remember(p.id) { mutableStateOf(false) }
    val dates = LinkRules.datesOf(data, p.id)
    if (addingDate) {
        DateForm(model, null, onDone = { addingDate = false }, presetPerson = p.id)
        return
    }
    if (addingMemory) {
        UpTo { addingMemory = false }
        FormBox { MemoryForm(model, existing = null, presetPersonId = p.id, onDone = { addingMemory = false }) }
        return
    }

    val lastMet = link.memoriesOf(p.id).firstOrNull { it.date.year != null && it.date.month != null && it.date.day != null }
    val toDos = LinkRules.open(data, today, p.id)
    TextBox { PersonHeading(p, LinkRules.groupNames(data, p), onPicture) }
    val contact = model.phone?.takeIf { it.canContact }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        if (contact != null && p.phone.isNotBlank()) {
            PixelButton("Call", { contact.call(p.phone) }, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Message", { contact.message(p.phone) }, Modifier.weight(1f), Pixel.InkSoft)
        }
        PixelButton("Add memory", { addingMemory = true }, Modifier.weight(1f), accent, main = true)
    }

    if (lastMet != null || dates.isNotEmpty() || toDos.isNotEmpty()) GroupBox {
        if (lastMet != null) {
            LinkLine("Last met", "${link.memoryLabel(lastMet)}, ${LinkRules.metShort(data, p.id, today).orEmpty().removePrefix("Met ")}", chevron = false) { openMemory(model, lastMet.id) }
            Rule()
        }
        dates.forEach { d ->
            val u = LinkRules.next(d, today)
            val value = if (u == null) d.year?.let { y -> app.pokeplan.ui.AppFormats.dayMonthYear(kotlinx.datetime.LocalDate(y, d.month, d.day)) } ?: app.pokeplan.ui.AppFormats.dayMonth(d.month, d.day) else {
                val years = u.years?.let { n -> if (d.kind == DateKind.BIRTHDAY) "turns $n" else "$n years" }
                listOfNotNull(dayMonth(u.day), years).joinToString(", ")
            }
            androidx.compose.runtime.key(d.id) {
                SwipeRow({ deleteDate(model, d) }, "Delete date", model.stillMotion()) { LinkLine(d.title, value) }
            }
            Rule()
        }
        toDos.forEach { f ->
            androidx.compose.runtime.key(f.id) {
                SwipeRow({ deleteFollowUp(model, f) }, "Delete to do", model.stillMotion()) { LinkLine(f.title, dueText(f, today) ?: "No day", chevron = false) { onPage(PersonSub.TODO) } }
            }
            Rule()
        }
    }

    GroupBox {
        LinkLine("Memories", "${link.memoriesOf(p.id).size}") { onPage(PersonSub.MEMORIES) }
        val photos = link.photosOfPerson(p.id)
        if (photos.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val shown = photos.take(3)
            shown.forEach { ph -> PhotoTile(ph, Modifier.weight(1f).aspectRatio(1.2f)) { openPhotos(model, photos, ph) { id -> openMemory(model, id) } } }
            repeat(3 - shown.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
        }
        Rule()
        val pr = p.profile
        val written = pr.socials.size + pr.likes.size + pr.dislikes.size + pr.answers.size
        LinkLine("Likes and answers", if (written == 0) "Add" else "$written") { onPage(PersonSub.LIKES) }; Rule()
        LinkLine("Personality and stars", profileSummary(model, p).ifEmpty { "Add" }) { onPage(PersonSub.STARS) }; Rule()
        val notes = link.notesOf(p.id).size
        LinkLine("Notes", if (notes == 0) "Add" else "$notes") { onPage(PersonSub.NOTES) }; Rule()
        val connections = link.connectionsOf(p.id)
        if (connections.isNotEmpty() || data.people.size > 1) {
            val firstOne = connections.firstOrNull()?.let { (c, other) -> "${LinkRules.displayName(other)}, ${c.label}" }
            LinkLine("Connected to", when { firstOne == null -> "Add"; connections.size == 1 -> firstOne; else -> "$firstOne and ${connections.size - 1} more" }) { onPage(PersonSub.CONNECTED) }
            Rule()
        }
    }
    app.pokeplan.ui.integrations.PersonEvents(model, p.id)

    FormDisclosure("More", moreOpen, { moreOpen = !moreOpen }) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val uri = androidx.compose.ui.platform.LocalUriHandler.current
            if (p.phones.isNotEmpty() || p.emails.isNotEmpty() || p.address.isNotBlank()) FormDisclosure("Contact", contactOpen, { contactOpen = !contactOpen }) {
                LinkColumn {
                    val severalPhones = p.phones.size > 1
                    p.phones.forEachIndexed { i, number ->
                        if (!severalPhones) LinkLine("Phone", number)
                        else {
                            val detail = if (i == 0) "Main number. Call and Message use it" else "Phone"
                            if (i == 0 || contact == null) RecordRow(number, detail)
                            else RecordRow(number, detail, trail = { PixelButton("Call", { contact.call(number) }, color = Pixel.InkSoft, compact = true) })
                        }
                        Rule()
                    }
                    p.emails.forEachIndexed { i, address ->
                        if (p.emails.size == 1) LinkLine("Email", address) else RecordRow(address, if (i == 0) "Main email" else "Email")
                        Rule()
                    }
                    if (p.address.isNotBlank()) {
                        val maps = LinkRules.mapsUrl(p.address)
                        RecordRow(p.address, "Address", onClick = maps?.let { url -> { uri.openUri(url) } }, onClickLabel = "Open the address in Google Maps"); Rule()
                    }
                    if (contact != null && p.email.isNotBlank()) PixelButton("Email", { contact.email(p.email) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
            }
            if (p.tags.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                p.tags.forEach { t -> PixelButton("#$t", { model.linkSearchRequest = t; model.linkSection = null; onClose() }, color = Pixel.InkSoft, compact = true) }
            }
            LinkLine("To dos", "${link.openFollowUps(p.id).size}") { onPage(PersonSub.TODO) }
            app.pokeplan.ui.integrations.PersonTimeline(model, p.id)
            Actions {
                PixelButton("Add date", { addingDate = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                if (canStart(model, Module.PLAN)) PixelButton(
                    "Plan a catch-up", { startEvent(model, null, catchUpTitle(LinkRules.displayName(p).substringBefore(' ')), today, listOf(p.id), allDay = false) },
                    Modifier.weight(1f), Pixel.InkSoft, compact = true,
                )
            }
        }
    }
}

@Composable
private fun PersonMenu(model: AppModel, p: Person, onArchive: () -> Unit, onDelete: () -> Unit) {
    val pin = if (p.favorite) "Unpin" else "Pin"
    val archive = if (p.isMe) null else if (p.archived) "Restore to People" else "Archive"
    app.pokeplan.ui.screens.PixelDropdown(
        listOfNotNull(pin, archive, "Delete"), null as String?, { it.orEmpty() },
        { choice ->
            when (choice) {
                pin -> model.link.setFavorite(p.id, !p.favorite)
                "Restore to People" -> model.link.setArchived(p.id, false)
                "Archive" -> onArchive()
                "Delete" -> onDelete()
            }
        },
        icon = "more-horizontal", placeholder = "Person actions",
    )
}

@Composable
private fun ArchivePerson(model: AppModel, p: Person, onKeep: () -> Unit, onClose: () -> Unit) {
    val link = model.link
    Confirm("Keep ${LinkRules.displayName(p)} in your archive, out of the People list? Their memories, dates and photos stay; their reminders stop.", "Archive", keep = "Not now", onConfirm = {
        val before = model.linkData
        link.setArchived(p.id, true)
        model.offerUndo("Archived: ${LinkRules.displayName(p)}", link.undoTo(before))
        onKeep(); onClose()
    }, onKeep = onKeep)
}

@Composable
private fun DeletePerson(model: AppModel, p: Person, onKeep: () -> Unit, onClose: () -> Unit) {
    val link = model.link
    val data = model.linkData
    var keepDates by remember(p.id) { mutableStateOf(true) }
    var keepFollowUps by remember(p.id) { mutableStateOf(true) }
    val nd = LinkRules.datesOf(data, p.id).count { it.partnerId == null }
    val nf = data.followUps.count { it.personId == p.id }
    Text("Delete ${LinkRules.displayName(p)} and their notes?", style = MaterialTheme.typography.bodyLarge)
    if (data.connections.any { it.involves(p.id) }) Text("Their connections go; nobody else changes.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
    if (data.memories.any { p.id in it.personIds }) Text("Their memories stay, without them.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
    if (nd > 0) ToggleRow(if (nd == 1) "Keep their date" else "Keep their $nd dates", keepDates, detail = "Kept dates stay, with no person on them.") { keepDates = it } // copy-ok: result
    if (nf > 0) ToggleRow(if (nf == 1) "Keep their to do" else "Keep their $nf to dos", keepFollowUps, detail = "Kept ones stay, with no person on them.") { keepFollowUps = it } // copy-ok: result
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelButton("Delete", {
            val before = model.linkData
            link.deletePerson(p.id, keepDates, keepFollowUps); onClose()
            model.offerUndo("Deleted: ${LinkRules.displayName(p)}", link.undoTo(before))
        }, Modifier.weight(1f), Pixel.Danger, compact = true)
        PixelButton("Keep them", onKeep, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }
}
