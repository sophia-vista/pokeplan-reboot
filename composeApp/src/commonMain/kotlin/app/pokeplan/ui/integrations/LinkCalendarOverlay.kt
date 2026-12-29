package app.pokeplan.ui.integrations

import app.pokeplan.app.platform.CalendarOverlay
import androidx.compose.ui.graphics.toArgb
import app.pokeplan.integrations.LinkInPlan
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Place
import app.pokeplan.ui.link.LinkSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.ModuleAccent
import kotlinx.datetime.LocalDate

class LinkCalendarOverlay(private val model: AppModel) : CalendarOverlay {
    private val locked: Boolean get() = Module.LINK.name in model.data.settings.lockedModules

    override fun events(from: LocalDate, to: LocalDate): List<CalendarEvent> {
        val settings = model.integrationData
        if (locked || (!settings.linkDatesInCalendar && !settings.linkFollowUpsInCalendar)) return emptyList()
        val color = ModuleAccent.LINK.accent.toArgb().toLong() and 0xFFFFFFL
        return LinkInPlan.entries(model.linkData, from, to, model.store.today, settings.linkDatesInCalendar, settings.linkFollowUpsInCalendar, color)
    }

    override fun owns(eventId: String): Boolean = LinkInPlan.owns(eventId)

    override fun open(eventId: String) {
        val target = LinkInPlan.target(model.linkData, eventId) ?: return
        jump(model, null) {
            model.open(Place.LINK, focusTab = false)
            if (target.personId != null) {
                model.linkPersonTab = 0
                model.linkPersonId = target.personId
                model.linkSection = LinkSection.PEOPLE
            } else app.pokeplan.ui.link.openReminders(model, dates = !target.followUp)
        }
    }
}
