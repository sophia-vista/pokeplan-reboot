package app.pokeplan.integrations

import app.pokeplan.plan.EventRepeat
import app.pokeplan.plan.PlanEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarSyncTest {
    private val zone = TimeZone.of("Asia/Manila")
    private val today = LocalDate(2026, 11, 24)

    private fun timed(id: String = "e1", title: String = "Choir", day: LocalDate = LocalDate(2026, 11, 26), at: LocalTime = LocalTime(9, 30), minutes: Int = 90) =
        PlanEvent(id, title, day, at, minutes)

    private fun roundTrip(e: PlanEvent) = CalendarEventMapping.fromProvider(CalendarEventMapping.toProvider(e, zone), zone, e.id)

    @Test
    fun aTimedEventSurvivesTheTripToTheProviderAndBack() {
        val e = timed()
        assertEquals(CalendarEventMapping.fingerprint(e), CalendarEventMapping.fingerprint(assertNotNull(roundTrip(e))))
        val p = CalendarEventMapping.toProvider(e, zone)
        assertEquals(p.startMillis + 90 * 60_000L, p.endMillis)
        assertNull(p.rrule)
    }

    @Test
    fun anAllDayEventKeepsItsDaysAndUsesUtcMidnightsWithAnExclusiveEnd() {
        val e = PlanEvent("e1", "Retreat", LocalDate(2026, 12, 1), LocalTime(0, 0), allDay = true, lastDay = LocalDate(2026, 12, 3))
        val p = CalendarEventMapping.toProvider(e, zone)
        assertEquals("UTC", p.timezone)
        assertEquals(3 * 86_400_000L, p.endMillis!! - p.startMillis, "three days, end exclusive")
        val back = assertNotNull(roundTrip(e))
        assertEquals(LocalDate(2026, 12, 3), back.endDay)
        assertEquals(CalendarEventMapping.fingerprint(e), CalendarEventMapping.fingerprint(back))
    }

    @Test
    fun everyRepeatWithItsEndAndSkippedDaysRoundTripsAndUsesADurationNotAnEnd() {
        EventRepeat.entries.forEach { r ->
            val e = timed().copy(repeat = r, until = LocalDate(2027, 3, 1), skipped = setOf(LocalDate(2026, 12, 3)))
            val p = CalendarEventMapping.toProvider(e, zone)
            assertNull(p.endMillis, "a repeating event carries a duration")
            assertEquals("PT1H30M", p.duration)
            val back = assertNotNull(roundTrip(e), r.name)
            assertEquals(CalendarEventMapping.fingerprint(e), CalendarEventMapping.fingerprint(back), r.name)
        }
        val allDay = PlanEvent("a", "Rent", LocalDate(2026, 12, 1), LocalTime(0, 0), allDay = true, repeat = EventRepeat.MONTHLY, skipped = setOf(LocalDate(2027, 1, 1)))
        assertEquals(CalendarEventMapping.fingerprint(allDay), CalendarEventMapping.fingerprint(assertNotNull(roundTrip(allDay))))
        assertEquals("P1D", CalendarEventMapping.toProvider(allDay, zone).duration)
    }

    @Test
    fun aRuleOrSpanPlanCannotShowIsNotUnderstoodAndColourIsOnlyWritten() {
        val base = CalendarEventMapping.toProvider(timed(), zone)
        listOf("FREQ=DAILY;COUNT=5", "FREQ=WEEKLY;BYDAY=MO,WE", "FREQ=MONTHLY;BYSETPOS=2", "FREQ=DAILY;INTERVAL=3").forEach {
            assertNull(CalendarEventMapping.fromProvider(base.copy(endMillis = null, duration = "PT1H", rrule = it), zone), it)
        }
        assertNull(CalendarEventMapping.fromProvider(base.copy(endMillis = base.startMillis), zone), "no length")
        val coloured = timed().copy(color = 0x2D9CDB)
        assertEquals(0xFF2D9CDB.toInt(), CalendarEventMapping.toProvider(coloured, zone).color)
        assertEquals(CalendarEventMapping.fingerprint(coloured), CalendarEventMapping.fingerprint(timed()), "colour is not part of what the sync compares")
    }

    /** A provider in memory: ids start at 100, and a row the player or Google edits is changed straight in [rows]. */
    private class FakeWriter : CalendarWriter {
        val rows = mutableMapOf<Long, ProviderRow>()
        var next = 100L
        var unreadable = false
        var failWrites = false
        val deleted = mutableListOf<Long>()
        var removed = false
        override fun writableCalendars() = if (removed) emptyList() else listOf(TargetCalendar(7, "PokéLife", "me@example.com"))
        override fun read(calendarId: Long, ids: Set<Long>): Map<Long, ProviderRow>? = if (unreadable) null else rows.filterKeys { it in ids }
        override fun insert(calendarId: Long, event: ProviderEvent): Long? = if (failWrites) null else (next++).also { rows[it] = ProviderRow(it, false, event) }
        override fun update(id: Long, event: ProviderEvent): Boolean { if (failWrites) return false; rows[id] = ProviderRow(id, false, event); return true }
        override fun delete(id: Long): Boolean { if (failWrites) return false; rows.remove(id); deleted += id; return true }
        /** Rows the player made in the calendar itself (not by PokéLife): they live in [rows] like any other, and are offered for import. */
        val madeThere = mutableSetOf<Long>()
        fun made(id: Long, row: ProviderRow) { rows[id] = row; madeThere += id }
        override fun importable(calendarId: Long): List<ProviderRow> = madeThere.mapNotNull { rows[it] }
        val changed = mutableMapOf<Long, Set<Long>>()
        var occurrencesUnreadable = false
        override fun changedOccurrences(calendarId: Long, seriesIds: Set<Long>): Map<Long, Set<Long>>? =
            if (occurrencesUnreadable) null else changed.filterKeys { it in seriesIds }
    }

    private fun on() = CalendarSyncState(enabled = true, calendarId = 7, calendarName = "PokéLife")
    private var ids = 0
    private fun run(events: List<PlanEvent>, state: CalendarSyncState, w: FakeWriter) = assertNotNull(CalendarSync.run(events, state, w, zone, today) { "new-${ids++}" })
    private fun CalendarSyncState.after(o: SyncOutcome) = copy(links = o.links)

    @Test
    fun aWholeDaySeriesWritesSkippedAndEndDaysAsDatesAndReadsThemWithAZonePrefix() {
        val e = PlanEvent(
            "a", "Rent", LocalDate(2026, 12, 1), LocalTime(0, 0), allDay = true, repeat = EventRepeat.MONTHLY,
            until = LocalDate(2027, 6, 1), skipped = setOf(LocalDate(2027, 2, 1), LocalDate(2027, 1, 1)),
        )
        val p = CalendarEventMapping.toProvider(e, zone)
        assertEquals("20270101,20270201", p.exdate)
        assertEquals("FREQ=MONTHLY;UNTIL=20270601", p.rrule)
        listOf("UTC;20270101,20270201", "20270101T000000Z,20270201T000000Z", "20270101,20270201").forEach {
            assertEquals(e.skipped, assertNotNull(CalendarEventMapping.fromProvider(p.copy(exdate = it), zone, "a")).skipped, it)
        }
    }

    @Test
    fun aChangedOccurrenceOfAnImportedSeriesLeavesThatDayToTheCalendar() {
        val w = FakeWriter()
        var state = on()
        val theirs = timed("x", day = LocalDate(2026, 12, 3)).copy(repeat = EventRepeat.WEEKLY)
        w.made(900, ProviderRow(900, false, CalendarEventMapping.toProvider(theirs, zone)))
        val first = run(emptyList(), state, w)
        val here = (first.changes.single() as LocalChange.Add).event
        state = state.after(first)

        val original = LocalDateTime(LocalDate(2026, 12, 10), theirs.start).toInstant(zone).toEpochMilliseconds()
        w.changed[900] = setOf(original)
        val got = run(listOf(here), state, w)
        val replaced = got.changes.single() as LocalChange.Replace
        assertEquals(setOf(LocalDate(2026, 12, 10)), replaced.new.skipped)
        assertEquals(0, got.pushed + got.created)
        state = state.after(got)
        assertTrue(run(listOf(replaced.new), state, w).quiet)

        w.changed.clear()
        assertEquals(emptySet(), (run(listOf(replaced.new), state, w).changes.single() as LocalChange.Replace).new.skipped)
    }

    @Test
    fun aWholeDayOccurrenceIsNamedByItsUtcDayAndAnUnreadableListStopsTheSync() {
        val w = FakeWriter()
        var state = on()
        val e = PlanEvent("a", "Rent", LocalDate(2026, 12, 1), LocalTime(0, 0), allDay = true, repeat = EventRepeat.MONTHLY)
        val west = TimeZone.of("America/New_York")
        state = state.after(assertNotNull(CalendarSync.run(listOf(e), state, w, west, today)))
        val id = state.links.single().providerId
        w.changed[id] = setOf(LocalDate(2027, 1, 1).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
        val got = assertNotNull(CalendarSync.run(listOf(e), state, w, west, today))
        assertEquals(setOf(LocalDate(2027, 1, 1)), (got.changes.single() as LocalChange.Replace).new.skipped)
        w.occurrencesUnreadable = true
        assertNull(CalendarSync.run(listOf(e), state, w, west, today))
    }

    @Test
    fun theFirstRunSendsRecentEventsAndAnOldOneStaysHome() {
        val w = FakeWriter()
        val old = timed("old", day = LocalDate(2026, 9, 1))
        val oldRepeating = timed("rep", day = LocalDate(2026, 1, 5)).copy(repeat = EventRepeat.WEEKLY)
        val o = run(listOf(timed(), old, oldRepeating), on(), w)
        assertEquals(setOf("e1", "rep"), o.links.map { it.eventId }.toSet(), "an unfinished series goes, a finished old event does not")
        assertEquals(2, o.created)
        assertEquals(2, w.rows.size)
        assertTrue(o.changes.isEmpty())
    }

    @Test
    fun aChangeOnOneSideGoesToTheOtherAndASecondRunIsQuiet() {
        val w = FakeWriter()
        var state = on()
        val e = timed()
        state = state.after(run(listOf(e), state, w))
        val id = state.links.single().providerId
        // edited here
        val moved = e.copy(title = "Choir practice", start = LocalTime(18, 0))
        val pushed = run(listOf(moved), state, w)
        assertEquals(1, pushed.pushed)
        assertEquals("Choir practice", w.rows.getValue(id).event.title)
        state = state.after(pushed)
        assertTrue(run(listOf(moved), state, w).quiet)
        // edited in Google
        w.rows[id] = ProviderRow(id, false, CalendarEventMapping.toProvider(moved.copy(day = LocalDate(2026, 11, 27)), zone))
        val got = run(listOf(moved), state, w)
        val change = got.changes.single() as LocalChange.Replace
        assertEquals(LocalDate(2026, 11, 27), change.new.day)
        assertEquals(moved.companionId, change.new.companionId, "what is PokéLife's own is kept")
        assertTrue(!change.overwroteLocalEdit)
    }

    @Test
    fun changedOnBothSidesTheCalendarWinsAndTheOverwriteIsFlagged() {
        val w = FakeWriter()
        var state = on()
        val e = timed()
        state = state.after(run(listOf(e), state, w))
        val id = state.links.single().providerId
        w.rows[id] = ProviderRow(id, false, CalendarEventMapping.toProvider(e.copy(title = "From Google"), zone))
        val o = run(listOf(e.copy(title = "From here")), state, w)
        val c = o.changes.single() as LocalChange.Replace
        assertEquals("From Google", c.new.title)
        assertTrue(c.overwroteLocalEdit)
        assertEquals(0, o.pushed)
    }

    @Test
    fun aDeleteOnOneSideIsADeleteOnTheOtherAndAnEditedOneIsKept() {
        val w = FakeWriter()
        var state = on()
        val e = timed()
        state = state.after(run(listOf(e), state, w))
        val id = state.links.single().providerId
        // deleted here
        val gone = run(emptyList(), state, w)
        assertEquals(1, gone.removedInCalendar)
        assertTrue(id in w.deleted && gone.links.isEmpty())
        // deleted in Google, untouched here
        w.rows.clear()
        val w2 = FakeWriter()
        state = on().after(run(listOf(e), on(), w2))
        w2.rows.clear()
        val o = run(listOf(e), state, w2)
        assertEquals(listOf<LocalChange>(LocalChange.Remove(e)), o.changes)
        assertTrue(o.links.isEmpty())
        // deleted in Google but edited here since: kept and written again
        val w3 = FakeWriter()
        state = on().after(run(listOf(e), on(), w3))
        w3.rows.clear()
        val kept = run(listOf(e.copy(title = "Still here")), state, w3)
        assertTrue(kept.changes.isEmpty() && kept.created == 1)
        assertEquals("Still here", w3.rows.values.single().event.title)
        // marked deleted by the provider counts as deleted
        val w4 = FakeWriter()
        state = on().after(run(listOf(e), on(), w4))
        val pid = state.links.single().providerId
        w4.rows[pid] = w4.rows.getValue(pid).copy(deleted = true)
        assertEquals(1, run(listOf(e), state, w4).changes.size)
    }

    @Test
    fun aRowPlanCannotShowIsLeftAloneOnBothSides() {
        val w = FakeWriter()
        var state = on()
        val e = timed()
        state = state.after(run(listOf(e), state, w))
        val id = state.links.single().providerId
        val odd = w.rows.getValue(id).event.copy(endMillis = null, duration = "PT1H", rrule = "FREQ=DAILY;COUNT=3")
        w.rows[id] = ProviderRow(id, false, odd)
        val o = run(listOf(e), state, w)
        assertEquals(1, o.unreadable)
        assertTrue(o.changes.isEmpty() && o.pushed == 0)
        state = state.after(o)
        assertEquals(1, run(listOf(e.copy(title = "Edited here")), state, w).unreadable)
        assertEquals(odd, w.rows.getValue(id).event, "the calendar's own repeat is never replaced")
    }

    @Test
    fun anUnreadableCalendarChangesNothingAndAFailedWriteIsRetriedNotLost() {
        val w = FakeWriter()
        w.unreadable = true
        assertNull(CalendarSync.run(listOf(timed()), on(), w, zone, today))
        val bad = FakeWriter().also { it.failWrites = true }
        val o = run(listOf(timed()), on(), bad)
        assertEquals(1, o.failed)
        assertTrue(o.links.isEmpty(), "not linked, so the next run tries again")
    }

    @Test
    fun onlyEventsPokeLifeMadeAreEverTouchedAndNothingIsImported() {
        val w = FakeWriter()
        w.rows[999] = ProviderRow(999, false, CalendarEventMapping.toProvider(timed("x", "Dentist"), zone))
        val o = run(listOf(timed()), on(), w)
        assertEquals(2, w.rows.size, "someone else's event stays, and ours was added")
        assertTrue(w.deleted.isEmpty() && o.changes.isEmpty(), "the other event is not imported or removed")
    }

    private fun theirs(w: FakeWriter, id: Long, e: PlanEvent) { w.made(id, ProviderRow(id, false, CalendarEventMapping.toProvider(e, zone))) }

    @Test
    fun eventsMadeInTheCalendarComeInAsPlanEventsAndSyncBothWaysFromThen() {
        val w = FakeWriter()
        theirs(w, 800, timed("g", "Dentist", LocalDate(2026, 11, 30), LocalTime(14, 0), 45))
        theirs(w, 801, PlanEvent("g2", "Retreat", LocalDate(2026, 12, 4), LocalTime(0, 0), allDay = true, lastDay = LocalDate(2026, 12, 6)))
        val o = run(emptyList(), on(), w)
        val added = o.changes.filterIsInstance<LocalChange.Add>().map { it.event }
        assertEquals(setOf("Dentist", "Retreat"), added.map { it.title }.toSet())
        assertEquals(2, o.imported)
        assertTrue(added.all { it.companionId == null && it.id.startsWith("new-") }, "no companion, so nothing pays")
        assertEquals(setOf(800L, 801L), o.links.map { it.providerId }.toSet())
        // next pass with those events here and linked: nothing to do, and no second copy
        val state = on().after(o)
        val again = run(added, state, w)
        assertTrue(again.quiet && again.imported == 0, "linked rows are not imported twice")
        // and an edit here now goes back to the calendar
        val moved = added.first { it.title == "Dentist" }.copy(day = LocalDate(2026, 12, 1))
        assertEquals(1, run(listOf(moved, added.first { it.title == "Retreat" }), state, w).pushed)
    }

    @Test
    fun theSameEventOnBothSidesIsLinkedNotCopiedAndNothingIsSentTwice() {
        val w = FakeWriter()
        val mine = timed("e1", "Choir", LocalDate(2026, 11, 26), LocalTime(9, 0), 60)
        theirs(w, 800, mine)
        val o = run(listOf(mine), on(), w)
        assertEquals(1, o.matched)
        assertEquals(0, o.imported + o.created)
        assertTrue(o.changes.isEmpty() && w.rows.size == 1, "no import and no second row written")
        assertEquals(listOf(SyncLink("e1", 800, CalendarEventMapping.fingerprint(mine), zone.id)), o.links)
    }

    @Test
    fun whatPlanCannotShowOrIsOldOrOffStaysInTheCalendar() {
        val w = FakeWriter()
        theirs(w, 800, timed("old", "Last quarter", LocalDate(2026, 8, 1)))
        w.made(801, ProviderRow(801, false, CalendarEventMapping.toProvider(timed(), zone).copy(endMillis = null, duration = "PT1H", rrule = "FREQ=DAILY;COUNT=4")))
        w.made(802, ProviderRow(802, true, CalendarEventMapping.toProvider(timed("d", "Deleted one"), zone)))
        theirs(w, 803, timed("ok", "Kept", LocalDate(2026, 11, 29)))
        val o = run(emptyList(), on(), w)
        assertEquals(listOf("Kept"), o.changes.filterIsInstance<LocalChange.Add>().map { it.event.title }, "a finished old one, a COUNT rule and a deleted row are left alone")
        val off = run(emptyList(), on().copy(importNew = false), w)
        assertTrue(off.changes.isEmpty() && off.imported == 0, "the switch turns it off")
    }

    @Test
    fun anImportedEventThatDidNotLandIsNeverReadAsDeletedHere() {
        val w = FakeWriter()
        theirs(w, 800, timed("g", "Dentist", LocalDate(2026, 11, 30)))
        val o = run(emptyList(), on(), w)
        // had the add been lost, the link must not survive: the next pass would delete the calendar's event
        val orphan = on().after(o)
        val next = run(emptyList(), orphan, w)
        assertEquals(1, next.removedInCalendar, "this is what an orphaned link would do")
        assertTrue(800L in w.deleted)
    }

    @Test
    fun aRemovedCalendarSyncsNothingAndRemovesNothing() {
        val w = FakeWriter()
        val e = timed()
        val state = on().after(run(listOf(e), on(), w))
        w.rows.clear()
        w.removed = true
        assertNull(CalendarSync.run(listOf(e), state, w, zone, today))
        assertTrue(w.deleted.isEmpty() && w.rows.isEmpty())
    }

    private fun millis(day: LocalDate, hour: Int, minute: Int = 0, at: TimeZone = zone) = LocalDateTime(day, LocalTime(hour, minute)).toInstant(at).toEpochMilliseconds()

    private fun imported(w: FakeWriter, id: Long, event: ProviderEvent, at: TimeZone = zone): Pair<PlanEvent, CalendarSyncState> {
        w.made(id, ProviderRow(id, false, event))
        val o = assertNotNull(CalendarSync.run(emptyList(), on(), w, at, today) { "new-${ids++}" })
        return (o.changes.single() as LocalChange.Add).event to on().after(o)
    }

    private val night = LocalDate(2026, 11, 28)
    private fun party() = ProviderEvent("Party", false, millis(night, 22), millis(night, 22) + 3 * 3_600_000L, null, "Asia/Manila", null, null)

    @Test
    fun anEventPastMidnightKeepsItsRealEndWhenSomethingElseIsEdited() {
        val w = FakeWriter()
        val (here, state) = imported(w, 900, party())
        assertEquals(120, here.minutes, "PLAN shows it up to midnight")
        val o = run(listOf(here.copy(title = "Kim's party", description = "Bring cake")), state, w)
        assertEquals(1, o.pushed)
        assertEquals(party().copy(title = "Kim's party", description = "Bring cake"), w.rows.getValue(900).event)
        assertTrue(o.changes.isEmpty())
        assertTrue(run(listOf(here.copy(title = "Kim's party", description = "Bring cake")), state.after(o), w).quiet)
    }

    @Test
    fun movingAnEventPastMidnightMovesAllOfItAndOneThatNowFitsShowsWhole() {
        val w = FakeWriter()
        val (here, state) = imported(w, 900, party())
        val later = here.copy(day = LocalDate(2026, 11, 29), start = LocalTime(23, 0), minutes = 60)
        val o = run(listOf(later), state, w)
        assertEquals(millis(LocalDate(2026, 11, 29), 23), w.rows.getValue(900).event.startMillis)
        assertEquals(3 * 3_600_000L, w.rows.getValue(900).event.let { it.endMillis!! - it.startMillis })
        assertTrue(o.changes.isEmpty())

        val early = later.copy(start = LocalTime(18, 0))
        val back = run(listOf(early), state.after(o), w)
        assertEquals(3 * 3_600_000L, w.rows.getValue(900).event.let { it.endMillis!! - it.startMillis }, "still three hours")
        val shown = back.changes.single() as LocalChange.Replace
        assertEquals(180, shown.new.minutes)
        assertTrue(run(listOf(shown.new), state.after(back), w).quiet)
    }

    @Test
    fun aLengthChosenHereIsWrittenAndAShortEventIsNotStretched() {
        val w = FakeWriter()
        val (here, state) = imported(w, 900, party())
        run(listOf(here.copy(minutes = 60)), state, w)
        assertEquals(3_600_000L, w.rows.getValue(900).event.let { it.endMillis!! - it.startMillis })

        val v = FakeWriter()
        val call = party().copy(title = "Call", startMillis = millis(night, 10), endMillis = millis(night, 10, 5))
        val (short, linked) = imported(v, 901, call)
        assertEquals(15, short.minutes)
        run(listOf(short.copy(title = "Call Mum")), linked, v)
        assertEquals(call.copy(title = "Call Mum"), v.rows.getValue(901).event)
    }

    @Test
    fun aRepeatingEventPastMidnightKeepsItsDurationRuleAndSkippedDays() {
        val w = FakeWriter()
        val shift = party().copy(title = "Shift", endMillis = null, duration = "P1DT2H", rrule = "FREQ=WEEKLY;WKST=SU;BYDAY=SA", exdate = "20261205T140000Z")
        val (here, state) = imported(w, 900, shift)
        assertEquals(EventRepeat.WEEKLY, here.repeat)
        assertEquals(setOf(LocalDate(2026, 12, 5)), here.skipped)
        val o = run(listOf(here.copy(location = "Makati")), state, w)
        assertEquals(shift.copy(location = "Makati"), w.rows.getValue(900).event)
        val moved = here.copy(location = "Makati", start = LocalTime(21, 0), minutes = 180)
        run(listOf(moved), state.after(o), w)
        val now = w.rows.getValue(900).event
        assertEquals("FREQ=WEEKLY", now.rrule)
        assertEquals("20261205T130000Z", now.exdate)
        assertEquals("PT93600S", now.duration, "moving it keeps the 26 hours")
    }

    @Test
    fun aTextLongerThanPlanHoldsIsNotCutByAnotherEdit() {
        val w = FakeWriter()
        val long = "word ".repeat(2_000).trim()
        val (here, state) = imported(w, 900, party().copy(description = long))
        assertTrue(here.description.length <= PlanEvent.MAX_TEXT)
        run(listOf(here.copy(title = "Renamed")), state, w)
        assertEquals(long, w.rows.getValue(900).event.description)
    }

    @Test
    fun aRuleThatOnlyNamesTheStartDayIsReadAndOneThatNamesAnotherIsNot() {
        val start = millis(LocalDate(2026, 11, 26), 9)
        fun read(rule: String, at: Long = start, there: String = "Asia/Manila") =
            CalendarEventMapping.fromProvider(ProviderEvent("Choir", false, at, null, "PT1H", there, rule, null), zone)?.repeat
        assertEquals(EventRepeat.WEEKLY, read("FREQ=WEEKLY;BYDAY=TH"))
        assertEquals(EventRepeat.WEEKLY, read("FREQ=WEEKLY;INTERVAL=1;WKST=SU;BYDAY=TH"))
        assertEquals(EventRepeat.FORTNIGHTLY, read("FREQ=WEEKLY;INTERVAL=2;BYDAY=TH"))
        assertEquals(EventRepeat.MONTHLY, read("FREQ=MONTHLY;BYMONTHDAY=26"))
        assertEquals(EventRepeat.YEARLY, read("FREQ=YEARLY;BYMONTH=11;BYMONTHDAY=26"))
        listOf(
            "FREQ=WEEKLY;BYDAY=FR", "FREQ=WEEKLY;BYDAY=TH,FR", "FREQ=MONTHLY;BYMONTHDAY=27", "FREQ=MONTHLY;BYMONTHDAY=-1", "FREQ=MONTHLY;BYDAY=4TH",
            "FREQ=YEARLY;BYMONTH=12;BYMONTHDAY=26", "FREQ=YEARLY;BYMONTHDAY=26", "FREQ=DAILY;BYMONTH=11", "FREQ=WEEKLY;INTERVAL=x",
        ).forEach { assertNull(read(it), it) }

        val evening = millis(LocalDate(2026, 11, 25), 20, at = TimeZone.of("America/New_York"))
        assertEquals(EventRepeat.WEEKLY, read("FREQ=WEEKLY;BYDAY=WE", evening, "America/New_York"), "Wednesday evening there is Thursday morning here, every week")
        assertNull(read("FREQ=MONTHLY;BYMONTHDAY=25", evening, "America/New_York"), "a date is not the same date here every month")
        assertNull(read("FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR", evening, "America/New_York"), "their weekdays are Tuesday to Saturday here")
    }

    @Test
    fun aLinkedEventKeepsItsClockWhenThePhoneIsInAnotherTimeZone() {
        val tokyo = TimeZone.of("Asia/Tokyo")
        val w = FakeWriter()
        val e = timed()
        var state = on().after(run(listOf(e), on(), w))
        val before = w.rows.getValue(state.links.single().providerId).event
        val away = assertNotNull(CalendarSync.run(listOf(e), state, w, tokyo, today))
        assertTrue(away.quiet && away.changes.isEmpty(), "flying somewhere is not an edit")
        state = state.after(away)
        CalendarSync.run(listOf(e.copy(title = "Choir practice")), state, w, tokyo, today)
        assertEquals(before.copy(title = "Choir practice"), w.rows.values.single().event)

        val fromBefore = state.copy(links = state.links.map { it.copy(zone = null) })
        assertEquals(zone.id, run(listOf(e.copy(title = "Choir practice")), fromBefore, w).links.single().zone, "a link from an older version takes the zone it is first seen in")
    }

    @Test
    fun monthlyOnThe31stIsTheLastDayInTheCalendarToo() {
        val e = PlanEvent("m", "Rent", LocalDate(2026, 12, 31), LocalTime(9, 0), repeat = EventRepeat.MONTHLY)
        assertEquals("FREQ=MONTHLY;BYMONTHDAY=-1", CalendarEventMapping.toProvider(e, zone).rrule)
        assertEquals(CalendarEventMapping.fingerprint(e), CalendarEventMapping.fingerprint(assertNotNull(roundTrip(e))))
        assertEquals("FREQ=MONTHLY", CalendarEventMapping.toProvider(e.copy(day = LocalDate(2026, 12, 30)), zone).rrule)
        val w = FakeWriter()
        val theirs = CalendarEventMapping.toProvider(e, zone).copy(rrule = "FREQ=MONTHLY")
        val (here, state) = imported(w, 900, theirs)
        run(listOf(here.copy(title = "House rent")), state, w)
        assertEquals("FREQ=MONTHLY", w.rows.getValue(900).event.rrule, "a rule already there is not rewritten by another edit")
    }

    @Test
    fun aWeekdaysSeriesStartedAtTheWeekendBeginsOnTheMonday() {
        val e = PlanEvent("d", "Stand up", LocalDate(2026, 11, 28), LocalTime(9, 0), repeat = EventRepeat.WEEKDAYS)
        val w = FakeWriter()
        val o = run(listOf(e), on(), w)
        assertEquals(millis(LocalDate(2026, 11, 30), 9), w.rows.values.single().event.startMillis)
        assertTrue(run(listOf(e), on().after(o), w).quiet)
        val whole = e.copy(allDay = true, start = LocalTime(0, 0))
        val v = FakeWriter()
        assertTrue(run(listOf(whole), on().after(run(listOf(whole), on(), v)), v).quiet)
    }

    @Test
    fun moreEventsThanOnePassSendsAreSentInTheNextOnes() {
        val w = FakeWriter()
        val many = (0 until 700).map { timed("e$it", "Event $it", LocalDate(2027, 1, 1)) }
        val first = run(many, on(), w)
        assertEquals(CalendarSync.MAX_NEW_PER_RUN to 200, first.created to first.waiting)
        assertTrue(!first.quiet)
        val second = run(many, on().after(first), w)
        assertEquals(200 to 0, second.created to second.waiting)
        assertTrue(run(many, on().after(second), w).quiet)
    }

    @Test
    fun aChangedDayStaysLeftOutOfTheRuleWhenTheSeriesIsEditedHere() {
        val w = FakeWriter()
        val series = timed("x", day = LocalDate(2026, 12, 3)).copy(repeat = EventRepeat.WEEKLY)
        val (here, first) = imported(w, 900, CalendarEventMapping.toProvider(series, zone))
        w.changed[900] = setOf(millis(LocalDate(2026, 12, 10), 9, 30))
        val got = run(listOf(here), first, w)
        val now = (got.changes.single() as LocalChange.Replace).new
        val o = run(listOf(now.copy(skipped = now.skipped + LocalDate(2026, 12, 17))), first.after(got), w)
        assertEquals("20261217T013000Z", w.rows.getValue(900).event.exdate)
        assertTrue(o.changes.isEmpty())
    }
}
