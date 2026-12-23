package app.pokeplan.ui.launcher

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PanelModelTest {
    private val s0 = PanelState()
    private val id = s0.active.id

    @Test fun startsAsDailyLifeWithOneLayout() {
        assertEquals(1, s0.layouts.size)
        assertEquals(PanelMode.DAILY, s0.active.mode)
        assertTrue(s0.active.components.isNotEmpty())
    }

    @Test fun everyPresetIsValid() {
        for (mode in PanelPresets.offered) {
            val l = PanelPresets.create(mode, "x")
            assertEquals(l.components.map { it.id }.distinct().size, l.components.size, "$mode ids are unique")
            assertTrue(l.components.size <= PanelState.MAX_COMPONENTS)
            l.components.forEach { c ->
                assertTrue(c.size in c.kind.sizes, "$mode ${c.kind} size")
                if (c.kind == PanelKind.ACTION || c.kind == PanelKind.MODULE) assertNotNull(PanelTarget.of(c.arg), "$mode target ${c.arg}")
                if (c.kind == PanelKind.APP) assertNotNull(PanelRole.of(c.arg), "$mode role ${c.arg}")
            }
        }
    }

    @Test fun travelPresetHoldsWhatTheOwnerAskedFor() {
        val kinds = PanelPresets.create(PanelMode.TRAVEL, "t").components.map { it.kind }
        listOf(PanelKind.CURRENCY, PanelKind.WORLD_CLOCK, PanelKind.WEATHER, PanelKind.CHECKLIST, PanelKind.LINK, PanelKind.AGENDA).forEach { assertTrue(it in kinds, "$it") }
        assertEquals(2, PanelPresets.create(PanelMode.TRAVEL, "t").components.count { it.kind == PanelKind.APP && PanelRole.of(it.arg) in listOf(PanelRole.MAPS, PanelRole.TRANSLATE) })
    }

    @Test fun addIgnoresDuplicatesAndStopsAtTheLimit() {
        val once = s0.add(id, PanelKind.ACTION, PanelTarget.ADD_TASK.name)
        assertEquals(s0, once, "Add task is already in the daily layout")
        var s = PanelState(listOf(PanelLayout("l1", "x")))
        repeat(30) { s = s.add("l1", PanelKind.LINK, "https://e.com/$it") }
        assertEquals(PanelState.MAX_COMPONENTS, s.active.components.size)
    }

    @Test fun removeMoveAndMoveBy() {
        var s = PanelState(listOf(PanelLayout("l1", "x")))
        s = s.add("l1", PanelKind.ACTION, "ADD_TASK").add("l1", PanelKind.ACTION, "START_FOCUS").add("l1", PanelKind.ACTION, "CHECK_IN")
        val ids = s.active.components.map { it.id }
        s = s.move("l1", ids[0], 2)
        assertEquals(listOf(ids[1], ids[2], ids[0]), s.active.components.map { it.id })
        s = s.moveBy("l1", ids[0], -1)
        assertEquals(listOf(ids[1], ids[0], ids[2]), s.active.components.map { it.id })
        s = s.moveBy("l1", ids[1], -5)
        assertEquals(ids[1], s.active.components.first().id, "out of range stays put")
        s = s.remove("l1", ids[0])
        assertEquals(2, s.active.components.size)
    }

    @Test fun resizeOnlyToSupportedSizes() {
        var s = PanelState(listOf(PanelLayout("l1", "x"))).add("l1", PanelKind.TIMER)
        val c = s.active.components.single().id
        s = s.resize("l1", c, PanelSize.HALF)
        assertEquals(PanelSize.FULL, s.active.component(c)!!.size, "the timer has one size")
        s = s.add("l1", PanelKind.WORLD_CLOCK)
        val w = s.active.components.last().id
        s = s.cycleSize("l1", w)
        assertEquals(PanelSize.TALL, s.active.component(w)!!.size)
        s = s.cycleSize("l1", w)
        assertEquals(PanelSize.FULL, s.active.component(w)!!.size)
    }

    @Test fun rowsPairHalfSizedComponents() {
        val a = PanelComponent("1", PanelKind.ACTION, "A")
        val b = PanelComponent("2", PanelKind.ACTION, "B")
        val c = PanelComponent("3", PanelKind.ACTION, "C")
        val w = PanelComponent("4", PanelKind.WEATHER, size = PanelSize.FULL)
        assertEquals(listOf(listOf(a, b), listOf(c), listOf(w)), PanelRows.pack(listOf(a, b, c, w)).map { it.toList() })
        assertEquals(listOf(listOf(a), listOf(w), listOf(b, c)), PanelRows.pack(listOf(a, w, b, c)).map { it.toList() })
    }

    @Test fun groupsTakeOnlyOpenersAndStopAtEight() {
        var s = PanelState(listOf(PanelLayout("l1", "x"))).add("l1", PanelKind.GROUP, label = "Trip")
        val g = s.active.components.single().id
        s = s.addToGroup("l1", g, PanelItem(PanelKind.WEATHER, ""))
        assertEquals(0, s.active.component(g)!!.items.size, "a card is not a shortcut")
        repeat(12) { s = s.addToGroup("l1", g, PanelItem(PanelKind.LINK, "https://e.com/$it")) }
        assertEquals(PanelState.MAX_GROUP, s.active.component(g)!!.items.size)
        s = s.removeFromGroup("l1", g, 0)
        assertEquals(PanelState.MAX_GROUP - 1, s.active.component(g)!!.items.size)
    }

    @Test fun layoutsAddDuplicateRenameAndDelete() {
        var s = s0.addLayout(PanelMode.TRAVEL)
        assertEquals(2, s.layouts.size)
        assertEquals(PanelMode.TRAVEL, s.active.mode)
        s = s.duplicate(s.activeId)
        assertEquals(3, s.layouts.size)
        assertEquals(setOf("l1", "l2", "l3"), s.layouts.map { it.id }.toSet())
        s = s.rename(s.activeId, "Trip to Tokyo")
        assertEquals("Trip to Tokyo", s.active.name)
        s = s.rename(s.activeId, "   ")
        assertEquals("Trip to Tokyo", s.active.name, "a blank name is ignored")
        s = s.deleteLayout(s.activeId)
        assertEquals(2, s.layouts.size)
        assertTrue(s.layouts.any { it.id == s.activeId })
        s = s.deleteLayout("l1").deleteLayout("l2")
        assertEquals(1, s.layouts.size, "the last layout stays")
    }

    @Test fun layoutCountIsCapped() {
        var s = s0
        repeat(12) { s = s.addLayout(PanelMode.WORK) }
        assertEquals(PanelState.MAX_LAYOUTS, s.layouts.size)
    }

    @Test fun scheduleCoversItsWindowAndThroughMidnight() {
        val work = PanelSchedule(PanelSchedule.WORKDAYS, 9 * 60, 17 * 60)
        assertEquals(100L, work.windowStart(100, 2, 10 * 60))
        assertNull(work.windowStart(100, 2, 8 * 60))
        assertNull(work.windowStart(100, 6, 10 * 60), "Saturday")
        val night = PanelSchedule(setOf(5), 22 * 60, 2 * 60)
        assertEquals(200L, night.windowStart(200, 5, 23 * 60))
        assertEquals(199L, night.windowStart(200, 6, 60), "after midnight belongs to Friday's window")
        assertNull(night.windowStart(200, 6, 3 * 60))
        assertNull(PanelSchedule.clamp(emptySet(), 0, 10))
    }

    @Test fun aScheduledLayoutTakesOverAndAPickHoldsThroughTheWindow() {
        var s = s0.addLayout(PanelMode.WORK)
        val work = s.activeId
        s = s.setSchedule(work, PanelSchedule(PanelSchedule.WORKDAYS, 9 * 60, 17 * 60)).pick("l1", 100, 1, 8 * 60)
        assertEquals("l1", s.effective(100, 1, 8 * 60).id, "outside the window the picked layout shows")
        assertEquals(work, s.effective(100, 1, 10 * 60).id, "inside the window the scheduled layout takes over")
        s = s.pick("l1", 100, 1, 10 * 60)
        assertEquals("l1", s.effective(100, 1, 11 * 60).id, "the pick holds through the window")
        assertEquals(work, s.effective(101, 2, 10 * 60).id, "and the next window starts afresh")
    }

    @Test fun storageRoundTrips() {
        var s = s0.addLayout(PanelMode.TRAVEL)
        s = s.setSchedule(s.activeId, PanelSchedule(setOf(6, 7), 8 * 60, 20 * 60)).setDensity(s.activeId, PanelDensity.COMPACT)
        s = s.add(s.activeId, PanelKind.GROUP, label = "Airport")
        val g = s.active.components.last().id
        s = s.addToGroup(s.activeId, g, PanelItem(PanelKind.LINK, "https://example.com/pass", "Boarding pass"))
        s = s.addToGroup(s.activeId, g, PanelItem(PanelKind.APP, "role:maps"))
        s = s.setVisibility(s.activeId, g, PanelVisibility.RELEVANT).pick("l1", 5, 1, 12 * 60)
        assertEquals(s, PanelState.decode(s.encode().lines()))
    }

    @Test fun launcherPrefsCarryThePanelAndDropUnknownLines() {
        val s = s0.addLayout(PanelMode.STUDY)
        val prefs = LauncherPrefs().withPanel(s).withPanelHandle(false)
        val back = LauncherPrefs.decode(prefs.encode())
        assertEquals(s, back.panel)
        assertEquals(false, back.panelHandle)
        assertNull(LauncherPrefs.decode(LauncherPrefs().encode()).panel, "untouched stays null")
        val odd = LauncherPrefs.decode("Q l9\t\nN l1\tA\tNOPE\tNOPE\t\t\t\nC l1\tc1\tFROM_THE_FUTURE\tx\tFULL\tALWAYS\t\nC l1\tc2\tACTION\tADD_TASK\tTALL\tALWAYS\t\nC zz\tc3\tACTION\tADD_TASK\tFULL\tALWAYS\t\n")
        val state = odd.panel!!
        assertEquals("l1", state.activeId, "an unknown active id falls back to the first layout")
        assertEquals(listOf("c2"), state.layouts.single().components.map { it.id })
        assertEquals(PanelSize.HALF, state.layouts.single().components.single().size, "an unsupported size falls back")
        assertEquals(PanelMode.CUSTOM, state.layouts.single().mode)
    }

    @Test fun textWithTabsCannotBreakTheStorage() {
        var s = PanelState(listOf(PanelLayout("l1", "x"))).add("l1", PanelKind.LINK, "https://e.com\tx\ny", label = "a\tb\nc")
        val c = s.active.components.single()
        assertTrue('\t' !in c.arg && '\n' !in c.arg && '\t' !in c.label && '\n' !in c.label)
        s = s.rename("l1", "my\tpanel")
        assertEquals(s, PanelState.decode(s.encode().lines()))
    }

    @Test fun linksAreLimitedToSafeSchemes() {
        assertEquals("https://example.com/a", PanelLinks.safe(" https://example.com/a "))
        assertEquals("content://docs/x", PanelLinks.safe("content://docs/x"))
        assertNull(PanelLinks.safe("javascript:alert(1)"))
        assertNull(PanelLinks.safe("file:///data/data/app/x"))
        assertNull(PanelLinks.safe("intent://x#Intent;end"))
        assertNull(PanelLinks.safe("example.com"))
        assertEquals("https://example.com/trip", PanelLinks.typed("example.com/trip"))
        assertNull(PanelLinks.typed("two words"))
        assertNull(PanelLinks.typed("javascript:alert(1)"))
    }

    @Test fun rolesResolveToTheInstalledApp() {
        val apps = listOf(LauncherApp("org.mozilla.firefox/org.mozilla.fenix.App|0", "Firefox"), LauncherApp("com.google.android.apps.maps/.MapsActivity|0", "Maps"))
        assertEquals("Firefox", PanelRole.BROWSER.resolve(apps)?.label)
        assertEquals("Maps", PanelRole.of("role:maps")?.resolve(apps)?.label)
        assertNull(PanelRole.TRANSLATE.resolve(apps))
        assertNull(PanelRole.of("com.some.app/.Main|0"))
    }

    @Test fun resetDropsThePanel() {
        val prefs = LauncherPrefs().withPanel(s0.addLayout(PanelMode.WORK)).withPanelHandle(false)
        assertNull(prefs.reset().panel)
        assertEquals(1, prefs.reset().panelState.layouts.size)
    }

    @Test fun theLeftEdgeOpensThePanelByDefault() {
        assertEquals(GestureAction.PANEL, LauncherPrefs().action(GestureTrigger.LEFT_EDGE_DRAG))
        assertEquals(GestureAction.NONE, LauncherPrefs().withGesture(GestureTrigger.LEFT_EDGE_DRAG, GestureAction.NONE).action(GestureTrigger.LEFT_EDGE_DRAG))
    }

    @Test fun everyPickerChoiceIsAValidComponent() {
        PanelCatalog.ready.forEach { ch ->
            val s = PanelState(listOf(PanelLayout("l1", "x"))).add("l1", ch.kind, ch.arg, ch.label)
            assertEquals(1, s.active.components.size, ch.label)
        }
    }

    @Test fun unitConverterFallsBackToKilometresAndMiles() {
        assertEquals("length:km" to "length:mi", unitPair("").let { it.first.id to it.second.id })
        assertEquals("mass:kg" to "mass:lb", unitPair("mass:kg>mass:lb").let { it.first.id to it.second.id })
        assertEquals("length:km" to "length:mi", unitPair("mass:kg>length:mi").let { it.first.id to it.second.id }, "mixed kinds fall back")
    }

    @Test fun theNewComponentsAreInThePickerAndKeepTheirSizes() {
        val kinds = PanelCatalog.ready.map { it.kind }.toSet()
        listOf(PanelKind.STOPWATCH, PanelKind.DICE, PanelKind.UNITS, PanelKind.BATTERY, PanelKind.FOCUS_NOW, PanelKind.CLOCK_CARD, PanelKind.CALENDAR, PanelKind.BUDDY, PanelKind.FAVORITES, PanelKind.OFTEN)
            .forEach { assertTrue(it in kinds, "$it in the picker") }
        var s = PanelState(listOf(PanelLayout("l1", "x"))).add("l1", PanelKind.DICE)
        val d = s.active.components.single().id
        s = s.resize("l1", d, PanelSize.TALL)
        assertEquals(PanelSize.HALF, s.active.component(d)!!.size, "dice has no tall size")
    }

    @Test fun aTripRoundTripsAndKeepsItsText() {
        val t = PanelTrip("New York | City", "2026-12-24", "2027-01-02", "usd", "America/New_York", "English")
        val back = PanelTrip.decode(t.encode())
        assertEquals("New York   City", back.name, "the separator is replaced, not kept")
        assertEquals("USD", back.currency)
        assertEquals("America/New_York", back.timeZone)
        assertEquals("", PanelTrip.decode("Paris|not-a-date|2026-13-40|||").start, "a bad date is dropped")
    }

    @Test fun theTripDayLineCountsFromTheDates() {
        val t = PanelTrip("Beijing", "2026-12-10", "2026-12-19")
        assertEquals("Starts in 2 days", t.dayLine(kotlinx.datetime.LocalDate(2026, 12, 8)))
        assertEquals("Starts tomorrow", t.dayLine(kotlinx.datetime.LocalDate(2026, 12, 9)))
        assertEquals("Day 1 of 10", t.dayLine(kotlinx.datetime.LocalDate(2026, 12, 10)))
        assertEquals("Day 10 of 10", t.dayLine(kotlinx.datetime.LocalDate(2026, 12, 19)))
        assertEquals("Trip ended", t.dayLine(kotlinx.datetime.LocalDate(2026, 12, 20)))
        assertEquals("", PanelTrip("Beijing").dayLine(kotlinx.datetime.LocalDate(2026, 12, 8)))
    }

    @Test fun theLayoutOnlyHasATripOnceADestinationIsSet() {
        val travel = PanelPresets.create(PanelMode.TRAVEL, "t")
        assertTrue(travel.components.any { it.kind == PanelKind.TRIP }, "the Travel preset starts with a Trip card")
        assertNull(travel.trip, "hidden until a destination is set")
        val trip = travel.components.first { it.kind == PanelKind.TRIP }
        val set = PanelState(listOf(travel)).setArg("t", trip.id, PanelTrip("Beijing", currency = "CNY", timeZone = "Asia/Shanghai").encode())
        assertEquals("CNY", set.active.trip?.currency)
        val reloaded = PanelState.decode(set.encode().lines())!!
        assertEquals("Beijing", reloaded.active.trip?.name, "survives the saved text")
        assertNull(set.setVisibility("t", trip.id, PanelVisibility.HIDDEN).active.trip, "a hidden Trip card is not followed")
    }
}

