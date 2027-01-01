package app.pokeplan.ui.link

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.FormHeadline
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveable
import app.pokeplan.ui.Glyph
import androidx.compose.ui.semantics.Role
import app.pokeplan.kit.Calendars
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.link.Answer
import app.pokeplan.link.Attachment
import app.pokeplan.link.BaZi
import app.pokeplan.link.Birth
import app.pokeplan.link.Birthplaces
import app.pokeplan.link.Body
import app.pokeplan.link.Disc
import app.pokeplan.link.Element
import app.pokeplan.link.LinkInsights
import app.pokeplan.link.Level
import app.pokeplan.link.LinkRules
import app.pokeplan.link.LoreChinese
import app.pokeplan.link.LorePersonality
import app.pokeplan.link.LoreWestern
import app.pokeplan.link.LoveLanguage
import app.pokeplan.link.Person
import app.pokeplan.link.Profile
import app.pokeplan.link.ProfileKit
import app.pokeplan.link.Social
import app.pokeplan.link.Trait
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.Actions
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.ModuleTabs
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing

private val tint: androidx.compose.ui.graphics.Color @Composable get() = ModuleAccent.LINK.accent
private val wordKeys = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
private val sentenceKeys = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
private val decimalKeys = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
internal fun PersonProfileTab(model: AppModel, p: Person, firstTab: Int = 0, startEditing: Boolean = false) {
    var asked by remember(p.id) { mutableStateOf<String?>(null) }
    var editingBirth by remember(p.id) { mutableStateOf(startEditing && firstTab == 2) }
    var editingMind by remember(p.id) { mutableStateOf(startEditing && firstTab == 1) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        if (firstTab == 0) AnswersPage(model, p, asked, startEditing) { asked = it }
        else if (editingMind) MindForm(model, p) { editingMind = false }
        else if (editingBirth) {
            val day = LinkInsights.of(model.linkData, p).birthday
            BirthForm(model, p, day?.month, day?.day, day?.year) { editingBirth = false }
        } else {
            StarsView(model, p) { editingBirth = true }
            MindView(model, p) { editingMind = true }
        }
    }
}

private fun setOf(model: AppModel, p: Person): String = ProfileKit.setFor(model.linkData.settings, p.category, p.questionSet)

private fun questionsOf(model: AppModel, p: Person): List<String> = ProfileKit.questionsOfSet(model.linkData.settings, setOf(model, p))

internal fun nextQuestion(model: AppModel, p: Person): String? =
    questionsOf(model, p).firstOrNull { q -> p.profile.answers.none { it.question.equals(q, ignoreCase = true) && it.answer.isNotBlank() } }

