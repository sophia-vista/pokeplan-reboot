package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.ui.screens.ChartEnds
import app.pokeplan.ui.screens.ChartPlot
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormHeadline
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.Headline
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.MenuRows
import app.pokeplan.ui.screens.ModuleTabs
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.screens.PermissionBox
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.TodayBox
import app.pokeplan.ui.screens.chartLine
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.ChoiceRow
import app.pokeplan.ui.theme.CountBadge
import app.pokeplan.ui.theme.ExpBar
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.GroupLine
import app.pokeplan.ui.theme.HoldToConfirm
import app.pokeplan.ui.theme.IconTile
import app.pokeplan.ui.theme.KeyPreview
import app.pokeplan.ui.theme.KeyState
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelSlider
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.RegionHeader
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.StatChip
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.world.BattleBlock
import app.pokeplan.ui.world.BattleHealth
import app.pokeplan.ui.world.BookLine
import app.pokeplan.ui.world.DayBar
import app.pokeplan.ui.world.FactRow
import app.pokeplan.ui.world.GameFoot
import app.pokeplan.ui.world.MoveKey
import app.pokeplan.ui.world.MoveKeys
import app.pokeplan.ui.world.PickKeys
import app.pokeplan.ui.world.Purse
import app.pokeplan.ui.world.SheetHead
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal const val GALLERY_COLUMNS = 6
internal const val GALLERY_COLUMN_DP = 360

private val today = LocalDate(2027, 1, 2)
private val accent: Color @Composable get() = ModuleAccent.PLAN.accent

private val states = listOf(
    "Rest" to KeyPreview(KeyState.Rest), "Hover" to KeyPreview(KeyState.Hovered), "Press" to KeyPreview(KeyState.Pressed),
    "Focus" to KeyPreview(KeyState.Rest, focused = true), "Off" to KeyPreview(KeyState.Disabled), "Load" to KeyPreview(KeyState.Loading),
)

@Composable
internal fun ComponentGallery() = CompositionLocalProvider(LocalUiSound provides {}) {
    Row(Modifier.fillMaxSize().background(Pixel.Paper)) {
        Page("1 Headers, type, colour") { Foundations() }
        Page("2 Keys") { Keys() }
        Page("3 Choices and fields") { Fields() }
        Page("4 Groups and rows") { Groups() }
        Page("5 Forms and feedback") { Feedback() }
        Page("6 Charts and games") { Games() }
    }
}

@Composable
private fun Page(title: String, content: @Composable () -> Unit) {
    Column(Modifier.width(GALLERY_COLUMN_DP.dp).padding(Spacing.Page), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        PixelTitle(title)
        content()
    }
}

@Composable
private fun Sample(name: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(name, style = MaterialTheme.typography.bodyMedium, color = Pixel.Blue)
        content()
    }
}

@Composable
private fun Foundations() {
    Sample("ScreenHeader, a module") {
        ScreenHeader("Plan", onBack = {}, color = ModuleAccent.PLAN.header, mark = { ItemIcon("town-map", size = 32.dp, description = null) }, trailing = { GlyphKey("menu", "Menu", {}) })
    }
    Sample("ScreenHeader, one icon") { ScreenHeader("Pokédex", onBack = {}, trailing = { PixelIconButton("globe", "Regions", {}) }) }
    Sample("ScreenHeader, second line") { ScreenHeader("Water", subtitle = "4 of 8 glasses", onBack = {}, color = ModuleAccent.HEAL.header) }
    Sample("ScreenHeader, a tab") { ScreenHeader("Modules") }
    Sample("RegionHeader, to be replaced") { RegionHeader("Safari Zone", "Gates open, 24 guests", {}, ModuleAccent.WORLD.header, { Purse("1,250", "park money") }) }
    Sample("Headings") {
        PixelTitle("PixelTitle")
        SectionLabel("SectionLabel")
        FormHeadline("FormHeadline")
        SheetHead("SheetHead", "a fact")
        GroupBox("GroupBox title") { Line("Row") }
    }
    val type = MaterialTheme.typography
    Sample("Text styles") {
        listOf<Pair<String, TextStyle>>(
            "headlineLarge" to type.headlineLarge, "titleLarge" to type.titleLarge, "titleSmall" to type.titleSmall,
            "bodyLarge" to type.bodyLarge, "bodyMedium" to type.bodyMedium, "labelMedium" to type.labelMedium,
        ).forEach { (name, style) -> Text("$name ${style.fontSize.value.toInt()}", style = style) }
    }
    Sample("Surfaces and text") {
        Swatches(listOf("Paper" to Pixel.Paper, "Panel" to Pixel.Panel, "Shade" to Pixel.Shade, "Border" to Pixel.Border, "Ink" to Pixel.Ink, "InkSoft" to Pixel.InkSoft))
    }
    Sample("Meaning") {
        Swatches(listOf("Blue" to Pixel.Blue, "Green" to Pixel.Green, "Warning" to Pixel.Warning, "Danger" to Pixel.Danger, "Gold" to Pixel.Gold, "Red" to Pixel.Red))
    }
    Sample("Modules") { Swatches(ModuleAccent.entries.map { it.name.lowercase().replaceFirstChar(Char::uppercase) to it.accent }) }
}

