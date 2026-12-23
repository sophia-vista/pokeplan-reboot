package app.pokeplan.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

internal data class HelpItem(val question: String, val answer: String)

internal data class HelpTopic(val title: String, val items: List<HelpItem>)

internal val helpTopics = listOf(
    HelpTopic(
        "The basics",
        listOf(
            HelpItem("What is PokéLife?", "A Pokémon world for real life. What you really do helps your Pokémon grow, and new ones join you."),
            HelpItem("What are the modules?", "Plan, Care, Heal, Mint, Base and Link each look after a part of your life, with their own region and Pokémon team. World is for expeditions. Gear holds phone tools, behind the Gear key on Modules."),
            HelpItem("Can I hide a module?", "Yes, any of them, as long as one stays on: Me, then Look, sound and time, then Modules I use. Records stay."),
            HelpItem("What is the buddy?", "One Pokémon that stays with you on Home and in its widget. Pet it or feed it a berry and it gets friendlier. It also helps a little with your rewards."),
            HelpItem("How do I rank up?", "Rewards for real things add trainer points. New ranks open more, such as evolution, held items, quests and Guardians."),
        ),
    ),
    HelpTopic(
        "Pokémon and rewards",
        listOf(
            HelpItem("Where do new Pokémon come from?", "Each module brings Pokémon from its region through what you do there. Examples: Plan hatches eggs, Care has the Honey Tree, Heal the Poké Radar, Mint Gimmighoul coins, Base the Secret Base and Link Pokémon Snap. World and quests bring others."),
            HelpItem("Does logging real life pay?", "Many things you do or log in a module earn rewards, such as candies, Poké and trainer points. You can turn them off per module in Me, then Look, sound and time, then Pokémon rewards."),
            HelpItem("What are Exp. Candies and Super Candies?", "Exp. Candies level a Pokémon up; higher levels need more. A Super Candy evolves it once it is ready, such as Charmander at level 16. Some need a stone, a happy buddy or a time of day instead."),
            HelpItem("Where do new Pokémon go?", "Into the module's party until it has six, then to the PC boxes. Use Sort and filters in the PC to find one."),
            HelpItem("How do I keep a Pokémon safe?", "Star it in its details. A starred Pokémon cannot be transferred by mistake."),
            HelpItem("What is a shiny?", "A rare colour variant. It plays like any other Pokémon; the Pokédex has a Shiny tab for the ones you have."),
            HelpItem("What are Guardians and quests?", "Legendary and mythical Pokémon are not found in eggs. Many have a quest, and some are found in World. One you have can sit in a Guardian slot for a bigger bonus."),
        ),
    ),
    HelpTopic(
        "Plan",
        listOf(
            HelpItem("What is Plan?", "Tasks and lists, events, notes and a focus timer."),
            HelpItem("How do I hatch an egg?", "Start a focus session from Modules, Plan, Focus, and stay in the app until it ends. A longer session gives better odds of a rarer egg. Finished tasks also fill a meter that brings a Task Egg."),
            HelpItem("What happens if I leave the app?", "You have 10 seconds to come back. After that the egg is lost, though 5 minutes or more done still earns candy. For times you must leave, pause first. You get two pauses a day."),
            HelpItem("What is Deep Focus?", "The phone has to stay still while the timer runs. Picking it up or moving it ends the session. In return the egg odds go up one step."),
            HelpItem("What do the ranks E to A mean?", "How hard you find the task. You choose it. A harder rank pays more. Urgency comes from the date, not the rank."),
            HelpItem("Why did my task not pay?", "Each task pays once, so one you reopen and finish again pays nothing the second time. A repeating task pays from the day it is planned for, not before."),
            HelpItem("Can I undo a task?", "For 10 seconds after you finish it. After that the reward is paid and it is final. A task finished from a widget is paid the next time you open the app."),
            HelpItem("How do I plan my day by the hour?", "Open Plan, Events, then Day. Tap a task waiting to be planned and then an hour, or hold it and drag it there. Drag it to move it, or its lower edge to change how long it takes. Times snap to 15 minutes. Week shows your days side by side."),
            HelpItem("Can I add events that aren't tasks?", "Yes: Add an event on Plan, Events. Give it a name, day and time. Events can't be ticked off. A timed one with a Pokémon companion gives that Pokémon a little experience."),
            HelpItem("Do my phone's calendars show in my plan?", "In Plan, Settings, choose which calendars show on Plan, Events. PokéLife only reads them. With Calendar sync on, events you make in Plan can be copied to one calendar you pick."),
            HelpItem("How do task reminders work?", "On a task with a day, pick up to three reminder times. They count from its planned time or deadline, or 9:00 on its day. They wait during quiet hours, a focus session and rest days. The notification offers Done, 10 min and 1 hour."),
        ),
    ),
    HelpTopic(
        "Care",
        listOf(
            HelpItem("What is Care?", "Routines, calm breaks, a diary card, skills and a journal. It is a reminder, not therapy."),
            HelpItem("What does Care pay?", "Routines, calm breaks and skills earn candy and friendship. Diary cards and journal entries earn a small reward, whatever you write."),
        ),
    ),
    HelpTopic(
        "Heal",
        listOf(
            HelpItem("What is Heal?", "Water, activity, sleep, body measures, medicines and health records, with goals you set."),
            HelpItem("What does Heal pay?", "Activities of 10 minutes or more, your first drink of the day, steps and many records earn rewards."),
        ),
    ),
    HelpTopic(
        "Mint",
        listOf(
            HelpItem("What is Mint?", "Accounts, records, budgets, savings targets, bills and statements. You can type records or import them."),
            HelpItem("Why can't I change a bill's schedule?", "Once a payment is recorded for a bill, when it first falls due, how often it repeats and its days are fixed. To change them, pause the bill and add a new one with the schedule you want."),
        ),
    ),
    HelpTopic(
        "Base",
        listOf(
            HelpItem("What is Base?", "Chores, upkeep, supplies, shopping, belongings, warranties and recipes. Finished chores and upkeep also build your house."),
        ),
    ),
    HelpTopic(
        "Link",
        listOf(
            HelpItem("What is Link?", "A private place for people, important dates, to dos and memories."),
        ),
    ),
    HelpTopic(
        "World",
        listOf(
            HelpItem("What is the World for?", "Send a team to explore dungeons: pick a place on the Map, then Pick team. A dungeon you clear becomes a gathering site where the team can collect items."),
        ),
    ),
    HelpTopic(
        "Widgets, sound and your data",
        listOf(
            HelpItem("Which widgets are there?", "Today lists tasks, routines and chores with ticks. There are also widgets for your buddy, focus, Care, mood, chores, a countdown, dates, Mint and World."),
            HelpItem("The widget did not update.", "Open the app once; it brings the widgets up to date. If a widget still looks stale, remove it and add it again."),
            HelpItem("How do I turn sound, vibration or animations off?", "Me, then Look, sound and time. Turn the sound sliders down, switch Vibration off or switch Reduce motion on."),
            HelpItem("Is my progress saved?", "Yes, on this phone, with a backup once a day. In Me, then Backups, you can save a copy as a file or keep a copy off this phone, such as in a folder a cloud app syncs."),
            HelpItem("Is anything sent away?", "There is no PokéLife account or server. If you set up an AI reader with your own key, what you give it to read is sent to Anthropic."),
            HelpItem("How do I export or delete my data?", "Me, then Backups. Under More, Export one module saves a module's records, and Erase data removes a module's records or everything on this phone."),
        ),
    ),
)

@Composable
internal fun HelpView() {
    helpTopics.forEach { topic ->
        SectionLabel(topic.title)
        TextBox {
            Column {
                topic.items.forEachIndexed { i, item ->
                    if (i > 0) HorizontalDivider(color = Pixel.Border)
                    HelpRow(item)
                }
            }
        }
    }
}

@Composable
private fun HelpRow(item: HelpItem) {
    var open by remember(item.question) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }
            .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
            .padding(vertical = Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.question, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(if (open) "−" else "+", style = MaterialTheme.typography.titleMedium, color = Pixel.InkSoft, modifier = Modifier.padding(start = Spacing.S))
        }
        if (open) Text(item.answer, style = MaterialTheme.typography.bodyMedium)
    }
}