@Composable
internal fun AnswersPage(model: AppModel, p: Person, asked: String?, startEditing: Boolean = false, onAsk: (String?) -> Unit) {
    var editingAll by remember(p.id) { mutableStateOf(startEditing) }
    if (editingAll) {
        AboutForm(model, p) { editingAll = false }
        return
    }
    val pr = p.profile
    val questions = questionsOf(model, p)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        Avatar(p.avatar, 64.dp, LinkRules.displayName(p))
        PixelDropdown(
            ProfileKit.setNames(model.linkData.settings), setOf(model, p), { it?.ifBlank { "General" } ?: "General" },
            { if (it != null) model.link.pickQuestions(p.id, it) }, Modifier.weight(1f), key = tint, label = "Questions",
        )
    }
    val extra = pr.answers.map { it.question }.filter { q -> questions.none { it.equals(q, ignoreCase = true) } }
    val (answered, toAsk) = (questions + extra).partition { q -> answerOf(pr, q).isNotBlank() }
    Column {
        answered.forEach { q -> QuestionLine(model, p, q, answerOf(pr, q), asked, onAsk) }
        toAsk.filter { asked.equals(it, ignoreCase = true) }.forEach { q -> QuestionLine(model, p, q, "", asked, onAsk) }
    }
    val waiting = toAsk.filterNot { asked.equals(it, ignoreCase = true) }
    if (waiting.isNotEmpty()) Accordion("${waiting.size} to ask") {
        Column { waiting.forEach { q -> QuestionLine(model, p, q, "", asked, onAsk) } }
    }
    if (asked != null && (questions + extra).none { it.equals(asked, ignoreCase = true) }) onAsk(null)
    pr.socials.forEach { RecordRow(it.handle, it.platform) }
    if (pr.likes.isNotEmpty()) RecordRow(pr.likes.joinToString(", "), "Likes")
    if (pr.dislikes.isNotEmpty()) RecordRow(pr.dislikes.joinToString(", "), "Dislikes")
    PixelButton("Likes, links and more", { editingAll = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}

private fun answerOf(pr: Profile, question: String): String = pr.answers.firstOrNull { it.question.equals(question, ignoreCase = true) }?.answer.orEmpty()

@Composable
private fun QuestionLine(model: AppModel, p: Person, q: String, answer: String, asked: String?, onAsk: (String?) -> Unit) {
    if (asked.equals(q, ignoreCase = true)) AnswerField(model, p, q, answer) { onAsk(null) }
    else Column(Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).rowTap("Answer $q") { onAsk(q) }.padding(vertical = Spacing.S)) {
        Text(q, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (answer.isNotBlank()) Text(answer, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
    }
    Rule()
}

@Composable
private fun AnswerField(model: AppModel, p: Person, question: String, start: String, onDone: () -> Unit) {
    var text by rememberSaveable(p.id, question) { mutableStateOf(start) }
    var message by remember(p.id, question) { mutableStateOf<String?>(null) }
    fun write(value: String) {
        val others = p.profile.answers.filterNot { it.question.equals(question, ignoreCase = true) }
        val next = if (value.isBlank()) others
        else if (others.size == p.profile.answers.size) others + Answer(question, value.trim())
        else p.profile.answers.map { if (it.question.equals(question, ignoreCase = true)) it.copy(answer = value.trim()) else it }
        if (save(model, p, p.profile.copy(answers = next))) { model.saved(); onDone() } else "Not saved. Check the answer and try again.".let { message = it; model.refused(it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelField(text, { text = it.take(ProfileKit.ANSWER_MAX) }, Modifier.fillMaxWidth(), label = question, keyboardOptions = sentenceKeys)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Save", { write(text) }, Modifier.weight(1f), tint, enabled = text.isNotBlank() || start.isNotBlank(), compact = true)
            PixelButton("Cancel", onDone, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
private fun Opening(title: String, detail: String, content: @Composable () -> Unit) {
    var open by remember(title) { mutableStateOf(false) }
    RecordRow(title, detail, trail = { Glyph(if (open) "chevron-down" else "chevron-right", Pixel.InkSoft, size = 16.dp) }, onClick = { open = !open }, onClickLabel = if (open) "Close $title" else "Open $title")
    if (open) Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) { content() }
    Rule()
}

@Composable
private fun Reading(title: String, detail: String, meaning: String) {
    var open by remember(title, detail) { mutableStateOf(false) }
    RecordRow(title, detail, onClick = { open = !open }, onClickLabel = if (open) "Hide what it means" else "Show what it means")
    if (open) Text(meaning, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, modifier = Modifier.padding(bottom = Spacing.S))
}

private fun save(model: AppModel, p: Person, profile: Profile): Boolean = model.link.updateProfile(p.id, profile).record != null

@Composable
private fun AboutForm(model: AppModel, p: Person, onDone: () -> Unit) {
    val draft = model.formDraft("link:about:${p.id}")
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    var socials by draft.kept("socials") { mutableStateOf(p.profile.socials) }
    var likes by draft.kept("likes") { mutableStateOf(p.profile.likes.joinToString(", ")) }
    var dislikes by draft.kept("dislikes") { mutableStateOf(p.profile.dislikes.joinToString(", ")) }
    var answers by draft.kept("answers") { mutableStateOf(p.profile.answers) }
    var platform by draft.kept("platform") { mutableStateOf(ProfileKit.socialPlatforms.first()) }
    var handle by draft.kept("handle") { mutableStateOf("") }
    var question by draft.kept("question") { mutableStateOf<String?>(null) }
    var own by draft.kept("own") { mutableStateOf("") }
    var message by remember(p.id) { mutableStateOf<String?>(null) }
    app.pokeplan.ui.screens.UpTo(onDone)
    FormStack {
        FormGroup(title = "Socials") {
            socials.forEachIndexed { i, s ->
                RecordRow(s.handle, s.platform, trail = { PixelButton("Remove", { socials = socials.filterIndexed { j, _ -> j != i } }, color = Pixel.InkSoft, compact = true) })
            }
            PixelDropdown(ProfileKit.socialPlatforms, platform, { it ?: "" }, { if (it != null) platform = it }, Modifier.fillMaxWidth(), key = tint, label = "Platform")
            PixelField(handle, { handle = it.take(ProfileKit.TEXT_MAX) }, Modifier.fillMaxWidth(), label = "Handle or link", singleLine = true)
            PixelButton("Add", { socials = socials + Social(platform, handle.trim()); handle = "" }, Modifier.fillMaxWidth(), tint, enabled = handle.isNotBlank(), compact = true)
        }
        FormGroup(title = "Likes and dislikes") {
            PixelField(likes, { likes = it.take(400) }, Modifier.fillMaxWidth(), label = "Likes, separated by commas", minLines = 2, keyboardOptions = sentenceKeys)
            PixelField(dislikes, { dislikes = it.take(400) }, Modifier.fillMaxWidth(), label = "Dislikes, separated by commas", minLines = 2, keyboardOptions = sentenceKeys)
        }
        FormGroup(title = "Slambook") {
            answers.forEachIndexed { i, a ->
                PixelField(a.answer, { v -> answers = answers.mapIndexed { j, x -> if (j == i) x.copy(answer = v.take(ProfileKit.ANSWER_MAX)) else x } }, Modifier.fillMaxWidth(), label = a.question, keyboardOptions = sentenceKeys)
                PixelButton("Remove", { answers = answers.filterIndexed { j, _ -> j != i } }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
            val unused = questionsOf(model, p).filter { q -> answers.none { it.question.equals(q, ignoreCase = true) } }
            if (unused.isNotEmpty()) PixelDropdown(unused, question, { it ?: "" }, { q -> if (q != null) { answers = answers + Answer(q, ""); question = null } }, Modifier.fillMaxWidth(), key = tint, label = "Add a question", placeholder = "Choose")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                PixelField(own, { own = it.take(ProfileKit.TEXT_MAX) }, Modifier.weight(1f), label = "Your own question", singleLine = true, keyboardOptions = sentenceKeys)
                PixelButton("Add", { answers = answers + Answer(own.trim(), ""); own = "" }, color = tint, enabled = own.isNotBlank() && answers.none { it.question.equals(own.trim(), ignoreCase = true) })
            }
        }
        FormSave("Save", {
            val next = p.profile.copy(socials = if (handle.isBlank()) socials else socials + Social(platform, handle.trim()), likes = likes.split(',', '\n').toList(), dislikes = dislikes.split(',', '\n').toList(), answers = answers)
            if (save(model, p, next)) { model.saved(); onDone() } else "Not saved. Check the fields and try again.".let { message = it; model.refused(it) }
        }, tint)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
private fun MindView(model: AppModel, p: Person, onEdit: () -> Unit) {
    val pr = p.profile
    SectionLabel("Personality")
    val other = listOfNotNull(
        pr.enneagram.takeIf { it != 0 }?.let { if (pr.enneagramWing != 0) "Enneagram ${it}w${pr.enneagramWing}" else "Enneagram $it" },
        pr.attachment?.let { "${it.label} attachment" }, pr.disc.firstOrNull()?.let { "DISC ${it.label}" }, "Big Five".takeIf { pr.bigFive.isNotEmpty() },
    ).joinToString(", ")
    Column {
        fun add() = onEdit
        if (pr.mbti.isEmpty()) LinkLine("Type", "Add", onClick = add()).also { Rule() }
        else Opening("Type", pr.mbti) { Reading(pr.mbti, "Type", LorePersonality.mbti(pr.mbti)) }
        if (pr.loveLanguages.isEmpty()) LinkLine("Love language", "Add", onClick = add()).also { Rule() }
        else Opening("Love language", pr.loveLanguages.first().label) {
            pr.loveLanguages.forEachIndexed { i, l -> Reading(l.label, if (i == 0) "First" else "Number ${i + 1}", LorePersonality.loveLanguage(l)) }
        }
        if (other.isEmpty()) LinkLine("Other", "Add", onClick = add()).also { Rule() }
        else Opening("Other", other) {
            if (pr.enneagram != 0) Reading(
                if (pr.enneagramWing != 0) "${pr.enneagram}w${pr.enneagramWing}" else "${pr.enneagram}", "Enneagram",
                LorePersonality.enneagram(pr.enneagram) + if (pr.enneagramWing != 0) " Leans toward type ${pr.enneagramWing}." else "",
            )
            pr.attachment?.let { Reading(it.label, "Attachment", LorePersonality.attachment(it)) }
            pr.disc.forEachIndexed { i, d -> Reading(d.label, if (i == 0) "DISC, main" else "DISC, also", LorePersonality.disc(d)) }
            pr.bigFive.entries.sortedBy { it.key.ordinal }.forEach { (t, l) -> Reading("${l.label} ${t.label.lowercase()}", "Big Five", LorePersonality.bigFive(t, l)) }
        }
    }
    if (pr.mbti.isNotEmpty() || pr.loveLanguages.isNotEmpty() || other.isNotEmpty()) {
        Text(LorePersonality.DISCLAIMER, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelButton("Edit personality", onEdit, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun MindForm(model: AppModel, p: Person, onDone: () -> Unit) {
    val pr = p.profile
    var mbti by remember(p.id) { mutableStateOf(pr.mbti.takeIf { it.isNotEmpty() }) }
    var type by remember(p.id) { mutableStateOf(pr.enneagram.takeIf { it != 0 }) }
    var wing by remember(p.id) { mutableStateOf(pr.enneagramWing.takeIf { it != 0 }) }
    var love1 by remember(p.id) { mutableStateOf(pr.loveLanguages.getOrNull(0)) }
    var love2 by remember(p.id) { mutableStateOf(pr.loveLanguages.getOrNull(1)) }
    var attachment by remember(p.id) { mutableStateOf(pr.attachment) }
    var disc1 by remember(p.id) { mutableStateOf(pr.disc.getOrNull(0)) }
    var disc2 by remember(p.id) { mutableStateOf(pr.disc.getOrNull(1)) }
    var big by remember(p.id) { mutableStateOf(pr.bigFive) }
    var message by remember(p.id) { mutableStateOf<String?>(null) }
    var editing by remember(p.id) { mutableStateOf<String?>(null) }
    app.pokeplan.ui.screens.UpTo(onDone)
    FormStack {
        FormHeadline("Personality")
        FormGroup(title = "Type tests") {
            GroupBox {
                FormSetting("MBTI", mbti ?: "None", editing, { editing = it }) {
                    PixelDropdown(listOf<String?>(null) + ProfileKit.mbtiTypes, mbti, { it ?: "None" }, { mbti = it; editing = null }, Modifier.fillMaxWidth(), key = tint, label = "MBTI")
                }
                FormSetting("Enneagram", type?.toString() ?: "None", editing, { editing = it }) {
                    PixelDropdown(listOf<Int?>(null) + (1..9).toList(), type, { it?.toString() ?: "None" }, { type = it; wing = null; editing = null }, Modifier.fillMaxWidth(), key = tint, label = "Enneagram")
                }
                FormSetting("Wing", wing?.toString() ?: "None", editing, { editing = it }) {
                    val wings = type?.let { t -> listOf<Int?>(null, if (t == 1) 9 else t - 1, if (t == 9) 1 else t + 1) } ?: listOf(null)
                    PixelDropdown(wings, wing, { it?.toString() ?: "None" }, { wing = it; editing = null }, Modifier.fillMaxWidth(), key = tint, label = "Wing", enabled = type != null)
                }
                FormSetting("Attachment style", attachment?.label ?: "None", editing, { editing = it }) {
                    PixelChoice(listOf<Attachment?>(null) + Attachment.entries, attachment, { it?.label ?: "None" }, { attachment = it; editing = null }, label = "Attachment style", key = tint)
                }
            }
        }
        FormGroup(title = "Love language") {
            GroupBox {
                FormSetting("First", love1?.label ?: "None", editing, { editing = it }) {
                    PixelDropdown(listOf<LoveLanguage?>(null) + LoveLanguage.entries, love1, { it?.label ?: "None" }, { love1 = it; editing = null }, Modifier.fillMaxWidth(), key = tint, label = "First")
                }
                FormSetting("Second", love2?.label ?: "None", editing, { editing = it }) {
                    PixelDropdown(listOf<LoveLanguage?>(null) + LoveLanguage.entries.filter { it != love1 }, love2, { it?.label ?: "None" }, { love2 = it; editing = null }, Modifier.fillMaxWidth(), key = tint, label = "Second")
                }
            }
        }
        FormGroup(title = "DISC") {
            GroupBox {
                FormSetting("Main", disc1?.label ?: "None", editing, { editing = it }) {
                    PixelDropdown(listOf<Disc?>(null) + Disc.entries, disc1, { it?.label ?: "None" }, { disc1 = it; editing = null }, Modifier.fillMaxWidth(), key = tint, label = "Main")
                }
                FormSetting("Also", disc2?.label ?: "None", editing, { editing = it }) {
                    PixelDropdown(listOf<Disc?>(null) + Disc.entries.filter { it != disc1 }, disc2, { it?.label ?: "None" }, { disc2 = it; editing = null }, Modifier.fillMaxWidth(), key = tint, label = "Also")
                }
            }
        }
        FormGroup(title = "Big Five") {
            Column {
                Trait.entries.forEach { t ->
                    FormSetting(t.label, big[t]?.label ?: "None", editing, { editing = it }) {
                        PixelChoice(listOf<Level?>(null) + Level.entries, big[t], { it?.label ?: "None" }, { l -> big = if (l == null) big - t else big + (t to l); editing = null }, label = t.label, key = tint)
                    }
                }
            }
        }
        FormSave("Save", {
            val next = pr.copy(
                mbti = mbti.orEmpty(), enneagram = type ?: 0, enneagramWing = wing ?: 0, loveLanguages = listOfNotNull(love1, love2.takeIf { it != love1 }),
                attachment = attachment, disc = listOfNotNull(disc1, disc2.takeIf { it != disc1 }), bigFive = big,
            )
            if (save(model, p, next)) { model.saved(); onDone() } else "Not saved. Check the fields and try again.".let { message = it; model.refused(it) }
        }, tint)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}


private fun fmt(lon: Double): String = "${(((lon % 360.0) + 360.0) % 360.0 % 30.0).toInt()}°"

@Composable
private fun StarsView(model: AppModel, p: Person, onEdit: () -> Unit) {
    val data = model.linkData
    val ins = LinkInsights.of(data, p)
    val birth = p.profile.birth
    if (ins.birthday == null) {
        Text("No birthday yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelButton("Add birth details", onEdit, Modifier.fillMaxWidth(), tint, compact = true)
        return
    }
    val sunOnly = ins.sunByDate
    if (ins.date == null) {
        if (sunOnly != null) Reading(sunOnly.label, "Sun sign from the day", LoreWestern.sign(sunOnly) + " " + LoreWestern.element(sunOnly.element))
        Text("Add the birth year for the full chart.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelButton("Add birth details", onEdit, Modifier.fillMaxWidth(), tint, compact = true)
        return
    }
    val chart = ins.western!!
    val born = listOfNotNull(
        ins.date?.let { app.pokeplan.ui.AppFormats.dayMonthYear(it) },
        birth.minutes?.let { app.pokeplan.ui.AppFormats.minuteOfDay(it) },
        birth.placeName.takeIf { it.isNotBlank() },
    ).joinToString(", ")
    Text("Born $born. Worked out on this phone.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
    Column {
    Opening(chart.of(Body.SUN).sign.label, "Sun sign, Western chart") {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        listOf(Body.SUN, Body.MOON).forEach { b ->
            val pl = chart.of(b)
            val other = chart.maybe[b]
            val title = if (other != null) "${b.label} in ${pl.sign.label} or ${other.label}" else "${b.label} in ${pl.sign.label}"
            Reading(title, listOfNotNull(if (other != null) "birth time decides" else fmt(pl.longitude), chart.house(b)?.let { "house $it" }).joinToString(", "),
                LoreWestern.body(b) + " " + LoreWestern.sign(pl.sign) + " " + LoreWestern.element(pl.sign.element) + " " + LoreWestern.modality(pl.sign.modality))
        }
        chart.rising?.let { r -> Reading("Rising in ${r.label}", fmt(chart.ascendant!!), LoreWestern.RISING + " " + LoreWestern.sign(r)) }
        if (chart.rising == null) Text("Add a birth time and place for the rising sign.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Rule()
        chart.placements.filter { it.body != Body.SUN && it.body != Body.MOON }.forEach { pl ->
            val other = chart.maybe[pl.body]
            val title = if (other != null) "${pl.body.label} in ${pl.sign.label} or ${other.label}" else "${pl.body.label} in ${pl.sign.label}"
            val detail = listOfNotNull(fmt(pl.longitude), if (pl.retrograde) "retrograde" else null, chart.house(pl.body)?.let { "house $it" }).joinToString(", ")
            Reading(title, detail, LoreWestern.body(pl.body) + " " + LoreWestern.sign(pl.sign) + if (pl.retrograde) " " + LoreWestern.RETROGRADE else "")
        }
        if (chart.aspects.isNotEmpty()) {
            Rule()
            chart.aspects.take(8).forEach { a -> Reading("${a.a.label} ${a.kind.label} ${a.b.label}", "${(a.orb * 10).toInt() / 10.0}° apart from exact", LoreWestern.aspect(a.kind)) }
        }
        Text(LoreWestern.DISCLAIMER + " " + LoreWestern.APPROXIMATE, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }

    }
    if (ins.chineseOutOfRange) {
        Text("Chinese readings cover ${BaZi.FIRST_YEAR} to ${BaZi.LAST_YEAR}.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    } else {
        ins.zodiac?.let { z -> Opening(z.animal.toString(), "Chinese zodiac") { Reading("Year of the ${z.animal}", z.pillar.words, LoreChinese.animal(z.animal) + " " + LoreChinese.element(z.pillar.stem.element)) } }
        Opening("Four Pillars", "Year, month, day, hour") {
        ins.bazi?.let { b ->
            val rows = listOf("Year" to b.year, "Month" to b.month, "Day" to b.day, "Hour" to b.hour)
            rows.forEachIndexed { i, (name, pillar) ->
                if (pillar != null) Reading("$name pillar: ${pillar.label}", pillar.words, LoreChinese.pillars[i] + if (i == 2) " " + LoreChinese.dayMaster(b.dayMaster) else "")
            }
            if (b.hour == null) Text("Add a birth time for the hour pillar.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            val counts = b.elements
            Reading(Element.entries.joinToString(", ") { "${it.label} ${counts.getValue(it)}" }, "Five elements", LoreChinese.balance(counts))
        }
        ins.kua?.let { k ->
            Reading("Kua ${k.number}", if (k.east) "East group" else "West group", LoreChinese.kuaGroup(k.east) + " " + k.lucky.zip(LoreChinese.kuaDirections).joinToString(" ") { (d, w) -> "${d.label}: $w." })
        }
        if (ins.kua == null && birth.kuaFormula.isEmpty()) Text("Pick a Kua formula in the birth details for the Kua number.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    ins.lifePath?.let { n -> Opening("Life Path $n", "From the birthday") { Reading("Life Path $n", "From the birth date", LoreChinese.lifePath(n)) } }
    }
    PixelButton("Birth details", onEdit, Modifier.fillMaxWidth(), tint, compact = true)
}

@Composable
private fun BirthForm(model: AppModel, p: Person, m0: Int?, d0: Int?, y0: Int?, onDone: () -> Unit) {
    val b = p.profile.birth
    var month by remember(p.id) { mutableStateOf(m0?.toString().orEmpty()) }
    var day by remember(p.id) { mutableStateOf(d0?.toString().orEmpty()) }
    var year by remember(p.id) { mutableStateOf(y0?.toString().orEmpty()) }
    var time by remember(p.id) { mutableStateOf(b.minutes?.let { app.pokeplan.ui.AppFormats.minuteOfDay(it) }.orEmpty()) }
    var offset by remember(p.id) { mutableStateOf(ProfileKit.offsetText(b.utcOffsetMinutes)) }
    val named = Birthplaces.all.firstOrNull { it.name == b.placeName && it.latitude == b.latitude && it.longitude == b.longitude }
    var place by remember(p.id) { mutableStateOf(named?.name ?: if (b.latitude != null) OTHER else null) }
    var lat by remember(p.id) { mutableStateOf(b.latitude?.toString().orEmpty()) }
    var lon by remember(p.id) { mutableStateOf(b.longitude?.toString().orEmpty()) }
    var formula by remember(p.id) { mutableStateOf(b.kuaFormula) }
    var message by remember(p.id) { mutableStateOf<String?>(null) }
    var editing by remember(p.id) { mutableStateOf<String?>(null) }
    app.pokeplan.ui.screens.UpTo(onDone)
    FormStack {
        FormHeadline("Birth details")
        GroupBox {
            FormSetting("Date", listOfNotNull(listOfNotNull(month.toIntOrNull()?.takeIf { it in 1..12 }?.let { Calendars.monthName(it, short = true) }, day.takeIf { it.isNotBlank() }).joinToString(" ").takeIf { it.isNotEmpty() }, year.takeIf { it.isNotBlank() }).joinToString(", "), editing, { editing = it }) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelDropdown((1..12).toList(), month.toIntOrNull(), { mm -> if (mm == null) "" else Calendars.monthName(mm, short = true) }, { mm -> if (mm != null) month = mm.toString() }, Modifier.weight(1.2f), key = tint, label = "Month")
                    DigitsField(day, { day = it }, 2, Modifier.weight(0.8f), label = "Day")
                    DigitsField(year, { year = it }, 4, Modifier.weight(1f), label = "Year", placeholder = "unknown")
                }
            }
            FormSetting("Time", time, editing, { editing = it }, placeholder = "Unknown") {
                PixelField(time, { time = it.take(8) }, Modifier.fillMaxWidth(), label = "Time", placeholder = "unknown", singleLine = true)
            }
            FormSetting("UTC offset", offset, editing, { editing = it }) {
                PixelField(offset, { offset = it.take(7) }, Modifier.fillMaxWidth(), label = "UTC offset", singleLine = true)
            }
            val placeText = if (place == OTHER && (lat.isNotBlank() || lon.isNotBlank())) "$OTHER, $lat, $lon" else place ?: "Unknown"
            FormSetting("Birthplace", placeText, editing, { editing = it }) {
                PixelDropdown(listOf<String?>(null) + Birthplaces.all.map { it.name } + OTHER, place, { it ?: "Unknown" }, { place = it; if (it != OTHER) editing = null }, Modifier.fillMaxWidth(), key = tint, label = "Birthplace")
                if (place == OTHER) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(lat, { lat = it.take(9) }, Modifier.weight(1f), label = "Latitude", singleLine = true, keyboardOptions = decimalKeys)
                    PixelField(lon, { lon = it.take(10) }, Modifier.weight(1f), label = "Longitude", singleLine = true, keyboardOptions = decimalKeys)
                }
            }
            FormSetting("Kua formula", when (formula) { "A" -> "Male"; "B" -> "Female"; else -> "None" }, editing, { editing = it }) {
                PixelChoice(listOf("", "A", "B"), formula, { when (it) { "A" -> "Male"; "B" -> "Female"; else -> "None" } }, { formula = it ?: ""; editing = null }, label = "Formula", key = tint)
            }
        }
        FormSave("Save", {
            val mm = month.toIntOrNull(); val dd = day.toIntOrNull()
            val minutes = time.takeIf { it.isNotBlank() }?.let { app.pokeplan.app.ExactInput.parseTime(it)?.let { t -> t.hour * 60 + t.minute } }
            val off = ProfileKit.parseOffset(offset)
            val coords = if (place == OTHER) Birthplaces.coordinates(lat, lon) else null
            val chosen = place?.let { Birthplaces.named(it) }
            when {
                mm == null || dd == null -> ("Write the day and the month as numbers.").let { message = it; model.refused(it) } // copy-ok: result
                time.isNotBlank() && minutes == null -> ("Write the time like ${app.pokeplan.ui.AppFormats.time(8, 5)}.").let { message = it; model.refused(it) } // copy-ok: result
                off == null -> ("Write the UTC offset like 8 or -5:30.").let { message = it; model.refused(it) } // copy-ok: result
                place == OTHER && coords == null -> ("Write the latitude and longitude as numbers.").let { message = it; model.refused(it) } // copy-ok: result
                else -> {
                    val out = model.link.setBirthday(p.id, mm, dd, year.toIntOrNull())
                    if (out.record == null) (out.refused ?: "Not saved. Check the fields and try again.").let { message = it; model.refused(it) }
                    else {
                        val birth = Birth(
                            minutes = minutes, utcOffsetMinutes = off,
                            placeName = chosen?.name ?: if (coords != null) "Custom" else "", latitude = chosen?.latitude ?: coords?.first, longitude = chosen?.longitude ?: coords?.second,
                            kuaFormula = formula,
                        )
                        if (save(model, p, p.profile.copy(birth = birth))) { model.saved(); onDone() } else "Not saved. Check the fields and try again.".let { message = it; model.refused(it) }
                    }
                }
            }
        }, tint, enabled = month.isNotBlank() && day.isNotBlank())
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

private const val OTHER = "Other place"

internal fun profileSummary(model: AppModel, p: Person): String {
    val ins = LinkInsights.of(model.linkData, p)
    val sun = ins.western?.of(Body.SUN)?.sign ?: ins.sunByDate
    return listOfNotNull(sun?.label, ins.zodiac?.animal, p.profile.mbti.takeIf { it.isNotEmpty() }, p.profile.loveLanguages.firstOrNull()?.label).joinToString(", ")
}