@Composable
private fun Swatches(colors: List<Pair<String, Color>>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        colors.forEach { (name, color) ->
            Column(Modifier.width(72.dp), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Box(Modifier.size(72.dp, 32.dp).background(Pixel.Border).padding(1.dp).background(color))
                Text(name, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun KeyStates(color: Color, main: Boolean = false) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        states.forEach { (label, preview) -> PixelButton(label, {}, color = color, preview = preview, enabled = preview.state != KeyState.Disabled, main = main) }
    }
}

@Composable
private fun Keys() {
    Sample("Main, one on a screen") { KeyStates(Pixel.Blue, main = true) }
    Sample("Quiet, neutral") { KeyStates(Pixel.InkSoft) }
    Sample("Quiet, in colour") { KeyStates(Pixel.Blue) }
    Sample("Danger") { KeyStates(Pixel.Danger) }
    Sample("Main in each module") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            ModuleAccent.entries.forEach { PixelButton(it.name.lowercase().replaceFirstChar(Char::uppercase), {}, color = it.accent, main = true) }
        }
    }
    Sample("A pair: main and quiet") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Add task", {}, Modifier.weight(1f), color = accent, main = true)
            PixelButton("Focus", {}, Modifier.weight(1f), color = Pixel.InkSoft)
        }
    }
    Sample("Compact") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Add", {}, compact = true)
            PixelButton("Off", {}, compact = true, enabled = false)
            PixelButton("Close", {}, color = Pixel.InkSoft, compact = true)
        }
    }
    Sample("Long label") { PixelButton("Send best team with Charizard", {}, Modifier.fillMaxWidth(), maxLines = 2) }
    Sample("Icons alone: PixelIconButton, GlyphKey") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelIconButton("plus", "Add", {})
            PixelIconButton("close", "Close", {})
            PixelIconButton("plus", "Add, off", {}, enabled = false)
            GlyphKey("menu", "Menu", {})
            GlyphKey("chevron-left", "Back", {})
        }
    }
    Sample("TickButton: to do, done, off") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            TickButton("To do", {}, accent)
            TickButton("Done", {}, accent, done = true)
            TickButton("Off", {}, accent, enabled = false)
        }
    }
    Sample("HoldToConfirm") { HoldToConfirm("Hold to erase", {}, Modifier.fillMaxWidth()) }
}