class PanelLookTest {
    private fun c(id: String, kind: PanelKind) = PanelComponent(id, kind)

    @Test
    fun theQuickActionsAreOneLineAndMoveTogether() {
        val parts = listOf(c("a", PanelKind.TIMER), c("b", PanelKind.ACTION), c("c", PanelKind.NEXT), c("d", PanelKind.ACTION))
        assertEquals(listOf(listOf("a"), listOf("b", "d"), listOf("c")), PanelUnits.of(parts).map { u -> u.map { it.id } })
        val state = PanelState(layouts = listOf(PanelLayout("l", "L", PanelMode.DAILY, components = parts)))
        assertEquals(listOf("b", "d", "a", "c"), state.moveUnit("l", "b", -1).layouts[0].components.map { it.id })
        assertEquals(state, state.moveUnit("l", "a", -1))
    }

    @Test
    fun onlyThreeKindsAreOfferedAndTheOthersStillBuild() {
        assertEquals(listOf(PanelMode.DAILY, PanelMode.WORK, PanelMode.TRAVEL), PanelPresets.offered)
        listOf(PanelMode.STUDY, PanelMode.GAMING).forEach { assertTrue(PanelPresets.create(it, "x").components.isNotEmpty()) }
    }

    @Test
    fun aScheduleSaysItsDaysAndHours() {
        val time = { m: Int -> "${m / 60}:00" }
        assertEquals("Mon to Fri, 9:00 to 17:00", PanelSchedule(setOf(1, 2, 3, 4, 5), 540, 1020).summary(time))
        assertEquals("Sat, Sun, 8:00 to 9:00", PanelSchedule(setOf(6, 7), 480, 540).summary(time))
    }

    @Test
    fun appsGridTogglesSavesAndStopsAtTheCap() {
        val start = PanelState()
        val part = start.active.components.first { it.kind == PanelKind.APPS }
        var s = (1..PanelState.MAX_APPS + 3).fold(start) { acc, n -> acc.toggleApp(acc.activeId, part.id, "pkg.$n/Main") }
        assertEquals(PanelState.MAX_APPS, s.active.component(part.id)!!.appKeys.size)
        s = s.toggleApp(s.activeId, part.id, "pkg.1/Main")
        assertEquals("pkg.2/Main", s.active.component(part.id)!!.appKeys.first())
        assertEquals(s, PanelState.decode(s.encode().lines()))
    }

    @Test
    fun aPanelSavedWithoutAnAppsGridStaysAsItWas() {
        val old = PanelState(layouts = listOf(PanelLayout("l1", "Mine", components = listOf(PanelComponent("c1", PanelKind.TIMER)))))
        assertEquals(old, PanelState.decode(old.encode().lines()))
    }
}
