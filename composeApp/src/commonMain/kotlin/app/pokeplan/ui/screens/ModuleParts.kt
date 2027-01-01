package app.pokeplan.ui.screens

import app.pokeplan.ui.theme.betweenRows
import app.pokeplan.ui.LocalUiSound
import app.pokeplan.ui.Sfx
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing
import kotlinx.datetime.LocalDate
import app.pokeplan.ui.pokemon.label

@Composable
internal fun Confirm(text: String, confirm: String, keep: String = "Keep it", onConfirm: () -> Unit, onKeep: () -> Unit) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelButton(confirm, onConfirm, Modifier.weight(1f), Pixel.Danger, compact = true)
        PixelButton(keep, onKeep, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }
}

@Composable
internal fun GroupAction(text: String, onClick: () -> Unit) = Box(
    Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).focusRing(DialogueShape).rowTap(null, onClick = onClick), contentAlignment = Alignment.CenterStart,
) { Text(text, style = MaterialTheme.typography.bodyLarge, color = Pixel.Blue) }

@Composable
internal fun Rule(color: Color = Pixel.Border, modifier: Modifier = Modifier) {
    HorizontalDivider(modifier.betweenRows(), color = color)
}

@Composable
internal fun Actions(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
internal fun Modifier.rowTap(onClickLabel: String?, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val ui = LocalUiSound.current
    return clip(PixelShape).focusRing(PixelShape).clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button) { ui(Sfx.CURSOR); onClick() }
}

@Composable
internal fun RecordRow(
    title: String, detail: String = "", warn: Boolean = false, lead: @Composable () -> Unit = {}, trail: @Composable () -> Unit = {},
    onClick: (() -> Unit)? = null, onClickLabel: String? = null,
    trailShare: Float = 0.4f,
) {
    Layout(
        content = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            lead()
            Column(Modifier.weight(1f, fill = false)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = if (warn) Pixel.Warning else Pixel.InkSoft)
            }
        }; Box { trail() } },
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target)
            .let { if (onClick != null) it.rowTap(onClickLabel, onClick = onClick) else it }
            .padding(vertical = Spacing.XS),
    ) { measurables, constraints ->
        val maxW = constraints.maxWidth
        val gap = Spacing.M.roundToPx()
        val t = measurables[1].measure(Constraints(maxWidth = maxW))
        if (t.width <= maxW * trailShare) {
            val c = measurables[0].measure(Constraints(maxWidth = if (t.width == 0) maxW else maxW - gap - t.width))
            val h = maxOf(c.height, t.height, constraints.minHeight)
            layout(maxW, h) { c.placeRelative(0, (h - c.height) / 2); t.placeRelative(maxW - t.width, (h - t.height) / 2) }
        } else {
            val c = measurables[0].measure(Constraints(maxWidth = maxW))
            val between = Spacing.XS.roundToPx()
            layout(maxW, c.height + between + t.height) { c.placeRelative(0, 0); t.placeRelative(maxW - t.width, c.height + between) }
        }
    }
}

@Composable
internal fun <T> ArchivedRecords(
    items: List<T>, shown: Boolean, onToggle: () -> Unit, name: (T) -> String, accent: Color,
    onRestore: (T) -> Unit, still: Boolean, onDelete: (T) -> Unit,
) {
    if (items.isEmpty()) return
    PixelButton(if (shown) "Hide archived" else "Archived (${items.size})", onToggle, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    if (shown) items.forEach { item ->
        androidx.compose.runtime.key(item) {
            SwipeRow({ onDelete(item) }, "Delete ${name(item)}", still) {
                RecordRow(name(item), "Archived", trail = {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton("Restore", { onRestore(item) }, color = accent, compact = true)
                        PixelIconButton("trash", "Delete ${name(item)}", { onDelete(item) }, Pixel.InkSoft)
                    }
                })
            }
        }
    }
}

@Composable
internal fun ModuleTabs(labels: List<String>, selected: Int, accent: Color, onSelect: (Int) -> Unit) {
    Segments(labels, selected, tone = accent, onSelect = onSelect)
}

@Composable
internal fun DateField(label: String, value: LocalDate?, onChange: (LocalDate?) -> Unit, today: LocalDate, accent: Color, optional: Boolean = false, past: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelDateField(
            value, today, accent, onChange,
            presets = if (past) listOf("Today" to 0, "Yesterday" to -1, "A week ago" to -7) else listOf("Today" to 0, "Tomorrow" to 1, "In a week" to 7),
            noneLabel = if (optional) "None" else null, max = if (past) today else null,
        )
    }
}

@Composable
internal fun LabelValueRow(label: String, value: String, soft: Boolean = false, plainValue: Boolean = false, valueColor: Color = Pixel.Ink) {
    Layout(
        content = {
            Text(label, style = if (soft) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge, color = if (soft) Pixel.InkSoft else Pixel.Ink)
            Text(
                value, textAlign = TextAlign.End, color = valueColor,
                style = if (soft) MaterialTheme.typography.bodyMedium else if (plainValue) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleSmall,
            )
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val maxW = constraints.maxWidth
        val gap = Spacing.M.roundToPx()
        val free = Constraints(maxWidth = maxW)
        val l = measurables[0].measure(free)
        val v = measurables[1].measure(free)
        if (l.width + gap + v.width <= maxW) {
            val h = maxOf(l.height, v.height)
            layout(maxW, h) { l.placeRelative(0, (h - l.height) / 2); v.placeRelative(maxW - v.width, (h - v.height) / 2) }
        } else {
            val between = Spacing.XS.roundToPx()
            layout(maxW, l.height + between + v.height) { l.placeRelative(0, 0); v.placeRelative(maxW - v.width, l.height + between) }
        }
    }
}

@Composable
internal fun StatRow(label: String, value: String) = LabelValueRow(label, value, plainValue = true)