@Composable
private fun Fields() {
    Sample("PageTabs") { PageTabs(listOf("Day", "Week", "Month"), "Week", { it }) {} }
    Sample("ModuleTabs, two rows when long") { ModuleTabs(listOf("Everything", "Appointments", "Birthdays", "Countdowns"), 1, accent) {} }
    Sample("PixelChoice") { PixelChoice(listOf<String?>("Low", "Medium", "High"), "Medium", { it.orEmpty() }, {}, label = "Priority") }
    Sample("TabButton, ChoiceChip") {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            TabButton("Open", false, {})
            TabButton("Done", true, {})
            TabButton("Off", false, {}, enabled = false)
            ChoiceChip("Mon", true, {}, key = accent)
            ChoiceChip("Tue", false, {}, key = accent)
        }
    }
    Sample("PixelDropdown") {
        PixelDropdown(listOf<String?>(null, "Weekly"), null, { it ?: "All" }, {}, Modifier.fillMaxWidth(), label = "Repeats")
        PixelDropdown(listOf<String?>("A"), "A", { "Groceries and household supplies for the month" }, {}, Modifier.fillMaxWidth())
    }
    Sample("ChoiceRow") {
        ChoiceRow(true, {}) { Text("Chosen") }
        ChoiceRow(false, {}) { Text("Not chosen") }
    }
    Sample("PixelSlider") { PixelSlider(0.6f, {}, steps = 9) }
    Sample("PixelField") {
        PixelField("Some text", {}, Modifier.fillMaxWidth(), singleLine = true, label = "Title", helper = "Up to 60 letters")
        PixelField("", {}, Modifier.fillMaxWidth(), singleLine = true, label = "Empty", placeholder = "Add a task")
        PixelField("abc", {}, Modifier.fillMaxWidth(), singleLine = true, label = "Amount", error = "Type a number")
        PixelField("Locked", {}, Modifier.fillMaxWidth(), singleLine = true, label = "Off", enabled = false)
        PixelField("Two lines of a note\nthat wraps", {}, Modifier.fillMaxWidth(), label = "Note", minLines = 3)
    }
    Sample("PixelDateField") { PixelDateField(today, today, accent, {}) }
    Sample("PixelTimeField") { PixelTimeField(LocalTime(9, 0), {}, accent, presets = listOf(LocalTime(9, 0), LocalTime(18, 0))) }
}

@Composable
private fun Line(title: String) = RecordRow(title, onClick = {})

@Composable
private fun Groups() {
    Sample("GroupBox with RecordRow") {
        GroupBox("Accounts", trail = "2", footer = "A line of help under the group.") {
            RecordRow("Wallet", "Cash", lead = { ItemIcon("poke-ball", size = 32.dp, description = null) }, trail = { Text("1,250.00", style = MaterialTheme.typography.bodyLarge) }, onClick = {})
            Rule()
            RecordRow("Water bill", "Due yesterday", warn = true, onClick = {})
            Rule()
            RecordRow("A much longer name that has to wrap to a second line", "And a detail line that is long as well", onClick = {})
        }
    }
    Sample("GroupBox with settings") {
        GroupBox("Look and sound") {
            SettingLine("Theme", "Dark", {})
            SettingLine("Reminder", "", {}, "Add a reminder")
            ToggleRow("Reduce motion", true) {}
            Rule()
            ToggleRow("Sound effects", false, detail = "Off while the phone is silent") {}
        }
    }
    Sample("GroupBox with text and keys, cramped today") {
        GroupBox("About") {
            Text("PokéLife 0.542.0", style = MaterialTheme.typography.bodyLarge)
            Text("A private fan project.", style = MaterialTheme.typography.bodyMedium)
            PixelButton("Credits", {}, Modifier.fillMaxWidth())
        }
    }
    Sample("MenuRows, IconTile, CountBadge") {
        GroupBox { MenuRows(listOf(MenuEntry("a", "town-map", "Tasks", "3 today", badge = 3, tint = ModuleAccent.PLAN.accent), MenuEntry("b", "poke-ball", "Events", tint = ModuleAccent.LINK.accent)), tiles = true) {} }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            IconTile("town-map", ModuleAccent.PLAN.accent)
            CountBadge(3)
            CountBadge(24)
            StatChip("12", { Text("?") })
        }
    }
    Sample("FactRow, in WORLD") {
        GroupBox {
            FactRow("Team 1", "Floor 5 of 12", lead = { ItemIcon("poke-ball", size = 32.dp, description = null) }, chevron = true, onClick = {})
            GroupLine()
            FactRow("Feed", "Fletchling 2/5", value = "1 / 3", action = "Care", onClick = {})
        }
    }
    Sample("ListRow") { ListRow(onClick = {}) { Text("A framed row") } }
    Sample("Accordion, closed and open") {
        Accordion("History", summary = "12 records") { Text("Inside") }
        Accordion("More", startOpen = true, count = 2) { Text("What was folded away", style = MaterialTheme.typography.bodyLarge) }
    }
}

