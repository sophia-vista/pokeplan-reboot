# Decision records: integrations-core

Gradle module `:integrations-core` (REP-102, 29 November 2026), packages `app.pokeplan.integrations` and `app.pokeplan.integrations.huawei`. It depends on kit-core, plan-core, heal-core and link-core and never on app-core. Entries are grouped by source file; a line saying "Documented in" means the owning doc already holds the rule and the entry only points to it.

## Module boundary

### Why a module of its own

The calendar sync, the event enrichment, the LINK-in-PLAN entries, the provider edits, the integration list and the Huawei readers are pure rules over plan, heal and link types. They were in app-core only because that was where the adapters grew; as a module they cannot reach `GameStore` or the save by accident. The saved classes (`EventEnrichment`, `RecordRef` and the rest) are plain data classes, not polymorphic, so moving their package does not change the save.

### EventSources.reconcile takes a list

`EventSources.reconcile` takes `List<EventEnrichment>` instead of `IntegrationData`, because `IntegrationData` belongs to the saved document in app-core and the module must not depend on app-core. `IntegrationData.enrichmentOf` moved to app-core `integrations/PlanPeople.kt`, which passes the list in.

### PlanCalendarSync and PlanPeople stay in app-core

`PlanCalendarSync` and `PlanPeople` read and write through `GameStore` and `SavedDocument`, which live in app-core, so they cannot move without a reverse dependency. They stay there and call the pure rules in this module.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/huawei/HuaweiProbe.kt`

### HuaweiHealth.hideNumbers

`hideNumbers` replaces every digit with `#`: the layout of a Huawei Health capture without its values is the only form that leaves the phone's screen (shared as a sample); the numbers themselves never do.

### HuaweiSeen.sample

The shareable text of a capture hides every digit of what Huawei Health showed (texts, descriptions, titles, notification fields) with `HuaweiHealth.hideNumbers`; only view ids and the probe's own headings keep theirs. There is deliberately no variant with the numbers.

### HuaweiHome page has no times

Huawei Health's own Health page gives no times: sleep is a length and a get-up time, weight has no date, exercise is the day's distance. Each `HuaweiHome` field is null when absent (missing is never zero), and nothing in it becomes a Heal record by itself; the detail pages carry the times.

### HuaweiHome.stress

Only Huawei's own stress number from the summary is kept. The word beside it (such as "Normal") is Huawei's judgement and is deliberately not stored.

### HuaweiProbe.walkLog

No Huawei text goes into the walk log, only card titles and outcomes.

### HuaweiProbe home figures

Today figures are read only from the Health page itself, because rows of an All data list and lines of a detail page are not figures for today.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/huawei/HuaweiRecords.kt`

### Huawei sleep score timestamp

A sleep score read from the Sleep page is stamped with the capture time, or with noon of the night's own morning if the capture is later, so the reading lands on the night's day rather than the day it was captured.

### Huawei exercise history year

On the exercise history page the sticky header (listed last in the capture) names the month and year of the sessions shown above the first group header, so it supplies the year for those sessions.

### HuaweiRecords merge rules

A night with real bed and wake times replaces the night from the Sleep page and the length only reading of the same day. Steps keep the largest count seen for a day, since a day only grows. A heart reading from the Heart page or its All data wins over the Health card reading for the same day.

### Heart rate readings

Heart rate is a range for the day: the lowest and highest bpm, which was the owner decision, each stored as its own reading with the same keys the Health card uses. All data history is stamped at noon of its day (never later than now) and never judged. A history sleep row is a length, not a night with times. The High HR, Low HR and HRV tabs hold single numbers and are not read.

### All data year

A row above any year header takes the latest year in which its date is not in the future. On a Sleep day page a date later than the page day belongs to the year before, and a span that does not end after it starts is dropped.

### Period records

Only period starts and cycle lengths are kept, never flow, symptoms or predictions. The current cycle has a start and no length yet. A finished cycle picks its start year so that the printed length adds up.

### Weight All data

Each reading under a day header is stored at its own date and time. The header average is never used, and a reading without a valid unit or time is left out.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/CalendarEventMapping.kt`

### ProviderEvent

A repeating event carries a duration and no end time because the phone calendar provider requires it. The colour is only ever written to the provider and never read back into PLAN.

### CalendarEventMapping

