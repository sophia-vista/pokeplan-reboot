package app.pokeplan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import res.Res
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import kotlin.coroutines.cancellation.CancellationException

internal const val CHANGELOG_VERSIONS = 10

internal data class Release(val version: String, val notes: List<String>)

private val link = Regex("""\[([^\]]*)]\([^)]*\)""")
private val references = Regex("""\s*\((?:part of )?(?:(?:PR )?#\d+|REP-\d+)(?:, (?:#|REP-)\d+)*\)""")
private val phoneNote = Regex("""\s*Not run on a phone\.""")
private val dash = Regex("""\s*[\u2013\u2014]\s*""")

private fun plain(line: String) = line.replace(link, "$1").replace(references, "").replace(dash, ", ").replace(phoneNote, "").replace("`", "")

internal fun releases(markdown: String, limit: Int = CHANGELOG_VERSIONS): List<Release> {
    val found = mutableListOf<Pair<String, MutableList<String>>>()
    var open = false
    for (raw in markdown.lines()) {
        val line = raw.trim()
        val notes = found.lastOrNull()?.second
        when {
            line.startsWith("## ") -> {
                if (found.size == limit) break
                found += line.removePrefix("## ") to mutableListOf()
                open = false
            }
            line.isEmpty() -> open = false
            notes == null -> Unit
            line.startsWith("- ") -> {
                notes += line.removePrefix("- ")
                open = true
            }
            open -> notes[notes.lastIndex] = "${notes.last()} $line"
            else -> {
                notes += line
                open = true
            }
        }
    }
    return found.map { (version, notes) -> Release(version, notes.map(::plain).filter { it.isNotBlank() }) }
}

internal fun headlined(note: String, headline: Color): AnnotatedString = buildAnnotatedString {
    note.split("**").forEachIndexed { i, part -> if (i % 2 == 1) withStyle(SpanStyle(color = headline)) { append(part) } else append(part) }
}

@Composable
private fun Bullet(note: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Box(Modifier.padding(top = Spacing.S).size(Spacing.XS).background(Pixel.Tone))
        Text(headlined(note, Pixel.Ink), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
internal fun ChangelogList() {
    val list by produceState<List<Release>?>(null) {
        value = try {
            releases(Res.readBytes("files/changelog.md").decodeToString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }
    val shown = list ?: return
    Column(Modifier.padding(top = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (shown.isEmpty()) Text("No changes to show.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        shown.forEach { release ->
            Accordion("Version ${release.version}", summary = if (release.notes.size == 1) "1 change" else "${release.notes.size} changes") {
                Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    release.notes.forEach { Bullet(it) }
                }
            }
        }
    }
}