@Composable
private fun Feedback() {
    Sample("TodayBox, the page's one framed box") {
        TodayBox {
            RecordRow("Write the report", "Any time", lead = { TickButton("Finish", {}, accent) })
            RecordRow("Water the plants", "From before", warn = true, lead = { TickButton("Finish", {}, accent) })
        }
    }
    Sample("TextBox") { TextBox { Text("A Pokémon or a question speaks here.", style = MaterialTheme.typography.bodyLarge) } }
    Sample("A form") {
        FormHeadline("Pay the water bill")
        SettingLine("Account", "Wallet", {})
        SettingLine("Repeats", "Every month on the last working day", {})
        FormDisclosure("Additional details", false, {}) {}
        FormSave("Save", {}, accent)
        FormSave("Save", {}, accent, enabled = false)
        FormSave("Save", {}, accent, loading = true)
    }
    Sample("EmptyState") { EmptyState("No tasks yet", icon = "poke-ball", action = "Add task" to {}) }
    Sample("Confirm") { Confirm("Delete this account and its 24 records?", "Delete", onConfirm = {}, onKeep = {}) }
    Sample("Notice") { NoticeTone.entries.forEach { Notice("A ${it.name.lowercase()} notice.", tone = it) } }
    Sample("PermissionBox") { PermissionBox("Reminders need notifications.", false, {}) }
    Sample("Waiting") {
        app.pokeplan.ui.theme.LoadingState("Reading contacts")
        app.pokeplan.ui.theme.SkeletonRows(count = 2)
    }
}

@Composable
private fun Games() {
    Sample("Headline, ChartPlot, ChartEnds") {
        Headline("58.4 kg", "Average this week")
        val ink = accent
        val values = listOf(0.3f, 0.5f, 0.4f, 0.7f, 0.6f, 0.9f, 0.8f)
        ChartPlot("60", "55", values.size, "Weight over seven days", {}, under = { ChartEnds("Mon", "Thu", "Sun") }) {
            val column = size.width / values.size
            chartLine(values.mapIndexed { i, v -> Offset(column * i + column / 2, size.height * (1 - v)) }, ink)
        }
    }
    Sample("PixelBar, ExpBar") {
        PixelBar(0.25f, color = Pixel.Blue)
        PixelBar(0.6f, color = accent)
        PixelBar(1f)
        ExpBar(0.4f, "40 of 100")
    }
    Sample("DayBar") { DayBar(0.4f) }
    Sample("PickKeys") { PickKeys(listOf("Explore", "Gather", "Battle"), "Explore", { it }) {} }
    Sample("MoveKey") {
        val moves = listOf("Flamethrower" to PokemonType.FIRE, "Surf" to PokemonType.WATER, "Thunderbolt" to PokemonType.ELECTRIC, "Solar Beam" to PokemonType.GRASS)
        MoveKeys(moves.size) { i, modifier ->
            MoveKey(moves[i].first, moves[i].second, modifier, uses = "${10 - i}/15", note = if (i == 1) "Good against Fire" else "", picked = i == 0, ready = i != 3, onClick = {})
        }
    }
    Sample("BattleBlock, BattleHealth") { BattleBlock({ BattleHealth("Garchomp", 0.2f, "Lv. 50") }, { BattleHealth("Pikachu", 0.8f, "Lv. 50") }) }
    Sample("SheetHead, BookLine") {
        SheetHead("Today", "Day 12")
        BookLine("Tickets", "+1,250")
        BookLine("Food", "-300")
        BookLine("Total", "+950", total = true)
    }
    Sample("GameFoot") { GameFoot("More", {}) { PixelButton("Open the gates", {}, it, color = ModuleAccent.WORLD.accent, main = true) } }
}
