package app.pokeplan.ui.heal

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.heal.Appointment
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealthNote
import app.pokeplan.heal.Severity
import app.pokeplan.heal.SymptomRecord
import app.pokeplan.plan.toEpochMillis
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

private val PAST = listOf("Today" to 0, "Yesterday" to -1)

internal sealed interface RecordForm {
    data class Symptom(val record: SymptomRecord?) : RecordForm
    data class Visit(val record: Appointment?) : RecordForm
    data class Note(val record: HealthNote?) : RecordForm
}

@Composable
internal fun OtherRecords(model: AppModel, query: String, onForm: (RecordForm) -> Unit) {
    val data = model.healData
    val visits = data.appointments.filter { HealRules.matches(query, it.name, it.place, it.note) }.sortedByDescending { it.day }
    val symptoms = data.symptoms.filter { HealRules.matches(query, it.name, it.note) }.sortedByDescending { it.startMillis }
    val notes = data.healthNotes.filter { HealRules.matches(query, it.text) }.sortedByDescending { it.day }
    if (visits.isNotEmpty()) RecordSection("Visits") {
        visits.forEach { v ->
            androidx.compose.runtime.key(v.id) {
                app.pokeplan.ui.screens.SwipeRow({ deleteRecord(model, RecordForm.Visit(v)) }, "Delete visit", model.stillMotion()) {
                    RecordLine("town-map", v.name, listOfNotNull(v.day.short(), v.time?.let { clockText(it) }, v.place.takeIf { it.isNotBlank() }).joinToString(", ")) { onForm(RecordForm.Visit(v)) }
                }
            }
        }
    }
    if (symptoms.isNotEmpty() || notes.isNotEmpty()) RecordSection("Symptoms and notes") {
        symptoms.forEach { s ->
            androidx.compose.runtime.key(s.id) {
                app.pokeplan.ui.screens.SwipeRow({ deleteRecord(model, RecordForm.Symptom(s)) }, "Delete symptom", model.stillMotion()) {
                    RecordLine("pretty-wing", s.name, listOfNotNull(s.day.short(), s.severity?.label).joinToString(", ")) { onForm(RecordForm.Symptom(s)) }
                }
            }
        }
        notes.forEach { n ->
            androidx.compose.runtime.key(n.id) {
                app.pokeplan.ui.screens.SwipeRow({ deleteRecord(model, RecordForm.Note(n)) }, "Delete note", model.stillMotion()) {
                    RecordLine("journal", n.text.lineSequence().first(), n.day.short()) { onForm(RecordForm.Note(n)) }
                }
            }
        }
    }
}

@Composable
private fun RecordSection(title: String, rows: @Composable () -> Unit) {
    app.pokeplan.ui.theme.GroupBox(title) {
        rows()
    }
}