Only what PLAN keeps as an event syncs with the phone calendar. Companion, people and rewards never leave PokéLife. Anything the provider holds that PLAN cannot show (a count, a weekday set, a bad span) reads back as null, and the sync then leaves both sides as they are (REP-303; before, it wrote PLAN's version over it). A rule that only names the start day (`BYDAY=TH` on a Thursday, as Google writes it) is the plain repeat. Weekdays are compared in the event's own zone; a rule by date is only read when the date is the same here. Colour is left out of the sameness fingerprint because it only goes one way.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/DayAgenda.kt`

### AgendaEntry

A day agenda line, on Home and in the PLAN calendar, carries only a title and a time. It never carries an amount, a note or journal text. The ordering is pure so that Home and the calendar overlays cannot disagree.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/EventEnrichment.kt`

### EventEnrichment

What the player keeps privately about a calendar event lives in the integrations document, never in PLAN events or the phone calendar, so a provider refresh, an edit in Google Calendar or a sync pass cannot touch it. It holds opaque ids only. When the source event disappears nothing here is deleted, and the last seen look is kept so the note can still say what it was about.

### RecordRef

Other modules see only limited facts about a linked record. A CARE journal entry shows its label and date, never text or mood. A MINT bill is kept as an id only, with name and due day read while MINT is unlocked and never an amount. A HEAL activity shows only the word Activity and its day.

### Missing source events

An enrichment is marked missing only when it was last seen inside the range just read, its calendar was read, the event was not loaded and the provider confirms it is gone. A null answer means it cannot be told, so nothing is marked. An event moved to another day is therefore never taken for a deleted one.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/LinkInPlan.kt`

### LinkInPlan

LINK dates and follow ups appear in the PLAN calendar as read only entries. Nothing is written back to LINK or the phone calendar, and they never pay or reach a reminder, the launcher or a widget.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/OnThisDay.kt`

### Dated

A title on "On this day" or a person timeline is only what the owning module lets another screen show, so a journal entry reads "Journal entry" and never its text. February 29 matches only itself.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/ProviderEdit.kt`

### ProviderEdit

Editing an event PLAN does not hold writes back only the fields the panel shows. The repeat rule, skipped days and colour stay exactly as the provider has them, so a rule PLAN cannot express survives an edit. A whole series edit keeps the series start day.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/RecordLinks.kt`

### RecordLink

A link between two records stores opaque ids only and copies nothing from either record. The pair is stored in a fixed order so both ends read the same link.

### Links.prune

A module missing from the map cannot be read right now (locked, keyless or still opening), so its links are kept. A locked store reads as empty, and pruning against it would delete every link into it.

### LinkTargets

The link layer sees a module only through whether it can be read and its listed records. A locked or off module shows a generic name, a label is only what the source gave (never an amount or journal text), and an archived record keeps its links but is not offered for new ones.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/huawei/HuaweiControls.kt`

### HuaweiControls

The controls report is a debug aid that names ids, classes and card words only, with digits hidden before anything can be shared.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/huawei/HuaweiSources.kt`

### HuaweiOutcome

A read reports four answers that must stay distinct (read, unsupported, cannot open, no record model) so the owner can tell which metrics were read and which are simply not supported.

### HuaweiSource

The capability table is the single place a page status lives, so the walk opens an unreadable page at most once instead of spending its budget retrying. The blocked flag is a fact proven on the owner phone about a page that will not open, not a statement about what HEAL could extract. Reasons shown are never Huawei text.

### HuaweiSources.report

A record found on two pages counts once, on the first table row that found it. A page the player browsed to by hand that gave records counts as read. A visit to a page class HEAL does not read is unsupported even if other captures gave that card records.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/huawei/HuaweiWalk.kt`

### HuaweiWalk

The walk is one pass down the Health page, opening each card as it comes into view. The card order and set were chosen by the owner: every card is opened, but never Health Clovers or Activity rings, and Cycle Calendar Period records are opened and captured but never changed. The new only read and the all read open the same pages in the same order and differ only in the shortcuts for already saved data.

### HuaweiWalk four dots menu

The menu button is found only by its description "More items". The icon beside it is Share or Stats and must never be tapped, so no id is used.

### HuaweiSeen skipping

An All data list gets a day row the day after, so a newest saved row of yesterday means there is nothing new until tomorrow. The newest saved steps day may be a partial count from the Health page, so only the day before it is known to be whole.

## `integrations-core/src/commonMain/kotlin/app/pokeplan/integrations/CalendarSync.kt`

### CalendarSync.run

A removed calendar reads as empty. Sync does nothing then, so it is never taken as the player deleting every event.

### Changed occurrences of a linked series

The provider keeps one changed or removed occurrence as its own row and leaves the series as it was. The sync counts that occurrence's original day as skipped in PLAN, so the calendar's row is the only one shown. An unreadable list stops the sync, so skipped days are not dropped by mistake. Whole-day skipped days are written as plain dates, the RFC 5545 form for a whole-day series.

### An edit writes only what changed

`CalendarEventMapping.patch` compares PLAN's event with what the calendar's row reads as, and writes only the fields that differ. PLAN ends an event at midnight, holds 4,000 characters and starts at 15 minutes, so writing the whole event back cut the player's real one (REP-303). Moving such an event keeps its real length; if it then fits in the day, PLAN shows all of it. A length chosen in PLAN is written.

### A link keeps the zone it was made in

PLAN's times have no zone. A linked event is read and written in the zone its link was made in, so flying somewhere changes neither side. A link from before REP-303 takes the zone of its first run.

### Monthly on the 31st

PLAN's monthly repeat falls on the last day of a shorter month; `FREQ=MONTHLY` skips that month. From the 31st it is written as `BYMONTHDAY=-1`. The 29th and 30th have no rule that Android expands correctly, so the calendar leaves out February for those. A rule already in the calendar is not rewritten.

### New events per run

A run sends and brings in at most 500 new events each way and the next one goes on, so a large calendar has no upper limit.