@Composable
private fun RecordLine(icon: String, name: String, detail: String, onOpen: () -> Unit) {
    HistoryRow(onClick = onOpen, onClickLabel = "Change", trail = { app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            app.pokeplan.ui.ItemIcon(icon, description = null)
            Column {
                Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
    Rule()
}

@Composable
internal fun RecordFormPage(model: AppModel, form: RecordForm, onDone: () -> Unit) {
    val draft = model.formDraft("heal:record:$form")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    var refused by draft.kept("refused") { mutableStateOf<String?>(null) }
    var save by draft.kept("save") { mutableStateOf<() -> String?>({ null }) }
    val exists = when (form) {
        is RecordForm.Symptom -> form.record != null
        is RecordForm.Visit -> form.record != null
        is RecordForm.Note -> form.record != null
    }
    FootedPage(
        foot = {
            PixelButton("Save", {
                val why = save()
                refused = why
                if (why == null) { model.saved(); onDone() } else model.refused(why)
            }, Modifier.weight(1f), ModuleAccent.HEAL.accent, main = true)
        },
    ) {
        refused?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
        val register: (() -> String?) -> Unit = { save = it }
        when (form) {
            is RecordForm.Symptom -> SymptomFields(model, form.record, register)
            is RecordForm.Visit -> VisitFields(model, form.record, register)
            is RecordForm.Note -> NoteFields(model, form.record, register)
        }
        if (exists) PixelButton("Delete", {
            deleteRecord(model, form)
            onDone()
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

private fun deleteRecord(model: AppModel, form: RecordForm) {
    val before = model.healData
    when (form) {
        is RecordForm.Symptom -> model.heal.deleteSymptom(form.record!!.id)
        is RecordForm.Visit -> model.heal.deleteAppointment(form.record!!.id)
        is RecordForm.Note -> model.heal.deleteHealthNote(form.record!!.id)
    }
    model.offerUndo("Deleted", model.heal.undoTo(before))
}

@Composable
private fun SymptomFields(model: AppModel, record: SymptomRecord?, register: (() -> String?) -> Unit) {
    val zone = TimeZone.currentSystemDefault()
    val today = model.store.today
    val started = record?.startMillis?.toLocalDateTime(zone) ?: model.store.nowMillis.toLocalDateTime(zone)
    val ended = record?.endMillis?.toLocalDateTime(zone)
    var name by remember { mutableStateOf(record?.name.orEmpty()) }
    var severity by remember { mutableStateOf(record?.severity) }
    var startDay by remember { mutableStateOf(started.date) }
    var startTime by remember { mutableStateOf(started.time) }
    var endDay by remember { mutableStateOf(ended?.date) }
    var endTime by remember { mutableStateOf(ended?.time ?: started.time) }
    var note by remember { mutableStateOf(record?.note.orEmpty()) }
    var editing by remember { mutableStateOf<String?>(null) }
    fun moment(day: LocalDate, time: LocalTime) = "${day.short()}, ${app.pokeplan.ui.AppFormats.time(time)}"
    register {
        val start = LocalDateTime(startDay, startTime).toEpochMillis(zone)
        model.heal.saveSymptom(
            SymptomRecord(record?.id.orEmpty(), name, start, startDay, severity, endDay?.let { LocalDateTime(it, endTime).toEpochMillis(zone) }, note),
        ).refused
    }
    FormGroup {
        PixelField(name, { name = it.take(HealRules.SYMPTOM_NAME_MAX) }, Modifier.fillMaxWidth(), label = "What", singleLine = true, large = true)
        val recent = HealRules.recentSymptomNames(model.healData)
        if (recent.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            recent.forEach { r -> PixelButton(r, { name = r }, Modifier.weight(1f), Pixel.InkSoft, compact = true) }
        }
    }
    GroupBox {
        FormSetting("Strength", severity?.label.orEmpty(), editing, { editing = it }) {
            Text("How strong, if you want", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Severity.entries.forEach { s ->
                    PixelButton(s.label, { severity = if (severity == s) null else s; editing = null }, Modifier.weight(1f), if (severity == s) ModuleAccent.HEAL.accent else Pixel.InkSoft, compact = true, main = severity == s)
                }
            }
        }
        FormSetting("Started", moment(startDay, startTime), editing, { editing = it }) {
            PixelDateField(startDay, today, ModuleAccent.HEAL.accent, { it?.let { d -> startDay = d } }, presets = PAST, max = today)
            PixelTimeField(startTime, { it?.let { t -> startTime = t } }, ModuleAccent.HEAL.accent, label = "Time")
        }
        FormSetting("Ended", endDay?.let { moment(it, endTime) } ?: "Not set", editing, { editing = it }) {
            PixelDateField(endDay, today, ModuleAccent.HEAL.accent, { endDay = it }, presets = PAST, noneLabel = "Not set", max = today)
            if (endDay != null) PixelTimeField(endTime, { it?.let { t -> endTime = t } }, ModuleAccent.HEAL.accent, label = "Time")
        }
        FormSetting("Note", note, editing, { editing = it }) {
            PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note")
        }
    }
}

@Composable
private fun VisitFields(model: AppModel, record: Appointment?, register: (() -> String?) -> Unit) {
    val today = model.store.today
    var name by remember { mutableStateOf(record?.name.orEmpty()) }
    var day by remember { mutableStateOf(record?.day ?: today) }
    var time by remember { mutableStateOf(record?.time) }
    var place by remember { mutableStateOf(record?.place.orEmpty()) }
    var note by remember { mutableStateOf(record?.note.orEmpty()) }
    register { model.heal.saveAppointment(Appointment(record?.id.orEmpty(), name, day, time, place, note)).refused }
    var editing by remember { mutableStateOf<String?>(null) }
    PixelField(name, { name = it.take(HealRules.SYMPTOM_NAME_MAX) }, Modifier.fillMaxWidth(), label = "What", singleLine = true, large = true)
    GroupBox {
        FormSetting("Date", day.short(), editing, { editing = it }) {
            PixelDateField(day, today, ModuleAccent.HEAL.accent, { it?.let { d -> day = d } })
        }
        FormSetting("Time", time?.let { clockText(it) }.orEmpty(), editing, { editing = it }) {
            PixelTimeField(time, { time = it }, ModuleAccent.HEAL.accent, label = "Time, if you know it")
        }
        FormSetting("Place", place, editing, { editing = it }) {
            PixelField(place, { place = it.take(HealRules.PLACE_MAX) }, Modifier.fillMaxWidth(), label = "Place", singleLine = true)
        }
        FormSetting("Note", note, editing, { editing = it }) {
            PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note")
        }
    }
}

@Composable
private fun NoteFields(model: AppModel, record: HealthNote?, register: (() -> String?) -> Unit) {
    val today = model.store.today
    var day by remember { mutableStateOf(record?.day ?: today) }
    var text by remember { mutableStateOf(record?.text.orEmpty()) }
    register { model.heal.saveHealthNote(HealthNote(record?.id.orEmpty(), day, text)).refused }
    var editing by remember { mutableStateOf<String?>(null) }
    PixelField(text, { text = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note")
    GroupBox {
        FormSetting("Date", day.short(), editing, { editing = it }) {
            PixelDateField(day, today, ModuleAccent.HEAL.accent, { it?.let { d -> day = d } }, presets = PAST, max = today)
        }
    }
}
