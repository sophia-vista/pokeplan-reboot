package app.pokeplan.link

import app.pokeplan.kit.DisplayFormat
import app.pokeplan.kit.Check
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LinkRulesTest {
    private val today = LocalDate(2026, 11, 8)
    private fun person(id: String, name: String, vararg more: Pair<String, String>) = Person(
        id, name, preferred = more.toMap()["preferred"].orEmpty(), phone = more.toMap()["phone"].orEmpty(), email = more.toMap()["email"].orEmpty(),
        organization = more.toMap()["org"].orEmpty(), category = more.toMap()["category"].orEmpty(),
    )
    private fun date(month: Int, day: Int, year: Int? = null, annual: Boolean = true, kind: DateKind = DateKind.BIRTHDAY, title: String = "Birthday") =
        ImportantDate("d$month-$day", kind, title, month, day, year, annual)

    @Test
    fun anArchivedPersonLeavesTheDirectoryAndQuietsTheirDatesButNothingIsDeleted() {
        val data = LinkData(
            people = listOf(Person("1", "Ana", archived = true), Person("2", "Ben")),
            dates = listOf(
                ImportantDate("a", DateKind.CUSTOM, "Ana day", 11, 9, personId = "1"),
                ImportantDate("b", DateKind.CUSTOM, "Ben day", 11, 9, personId = "2"),
                ImportantDate("c", DateKind.CUSTOM, "Loose day", 11, 9),
            ),
        )
        assertEquals(listOf("Ben"), LinkRules.directory(data).map { it.name })
        assertEquals(listOf("Ana"), LinkRules.directory(data, archivedOnly = true).map { it.name })
        assertEquals(setOf("b", "c"), LinkRules.upcoming(data, today).map { it.date.id }.toSet())
        assertEquals(3, data.dates.size)
    }

    @Test
    fun aPersonNeedsOnlyAName() {
        assertEquals(Check.Ok, LinkRules.checkPerson(Person("1", "Ana")))
        assertIs<Check.Refused>(LinkRules.checkPerson(Person("1", "  ")))
        assertIs<Check.Refused>(LinkRules.checkPerson(Person("1", "x".repeat(LinkRules.NAME_MAX + 1))))
        assertIs<Check.Refused>(LinkRules.checkPerson(Person("1", "Ana", phone = "1".repeat(LinkRules.FIELD_MAX + 1))))
    }

    @Test
    fun tagsAreTrimmedDeduplicatedAndLimited() {
        assertEquals(listOf("work", "Hiking"), LinkRules.tags(" work, #Hiking ,, WORK "))
        assertEquals(LinkRules.TAGS_MAX, LinkRules.tags((1..30).joinToString(",")).size)
    }

    @Test
    fun theDirectorySortsByNameOrRecentAndNeverByAnythingElse() {
        val data = LinkData(people = listOf(
            person("1", "Zed").copy(updatedMillis = 30, favorite = true),
            person("2", "Ana").copy(updatedMillis = 10),
            person("3", "Mo", "preferred" to "Bea").copy(updatedMillis = 20),
        ))
        assertEquals(listOf("Ana", "Mo", "Zed"), LinkRules.directory(data).map { it.name }, "by display name: Ana, Bea (Mo), Zed")
        assertEquals(listOf("Zed", "Mo", "Ana"), LinkRules.directory(data, sort = Sort.RECENT).map { it.name })
        assertEquals(listOf("Zed"), LinkRules.directory(data, favoritesOnly = true).map { it.name })
    }

    @Test
    fun theDirectoryFiltersByWordCategoryAndTag() {
        val data = LinkData(people = listOf(
            person("1", "Ana", "category" to "Family", "org" to "Acme").copy(tags = listOf("choir")),
            person("2", "Ben", "category" to "Friend"),
        ))
        assertEquals(listOf("Ana"), LinkRules.directory(data, query = "acme").map { it.name })
        assertEquals(listOf("Ben"), LinkRules.directory(data, category = "friend").map { it.name })
        assertEquals(listOf("Ana"), LinkRules.directory(data, tag = "Choir").map { it.name })
        assertEquals(listOf("Family", "Friend"), LinkRules.categories(data).filter { it in listOf("Family", "Friend") })
    }

    @Test
    fun duplicatesAreSuggestedByNameNumberOrEmailAndNeverMerged() {
        val data = LinkData(people = listOf(person("1", "Ana Cruz", "phone" to "+63 917 123 4567", "email" to "Ana@x.com")))
        assertEquals(1, LinkRules.possibleDuplicates(data, "ana cruz").size)
        assertEquals(1, LinkRules.possibleDuplicates(data, "Someone", phone = "+63 (917) 123-4567").size)
        assertEquals(1, LinkRules.possibleDuplicates(data, "Someone", email = " ana@X.com ").size)
        assertTrue(LinkRules.possibleDuplicates(data, "Ana Cruz", exceptId = "1").isEmpty(), "the person being edited is not their own duplicate")
        assertTrue(LinkRules.possibleDuplicates(data, "Other", phone = "12345").isEmpty(), "a short number is not a match")
    }

    @Test
    fun anAnnualDateWithoutAYearIsValidAndComesEveryYear() {
        val d = date(11, 20)
        assertEquals(Check.Ok, LinkRules.checkDate(d))
        val n = LinkRules.next(d, today)!!
        assertEquals(LocalDate(2026, 11, 20), n.day)
        assertEquals(12, n.daysAway)
        assertNull(n.years)
        assertEquals(LocalDate(2027, 3, 1), LinkRules.next(date(3, 1), today)!!.day, "already passed this year: next year")
        assertEquals(0, LinkRules.next(date(11, 8), today)!!.daysAway, "today counts")
    }

    @Test
    fun aKnownYearGivesTheNumberItMarks() {
        assertEquals(30, LinkRules.next(date(11, 20, 1996), today)!!.years)
        assertEquals(31, LinkRules.next(date(3, 1, 1996), today)!!.years, "next year's is the 31st")
        assertNull(LinkRules.next(date(11, 20, 2026), today)!!.years, "the year it began is not a number to mark")
    }

    @Test
    fun aLeapDayIsObservedOnTheTwentyEighthOutsideLeapYears() {
        val d = date(2, 29)
        assertEquals(Check.Ok, LinkRules.checkDate(d))
        assertEquals(LocalDate(2027, 2, 28), LinkRules.next(d, today)!!.day)
        assertEquals(LocalDate(2028, 2, 29), LinkRules.next(d, LocalDate(2028, 1, 10))!!.day)
        assertEquals(LocalDate(2028, 2, 29), LinkRules.next(d, LocalDate(2028, 2, 29))!!.day)
        assertEquals(LocalDate(2029, 2, 28), LinkRules.next(d, LocalDate(2028, 3, 1))!!.day)
        assertIs<Check.Refused>(LinkRules.checkDate(date(2, 29, 2027)), "2027 has no 29th")
        assertEquals(Check.Ok, LinkRules.checkDate(date(2, 29, 2028)))
        assertEquals(LocalDate(2100, 2, 28), LinkRules.observed(2, 29, 2100), "2100 is not a leap year")
    }

    @Test
    fun aOneTimeDateNeedsItsYearAndIsOnlyUpcomingUntilItPasses() {
        assertIs<Check.Refused>(LinkRules.checkDate(date(12, 1, null, annual = false)))
        val d = date(12, 1, 2026, annual = false)
        assertEquals(23, LinkRules.next(d, today)!!.daysAway)
        assertNull(LinkRules.next(d, LocalDate(2026, 12, 2)))
    }

    @Test
    fun datesWithImpossibleDaysAreRefused() {
        assertIs<Check.Refused>(LinkRules.checkDate(date(13, 1)))
        assertIs<Check.Refused>(LinkRules.checkDate(date(4, 31)))
        assertIs<Check.Refused>(LinkRules.checkDate(date(2, 30)))
        assertIs<Check.Refused>(LinkRules.checkDate(date(1, 1, 1500)))
        assertIs<Check.Refused>(LinkRules.checkDate(date(1, 1, title = " ")))
    }

    @Test
    fun upcomingListsDatesWithinTheWindowSoonestFirst() {
        val data = LinkData(dates = listOf(date(12, 1, title = "B"), date(11, 9, title = "A"), date(3, 3, title = "Far"), date(11, 9, title = "0")))
        assertEquals(listOf("0", "A", "B"), LinkRules.upcoming(data, today).map { it.date.title })
        assertEquals(listOf("0", "A"), LinkRules.upcoming(data, today, withinDays = 5).map { it.date.title })
    }

    @Test
    fun allDatesPutsPastOneTimeDatesLast() {
        val data = LinkData(dates = listOf(date(1, 1, 2020, annual = false, title = "Gone"), date(11, 9, title = "Soon"), date(5, 5, title = "Later")))
        assertEquals(listOf("Soon", "Later", "Gone"), LinkRules.allDates(data, today).map { it.first.title })
    }

    @Test
    fun aFollowUpNeedsOnlyATitle() {
        assertEquals(Check.Ok, LinkRules.checkFollowUp(FollowUp("1", "Call back")))
        assertIs<Check.Refused>(LinkRules.checkFollowUp(FollowUp("1", " ")))
    }

    @Test
    fun aFollowUpIsDueFromItsDayAndNeverMoreThanThat() {
        assertEquals(FollowUpState.UPCOMING, LinkRules.state(FollowUp("1", "a"), today))
        assertEquals(FollowUpState.UPCOMING, LinkRules.state(FollowUp("1", "a", due = today.let { LocalDate(2026, 11, 9) }), today))
        assertEquals(FollowUpState.DUE, LinkRules.state(FollowUp("1", "a", due = today), today))
        assertEquals(FollowUpState.DUE, LinkRules.state(FollowUp("1", "a", due = LocalDate(2026, 1, 1)), today), "a late one is just Due: no escalation")
        assertEquals(FollowUpState.COMPLETED, LinkRules.state(FollowUp("1", "a", status = FollowUpStatus.COMPLETED), today))
        assertEquals(FollowUpState.CANCELLED, LinkRules.state(FollowUp("1", "a", status = FollowUpStatus.CANCELLED), today))
    }

    @Test
    fun openFollowUpsListDatedOnesFirstThenTheRest() {
        val data = LinkData(followUps = listOf(
            FollowUp("a", "undated old", createdMillis = 1), FollowUp("b", "later", due = LocalDate(2026, 12, 1), createdMillis = 2),
            FollowUp("c", "soon", due = LocalDate(2026, 11, 9), createdMillis = 3), FollowUp("d", "done", status = FollowUpStatus.COMPLETED),
            FollowUp("e", "undated new", createdMillis = 5),
        ))
        assertEquals(listOf("c", "b", "a", "e"), LinkRules.open(data, today).map { it.id })
        assertEquals(listOf("d"), LinkRules.history(data).map { it.id })
    }

    @Test
    fun openFollowUpsCanBeFilteredToOnePerson() {
        val data = LinkData(followUps = listOf(FollowUp("a", "x", personId = "p1"), FollowUp("b", "y", personId = "p2"), FollowUp("c", "z")))
        assertEquals(listOf("a"), LinkRules.open(data, today, "p1").map { it.id })
    }

    @Test
    fun aFollowUpPaysOnceAndOnlyWhilePostcardTrailIsOn() {
        val f = FollowUp("1", "a", status = FollowUpStatus.COMPLETED, completedDay = today)
        assertTrue(LinkRules.pays(LinkData(followUps = listOf(f)), f))
        assertTrue(!LinkRules.pays(LinkData(followUps = listOf(f.copy(paid = true))), f.copy(paid = true)), "already paid: a reopen and a second completion pay nothing")
        assertTrue(!LinkRules.pays(LinkData(settings = LinkSettings(postcardTrail = false)), f))
    }

    @Test
    fun thereIsNoDailyLimitOnFollowUps() {
        val paid = (1..6).map { FollowUp("p$it", "x", status = FollowUpStatus.COMPLETED, completedDay = today, paid = true) }
        val next = FollowUp("n", "y", status = FollowUpStatus.COMPLETED, completedDay = today)
        assertTrue(LinkRules.pays(LinkData(followUps = paid + next), next), "every real follow-up pays, however many were done today")
    }

    @Test
    fun searchReachesMemoriesChaptersAndPhotoCaptionsGroupedByKindAndOpensTheRightRecord() {
        val data = LinkData(
            people = listOf(person("1", "Ana Cruz")),
            memories = listOf(
                Memory("m1", "Ramen night", note = "Spicy broth", date = PartialDate(2024, 3, 14), place = "Kichitora", personIds = listOf("1")),
                Memory("m2", "", note = "Rain on the bus", date = PartialDate(2023)),
                Memory("m3", "", personIds = listOf("1")),
            ),
            eras = listOf(Era("e1", "College years", note = "Ramen runs")),
            photos = listOf(MemoryPhoto("p1", "m2", caption = "Ramen leftovers", data = "AQID"), MemoryPhoto("p2", "m2", caption = "", data = "AQID")),
        )
        val ramen = LinkRules.search(data, "ramen")
        assertEquals(listOf(HitKind.MEMORY, HitKind.ERA, HitKind.PHOTO), ramen.map { it.kind }, "grouped memory, chapter, photo caption")
        assertEquals("m1", ramen[0].id)
        assertEquals("m2", ramen[2].id, "a caption opens the memory it belongs to")
        assertEquals("Rain on the bus", ramen[2].detail, "the caption's context is its memory's name")
        assertEquals("14 Mar 2024, Kichitora, Ana Cruz", ramen[0].detail)
        assertEquals(listOf("m1", "m3"), LinkRules.search(data, "ana").filter { it.kind == HitKind.MEMORY }.map { it.id }, "a memory is found by who was there")
        assertEquals(listOf("m2"), LinkRules.search(data, "bus").map { it.id }, "an untitled memory is found by its note")
    }

    @Test
    fun searchFiltersNarrowByKindCategoryPersonChapterYearAndStatusAndSlambookAnswersShowTheirQuestion() {
        val ana = person("1", "Ana Cruz").copy(category = "Family", profile = Profile(answers = listOf(Answer("Hobby", "Origami ramen art"))))
        val ben = person("2", "Ben Ong").copy(category = "Work")
        val data = LinkData(
            people = listOf(ana, ben),
            memories = listOf(
                Memory("m1", "Ramen night", date = PartialDate(2024, 3, 14), personIds = listOf("1"), eraIds = listOf("e1")),
                Memory("m2", "Ramen lunch", date = PartialDate(2023), personIds = listOf("2")),
            ),
            eras = listOf(Era("e1", "College years", note = "Ramen runs")),
            dates = listOf(ImportantDate("d1", DateKind.CUSTOM, "Ramen day", 5, 5, personId = "1")),
            followUps = listOf(
                FollowUp("f1", "Ramen again", personId = "2", due = LocalDate(2026, 12, 1)),
                FollowUp("f2", "Ramen paid", personId = "2", status = FollowUpStatus.COMPLETED),
            ),
        )
        fun ids(f: SearchFilter) = LinkRules.search(data, "ramen", f).map { it.id }
        assertEquals(listOf("m1", "m2"), ids(SearchFilter(kinds = setOf(HitKind.MEMORY))).sorted())
        assertEquals(listOf("m1", "1", "d1").sorted(), ids(SearchFilter(category = "family")).sorted(), "a category keeps the records of its people")
        assertEquals(listOf("m2", "f1", "f2").sorted(), ids(SearchFilter(personId = "2")).sorted())
        assertEquals(listOf("e1", "m1").sorted(), ids(SearchFilter(eraId = "e1")).sorted(), "a chapter keeps itself and its memories")
        assertEquals(listOf("m2"), ids(SearchFilter(year = 2023)))
        assertEquals(listOf("f2"), ids(SearchFilter(status = SearchStatus.DONE)))
        assertEquals(listOf("d1", "f1"), ids(SearchFilter(status = SearchStatus.OPEN)).sorted())
        assertTrue(SearchFilter().isEmpty && !SearchFilter(year = 1).isEmpty)
        assertEquals(listOf(2024, 2023), LinkRules.memoryYears(data))
        val hit = LinkRules.search(data, "origami").single()
        assertEquals("Hobby: Origami ramen art", hit.detail, "a person found by a slambook answer shows the question and the answer")
    }

    @Test
    fun colleaguesIsAMainCategoryAndAnOlderCategoryOfAPersonsOwnStaysOffered() {
        assertTrue("Colleagues" in LinkRules.STARTING_CATEGORIES)
        val data = LinkData(people = listOf(person("1", "Ana", "category" to "Neighbours")))
        assertTrue("Neighbours" in LinkRules.categories(data), "a category a person already has stays on them and in the list")
        assertEquals(ProfileKit.defaultQuestions("Work"), ProfileKit.defaultQuestions("Colleagues"))
    }

    @Test
    fun theTimelineFiltersByPersonChapterAndYearRange() {
        val ms = listOf(
            Memory("a", "A", date = PartialDate(2024, 3), personIds = listOf("1"), eraIds = listOf("e1")),
            Memory("b", "B", date = PartialDate(2022), personIds = listOf("2")),
            Memory("c", "C", personIds = listOf("1")),
        )
        fun ids(f: TimelineFilter) = LinkRules.filterTimeline(ms, f).map { it.id }
        assertEquals(listOf("a", "b", "c"), ids(TimelineFilter()))
        assertEquals(listOf("a", "c"), ids(TimelineFilter(personId = "1")))
        assertEquals(listOf("a"), ids(TimelineFilter(eraId = "e1")))
        assertEquals(listOf("a"), ids(TimelineFilter(fromYear = 2023)), "a memory with no year is out once a bound is set")
        assertEquals(listOf("b"), ids(TimelineFilter(toYear = 2023)))
        assertEquals(listOf("a", "b"), ids(TimelineFilter(fromYear = 2022, toYear = 2024)))
    }

    @Test
    fun theTimelineSearchesTitleNotePlaceAndPeopleNames() {
        val data = LinkData(
            people = listOf(person("1", "Ana"), person("2", "Ben")),
            memories = listOf(
                Memory("a", "Lunch", personIds = listOf("1")), Memory("b", "Walk", note = "By the RIVER", personIds = listOf("2")),
                Memory("c", "Trip", place = "Baguio"), Memory("d", "Nothing"),
            ),
        )
        fun ids(q: String, withData: Boolean = true) = LinkRules.filterTimeline(data.memories, TimelineFilter(query = q), data.takeIf { withData }).map { it.id }
        assertEquals(listOf("a", "b", "c", "d"), ids("  "))
        assertEquals(listOf("b"), ids("river"), "the note, ignoring case")
        assertEquals(listOf("c"), ids("bagu"), "the place")
        assertEquals(listOf("a"), ids("ana"), "a person's name")
        assertEquals(emptyList(), ids("ana", withData = false), "names need the data")
        assertEquals(listOf("a"), LinkRules.filterTimeline(data.memories, TimelineFilter(query = "lunch", personId = "1"), data).map { it.id }, "the words and the other filters both apply")
    }

    @Test
    fun aTimelineRowNamesTheWeekdayOnlyForAFullExactDate() {
        assertEquals("28 Nov 2026, Saturday", LinkRules.timelineDateLine(PartialDate(2026, 11, 28), DisplayFormat()))
        assertEquals("Nov 2026", LinkRules.timelineDateLine(PartialDate(2026, 11), DisplayFormat()))
        assertEquals("Around 28 Nov 2026", LinkRules.timelineDateLine(PartialDate(2026, 11, 28, approximate = true), DisplayFormat()))
        assertEquals("2026", LinkRules.timelineDateLine(PartialDate(2026), DisplayFormat()))
        assertEquals("Unknown date", LinkRules.timelineDateLine(PartialDate(), DisplayFormat()))
        assertEquals(null, LinkRules.weekdayLabel(PartialDate(2026, 2, 30)), "an impossible date has no weekday")
    }

    @Test
    fun recentlyAddedListsTheNewestPeopleAndMemoriesByWhenTheyWereKept() {
        val data = LinkData(
            people = listOf(person("1", "Ana").copy(createdMillis = 10), person("2", "Ben").copy(createdMillis = 30), person("3", "Me").copy(createdMillis = 50, isMe = true), person("4", "Cy").copy(createdMillis = 20), person("5", "Di").copy(createdMillis = 40)),
            memories = listOf(Memory("a", "Old day", date = PartialDate(2001), createdMillis = 300), Memory("b", "New day", date = PartialDate(1999), createdMillis = 900), Memory("c", "Unstamped")),
        )
        assertEquals(listOf("5", "2", "4"), LinkRules.recentPeople(data).map { it.id }, "newest first, three, without the Me card")
        assertEquals(listOf("b", "a"), LinkRules.recentMemories(data).map { it.id }, "by when it was kept, not the day it is about")
    }

    @Test
    fun aMemoryOnlyArchiveStillHasRecords() {
        assertFalse(LinkRules.hasRecords(LinkData()))
        assertTrue(LinkRules.hasRecords(LinkData(memories = listOf(Memory("m", "A day")))))
        assertTrue(LinkRules.hasRecords(LinkData(eras = listOf(Era("e", "College")))))
    }

    @Test
    fun whenAPersonWasLastMetReadsAsADateNeverACount() {
        val today = LocalDate(2026, 12, 22)
        fun met(year: Int, month: Int?, day: Int?) = LinkData(memories = listOf(Memory("m", "Lunch", date = PartialDate(year, month, day), personIds = listOf("1"))))
        assertEquals("Met Aug", LinkRules.metShort(met(2026, 8, 4), "1", today))
        assertEquals("Met Dec 2025", LinkRules.metShort(met(2025, 12, 22), "1", today))
        assertEquals("Met 2023", LinkRules.metShort(met(2023, 3, 1), "1", today))
        assertNull(LinkRules.metShort(met(2026, null, null), "1", today), "a memory without its day says nothing")
    }

    @Test
    fun anOnThisDayLineSaysHowLongAgoAndWithWhom() {
        val today = LocalDate(2026, 12, 22)
        val data = LinkData(people = listOf(person("1", "Ana"), person("2", "Ben")))
        assertEquals("A year ago, with Ana and Ben", LinkRules.onThisDayLine(data, Memory("m", "A day", date = PartialDate(2025, 12, 22), personIds = listOf("1", "2")), today))
        assertEquals("3 years ago", LinkRules.onThisDayLine(data, Memory("m", "A day", date = PartialDate(2023, 12, 22)), today))
    }

    @Test
    fun aDateLeftAsItsKindTakesThePersonsName() {
        val data = LinkData(people = listOf(person("1", "Ana")))
        assertEquals("Ana's birthday", LinkRules.dateTitle(data, ImportantDate("d", DateKind.BIRTHDAY, "Birthday", 12, 28, personId = "1")))
        assertEquals("Club day", LinkRules.dateTitle(data, ImportantDate("d", DateKind.CUSTOM, "Club day", 1, 9, personId = "1")))
    }

    @Test
    fun memoriesFallUnderTheirMonthInTheOrderGiven() {
        val memories = listOf(
            Memory("a", "A", date = PartialDate(2025, 12, 22)), Memory("b", "B", date = PartialDate(2025, 12, 1)),
            Memory("c", "C", date = PartialDate(2024)), Memory("d", "D"),
        )
        val groups = LinkRules.monthGroups(memories)
        assertEquals(listOf(2025 to 12, 2024 to null, null to null), groups.map { it.first })
        assertEquals(listOf("a", "b"), groups.first().second.map { it.id })
    }

    @Test
    fun datesAreListedByTheMonthTheyNextFallInWithPassedOnesLast() {
        val today = LocalDate(2026, 12, 22)
        val data = LinkData(
            dates = listOf(
                ImportantDate("jan", DateKind.CUSTOM, "Club day", 1, 9),
                ImportantDate("dec", DateKind.BIRTHDAY, "Birthday", 12, 28),
                ImportantDate("gone", DateKind.MILESTONE, "Exam", 3, 1, 2025, annual = false),
            ),
        )
        val months = LinkRules.reminderMonths(data, today)
        assertEquals(listOf(2026 to 12, 2027 to 1, null), months.map { it.first })
        assertEquals(listOf("dec", "jan", "gone"), months.flatMap { m -> m.second.map { it.first.id } })
    }

    @Test
    fun anArchivedPersonsDateLeavesTheMonthsAndStaysAtTheEnd() {
        val data = LinkData(
            people = listOf(person("1", "Ana Cruz").copy(archived = true)),
            dates = listOf(ImportantDate("b", DateKind.BIRTHDAY, "Birthday", 12, 30, 1990, personId = "1")),
        )
        val months = LinkRules.reminderMonths(data, LocalDate(2026, 12, 22))
        assertEquals(listOf(null), months.map { it.first })
        assertEquals(listOf("b" to null), months.single().second.map { it.first.id to it.second })
    }

    @Test
    fun theLastMetLineIsADateTakenFromTheLatestFullyDatedMemoryAndNothingElse() {
        val data = LinkData(
            people = listOf(person("1", "Ana Cruz"), person("2", "Ben Ong")),
            memories = listOf(
                Memory("m1", "Ramen", date = PartialDate(2024, 3, 14), personIds = listOf("1")),
                Memory("m2", "Trip", date = PartialDate(2025), personIds = listOf("1")),
            ),
        )
        assertEquals("Last met 14 Mar 2024", LinkRules.lastMetLine(data, "1", DisplayFormat()), "a memory with only a year is not a meetup")
        assertNull(LinkRules.lastMetLine(data, "2", DisplayFormat()))
        assertNull(LinkRules.lastMetLine(data, null, DisplayFormat()))
    }

    @Test
    fun searchFindsAConnectionByItsWordOrEitherNameAndOpensTheFirstPerson() {
        val data = LinkData(
            people = listOf(person("1", "Ana Cruz"), person("2", "Ben Ong")),
            connections = listOf(PersonConnection("c1", "1", "2", "Cousin"), PersonConnection("c2", "1", "gone", "Cousin")),
        )
        val byWord = LinkRules.search(data, "cousin")
        assertEquals(listOf(HitKind.CONNECTION), byWord.map { it.kind }, "a connection to a person who is gone is not offered")
        assertEquals("1", byWord.single().id)
        assertEquals("Ana Cruz, Cousin, Ben Ong", byWord.single().title)
        assertEquals(listOf("c"), LinkRules.search(data, "ben", SearchFilter(kinds = setOf(HitKind.CONNECTION))).map { "c" })
        assertEquals(listOf("1", "2"), byWord.single().personIds)
        assertTrue(LinkRules.search(data, "cousin", SearchFilter(personId = "2")).isNotEmpty(), "the person filter keeps both ends")
    }

    @Test
    fun searchFindsPeopleNotesDatesAndFollowUpsAndAnEmptyQueryNothing() {
        val data = LinkData(
            people = listOf(person("1", "Ana Cruz", "org" to "Acme")),
            notes = listOf(PersonNote("n1", "1", "Loves hiking\nand tea")),
            dates = listOf(date(11, 20, title = "Ana's birthday").copy(personId = "1")),
            followUps = listOf(FollowUp("f1", "Send the hiking photos", personId = "1")),
        )
        assertTrue(LinkRules.search(data, "  ").isEmpty())
        assertEquals(listOf(HitKind.PERSON, HitKind.DATE, HitKind.FOLLOW_UP), LinkRules.search(data, "ana").map { it.kind }, "a date or follow-up is found by the name of its person too")
        val hiking = LinkRules.search(data, "HIKING")
        assertEquals(listOf(HitKind.NOTE, HitKind.FOLLOW_UP), hiking.map { it.kind })
        assertEquals("1", hiking.first().id, "a note's hit opens its person")
        assertEquals(listOf(HitKind.PERSON), LinkRules.search(data, "acme").map { it.kind })
    }

    @Test
    fun aPersonIsFoundByPhoneEmailOrAddressHoweverThePhoneIsSpaced() {
        val ana = Person("1", "Ana Cruz", phone = "+63 917 000 1234", email = "ana@example.com", address = "12 Mabini Street")
        val data = LinkData(people = listOf(ana, Person("2", "Ben")))
        fun ids(q: String) = LinkRules.directory(data, q).map { it.id }
        assertEquals(listOf("1"), ids("917000"), "digits match across spaces")
        assertEquals(listOf("1"), ids("0001234"))
        assertEquals(listOf("1"), ids("ana@example"))
        assertEquals(listOf("1"), ids("mabini"))
        assertEquals(listOf("1"), LinkRules.search(data, "91700").map { it.id })
        assertTrue(ids("99").isEmpty() && LinkRules.search(data, "99").isEmpty(), "one or two digits are not a phone search")
    }

    @Test
    fun theDocumentSurvivesARoundTrip() {
        val data = LinkData(
            people = listOf(Person("1", "Ana", tags = listOf("a"))), notes = listOf(PersonNote("n", "1", "t", 5)), dates = listOf(date(2, 29, 2000)),
            followUps = listOf(FollowUp("f", "x", due = today, paid = true)), settings = LinkSettings(postcardTrail = false, categories = listOf("Neighbour")),
        )
        val json = Json { encodeDefaults = true }
        assertEquals(data, json.decodeFromString(LinkData.serializer(), json.encodeToString(LinkData.serializer(), data)))
    }

    private fun groupData() = LinkData(
        people = listOf(person("1", "Zed"), person("2", "Ana"), person("3", "Mo"), person("4", "Bea")),
        settings = LinkSettings(groups = listOf(LinkGroup("g-club", "Climbing club"))),
    ).let { d -> d.copy(people = d.people.map { if (it.id in setOf("1", "3")) it.copy(groupIds = listOf("g-club")) else it }) }

    @Test
    fun aPersonCanBeInSeveralGroupsAndTheDirectoryFiltersByOne() {
        val d = groupData()
        assertEquals(listOf("Mo", "Zed"), LinkRules.directory(d, group = "g-club").map { it.name })
        val both = d.copy(people = d.people.map { if (it.id == "2") it.copy(groupIds = listOf("g-club", "g-other")) else it })
        assertEquals(listOf("Ana", "Mo", "Zed"), LinkRules.directory(both, group = "g-club").map { it.name })
        assertEquals(listOf("Climbing club"), LinkRules.groupNames(d, d.people.first { it.id == "1" }))
    }

    @Test
    fun myOrderPutsTheListedPeopleFirstThenTheRestByName() {
        val d = groupData().let { it.copy(settings = it.settings.copy(order = listOf("3", "1"))) }
        assertEquals(listOf("Mo", "Zed", "Ana", "Bea"), LinkRules.directory(d, sort = Sort.MANUAL).map { it.name })
        assertEquals(listOf("Ana", "Bea", "Mo", "Zed"), LinkRules.directory(d).map { it.name }, "name sort is unchanged")
    }

    @Test
    fun movingSwapsWithTheNeighbourOnScreenAndNobodyElseMoves() {
        val d = groupData()
        assertEquals(listOf("2", "4", "3", "1"), LinkRules.fullOrder(d))
        val shown = LinkRules.directory(d, sort = Sort.MANUAL).map { it.id }
        assertEquals(listOf("4", "2", "3", "1"), LinkRules.moved(d, shown, "4", -1), "Bea up one swaps with Ana")
        assertEquals(listOf("4", "2", "3", "1"), LinkRules.moved(d, shown, "2", +1), "Ana down one swaps with Bea")
        assertEquals(LinkRules.fullOrder(d), LinkRules.moved(d, shown, "2", -1), "the first person cannot move up")
        val club = LinkRules.directory(d, group = "g-club", sort = Sort.MANUAL).map { it.id }
        assertEquals(listOf("2", "4", "1", "3"), LinkRules.moved(d, club, "3", +1), "Mo and Zed swap, Ana and Bea stay")
    }

    @Test
    fun theGroupSortListsPeopleInThePlayersGroupOrderAndPeopleWithNoGroupLast() {
        val data = LinkData(
            people = listOf(
                person("1", "Zed").copy(groupIds = listOf("g-b")),
                person("2", "Ana").copy(groupIds = listOf("g-a")),
                person("3", "Mo").copy(groupIds = listOf("g-b", "g-a")),
                person("4", "Bea"),
                person("5", "Me").copy(isMe = true, groupIds = listOf("g-b")),
            ),
            settings = LinkSettings(groups = listOf(LinkGroup("g-a", "Family"), LinkGroup("g-b", "Climbing club"))),
        )
        assertEquals(listOf("Me", "Ana", "Mo", "Zed", "Bea"), LinkRules.directory(data, sort = Sort.GROUP).map { it.name }, "Me stays first, then the first group in the player's order, then the second, then nobody's group")
        assertEquals("Family", LinkRules.groupOf(data, data.people.first { it.id == "2" }), "the first group in the player's order")
        assertEquals("Family", LinkRules.groupOf(data, data.people.first { it.id == "3" }), "the heading follows the player's group order, not the order the groups were ticked")
        assertNull(LinkRules.groupOf(data, data.people.first { it.id == "4" }))
        assertEquals(listOf("Me", "Ana", "Bea", "Mo", "Zed"), LinkRules.directory(data).map { it.name }, "name sort is unchanged apart from Me pinned first")
    }

    @Test
    fun groupNamesAreCheckedAndTheMainCategoryComesBackOnceFromOneCategoryGroup() {
        val d = groupData()
        assertIs<Check.Refused>(LinkRules.checkGroup(d, "  "))
        assertIs<Check.Refused>(LinkRules.checkGroup(d, "climbing CLUB"))
        assertEquals(Check.Ok, LinkRules.checkGroup(d, "climbing CLUB", exceptId = "g-club"), "renaming to its own name differing in case is fine")
        val old = LinkData(
            people = listOf(
                person("1", "Ana").copy(groupIds = listOf("g-friend")),
                person("2", "Ben").copy(groupIds = listOf("g-club")),
                person("3", "Cy").copy(groupIds = listOf("g-friend", "g-family")),
                person("4", "Me").copy(isMe = true, category = "Me"),
            ),
            settings = LinkSettings(groups = listOf(LinkGroup("g-friend", "Friend"), LinkGroup("g-club", "Climbing club"), LinkGroup("g-family", "Family"))),
        )
        val back = LinkRules.withCategoriesBack(old)
        assertEquals("Friend", back.people.first { it.id == "1" }.category, "one old category word gives the main category back")
        assertEquals("", back.people.first { it.id == "2" }.category, "a group that is not a relationship word is not a category")
        assertEquals("", back.people.first { it.id == "3" }.category, "two possible words: left without one rather than guessed")
        assertEquals("Me", back.people.first { it.id == "4" }.category, "Me is not touched")
        assertEquals(old.settings.groups, back.settings.groups, "the groups stay: a group never replaces the category again")
        assertEquals(listOf("g-friend"), back.people.first { it.id == "1" }.groupIds)
        assertTrue(back.settings.categoriesRestored)
        assertEquals(back, LinkRules.withCategoriesBack(back), "running it again changes nothing")
        val kept = LinkData(people = listOf(person("1", "Ana", "category" to "Friend")), settings = LinkSettings(categories = listOf("Neighbours")))
        assertEquals("Friend", LinkRules.withCategoriesBack(kept).people.single().category, "a category that is still there is kept")
        assertEquals(listOf("Neighbours"), LinkRules.withCategoriesBack(kept).settings.categories)
    }

    @Test
    fun aPartialDateIsOnlyWhatThePlayerKnows() {
        assertEquals(null, LinkRules.dateProblem(PartialDate()))
        assertEquals(null, LinkRules.dateProblem(PartialDate(year = 2024)))
        assertEquals(null, LinkRules.dateProblem(PartialDate(2024, 3)))
        assertEquals(null, LinkRules.dateProblem(PartialDate(2024, 3, 14, approximate = true)))
        assertTrue(LinkRules.dateProblem(PartialDate(month = 3)) != null, "a month needs its year")
        assertTrue(LinkRules.dateProblem(PartialDate(day = 14)) != null, "a day needs its month")
        assertTrue(LinkRules.dateProblem(PartialDate(2023, 2, 29)) != null, "not a real day")
        assertEquals(null, LinkRules.dateProblem(PartialDate(2024, 2, 29)))
        assertEquals("14 Mar 2024", LinkRules.dateLabel(PartialDate(2024, 3, 14), DisplayFormat()))
        assertEquals("Mar 2024", LinkRules.dateLabel(PartialDate(2024, 3), DisplayFormat()))
        assertEquals("2024", LinkRules.dateLabel(PartialDate(2024), DisplayFormat()))
        assertEquals("Around 2024", LinkRules.dateLabel(PartialDate(2024, approximate = true), DisplayFormat()))
        assertEquals("Unknown date", LinkRules.dateLabel(PartialDate(), DisplayFormat()))
    }

    @Test
    fun aMemoryNeedsAWordAndItsDateMustBePossible() {
        assertEquals(Check.Ok, LinkRules.checkMemory(Memory("m", "A meal")))
        assertEquals(Check.Ok, LinkRules.checkMemory(Memory("m", "", note = "Only a note")))
        assertIs<Check.Refused>(LinkRules.checkMemory(Memory("m", " ")))
        assertEquals(Check.Ok, LinkRules.checkMemory(Memory("m", " "), photoCount = 1), "a photo alone is enough")
        assertEquals(Check.Ok, LinkRules.checkMemory(Memory("m", "", date = PartialDate(2020))), "a date alone is enough")
        assertIs<Check.Refused>(LinkRules.checkMemory(Memory("m", "", place = "Rizal")), "a place alone is not")
        assertEquals("Untitled memory", LinkRules.memoryLabel(Memory("m", " "), DisplayFormat()))
        assertEquals("Photo memory", LinkRules.memoryLabel(Memory("m", ""), DisplayFormat(), photoCount = 2))
        assertIs<Check.Refused>(LinkRules.checkMemory(Memory("m", "x".repeat(LinkRules.MEMORY_TITLE_MAX + 1))))
        assertIs<Check.Refused>(LinkRules.checkMemory(Memory("m", "Trip", date = PartialDate(day = 5))))
        assertEquals(Check.Ok, LinkRules.checkMemory(Memory("m", "Trip", date = PartialDate(2024, 6))))
    }

    @Test
    fun memoriesAreNewestFirstAndTheUndatedOnesComeLast() {
        fun m(id: String, y: Int?, mo: Int?, d: Int?) = Memory(id, id, date = PartialDate(y, mo, d))
        val all = listOf(m("old", 2019, null, null), m("none", null, null, null), m("new", 2024, 5, 2), m("mid", 2021, 12, 31))
        assertEquals(listOf("new", "mid", "old", "none"), LinkRules.memoryOrder(all).map { it.id })
        assertEquals(listOf(2024, 2021, 2019, null), LinkRules.yearGroups(all).map { it.first })
    }

    @Test
    fun aPersonAndAnEraGatherTheirMemoriesAndTheDayIsRemembered() {
        val data = LinkData(
            people = listOf(person("1", "Ana")),
            memories = listOf(
                Memory("a", "Lunch", date = PartialDate(2026, 11, 8), personIds = listOf("1")),
                Memory("b", "Concert", date = PartialDate(2025, 11, 8), personIds = listOf("1"), eraIds = listOf("e1")),
                Memory("c", "Beach", date = PartialDate(2024, 7, 1), personIds = listOf("1")),
                Memory("d", "Move", date = PartialDate(2025, 5, 1), eraIds = listOf("e1")),
            ),
            eras = listOf(Era("e1", "College", start = PartialDate(2023), end = PartialDate(2026))),
        )
        assertEquals(listOf("a", "b", "c"), LinkRules.memoriesOf(data, "1").map { it.id })
        assertEquals(listOf("b", "d"), LinkRules.memoriesInEra(data, "e1").map { it.id })
        assertEquals(listOf("b"), LinkRules.onThisDay(data, today).map { it.id }, "the same day in an earlier year only")
        assertEquals(LocalDate(2026, 11, 8), LinkRules.metUpOf(data, "1"))
        assertNull(LinkRules.metUpOf(data, "missing"))
    }

    @Test
    fun anEraNeedsANameAndItsEndsMayBeOpen() {
        assertEquals(Check.Ok, LinkRules.checkEra(Era("e", "College")))
        assertEquals(Check.Ok, LinkRules.checkEra(Era("e", "College", start = PartialDate(2020), end = PartialDate(2024))))
        assertIs<Check.Refused>(LinkRules.checkEra(Era("e", " ")))
        assertIs<Check.Refused>(LinkRules.checkEra(Era("e", "College", start = PartialDate(2024), end = PartialDate(2020))), "start after end")
        assertEquals("2020 - 2024", LinkRules.eraRangeLabel(Era("e", "College", start = PartialDate(2020), end = PartialDate(2024)), DisplayFormat()))
        assertEquals("2020 - now", LinkRules.eraRangeLabel(Era("e", "College", start = PartialDate(2020)), DisplayFormat()))
        assertEquals("No dates", LinkRules.eraRangeLabel(Era("e", "College"), DisplayFormat()))
    }
    @Test
    fun chaptersAreNewestFirstByTheirLatestDateAndTheUndatedOnesComeLast() {
        val ours = Era("e1", "This year", start = PartialDate(2026))
        val college = Era("e2", "College", start = PartialDate(2020), end = PartialDate(2024))
        val childhood = Era("e3", "Childhood", end = PartialDate(2010))
        val undated = Era("e4", "The unplaced years")
        val alsoUndated = Era("e5", "Another unplaced chapter")
        assertEquals(
            listOf("e1", "e2", "e3", "e5", "e4"),
            LinkRules.eraOrder(listOf(college, undated, childhood, ours, alsoUndated)).map { it.id },
            "newest latest date first; undated chapters last in title order",
        )
    }
    @Test
    fun aPhotoMustBeAReadablePictureUnderTheLimitWithAShortCaption() {
        fun photo(data: String = "AQID", mime: String = "image/png", caption: String = "") = MemoryPhoto("p", "m", caption, mime, data)
        assertEquals(Check.Ok, LinkRules.checkPhoto(photo(), existing = 0))
        assertIs<Check.Refused>(LinkRules.checkPhoto(photo(data = "")))
        assertEquals(Check.Ok, LinkRules.checkPhoto(photo(data = ""), existing = 0, stored = true), "a stored photo keeps its bytes in a file")
        assertIs<Check.Refused>(LinkRules.checkPhoto(photo(mime = "image/gif", data = ""), existing = 0, stored = true))
        assertIs<Check.Refused>(LinkRules.checkPhoto(photo(mime = "image/gif")))
        assertIs<Check.Refused>(LinkRules.checkPhoto(photo(caption = "x".repeat(LinkRules.PHOTO_CAPTION_MAX + 1))))
        assertIs<Check.Refused>(LinkRules.checkPhoto(photo(data = "x".repeat(LinkRules.PHOTO_MAX_CHARS + 4))))
        assertIs<Check.Refused>(LinkRules.checkPhoto(photo(data = "!!!!")))
        assertIs<Check.Refused>(LinkRules.checkPhoto(photo(), existing = LinkRules.PHOTOS_PER_MEMORY_MAX))
    }

    @Test
    fun photosBelongToTheirMemoryAndAPersonsGalleryGathersTheirs() {
        val data = LinkData(
            people = listOf(person("1", "Ana")),
            memories = listOf(Memory("m1", "Lunch", personIds = listOf("1"), date = PartialDate(2024)), Memory("m2", "Walk", personIds = listOf("2"))),
            photos = listOf(
                MemoryPhoto("p2", "m1", data = "AQID", addedMillis = 20),
                MemoryPhoto("p1", "m1", data = "AQID", addedMillis = 10),
                MemoryPhoto("p3", "m2", data = "AQID", addedMillis = 15),
            ),
        )
        assertEquals(listOf("p1", "p2"), LinkRules.photosOf(data, "m1").map { it.id }, "the order they were added")
        assertEquals(listOf("p1", "p2"), LinkRules.photosOfPerson(data, "1").map { it.id }, "a person's gallery gathers the photos of their memories")
        assertTrue(LinkRules.photosOfPerson(data, "missing").isEmpty())
    }

    @Test
    fun mapsLinkEncodesTheAddressAndIsNullWhenBlank() {
        assertNull(LinkRules.mapsUrl("  \n "))
        assertEquals("https://www.google.com/maps/search/?api=1&query=1%20Main%20St%2C%20Z%C3%BCrich%20%26%20Co", LinkRules.mapsUrl("1 Main St\nZürich & Co"))
    }

    @Test
    fun aPersonsPhotosFollowTheTagsOnceAMemoryHasAny() {
        fun person(id: String) = Person(id, id)
        fun photo(id: String, memory: String, vararg who: String) = MemoryPhoto(id, memory, data = "x", addedMillis = id.hashCode().toLong(), personIds = who.toList())
        val data = LinkData(
            people = listOf(person("a"), person("b")),
            memories = listOf(Memory("m1", "m1", personIds = listOf("a", "b")), Memory("m2", "m2", personIds = listOf("a", "b")), Memory("m3", "m3", personIds = listOf("b"))),
            photos = listOf(photo("p1", "m1", "a"), photo("p2", "m1", "b"), photo("p3", "m1"), photo("p4", "m2"), photo("p5", "m2"), photo("p6", "m3", "a")),
        )
        assertEquals(setOf("p1", "p4", "p5"), LinkRules.photosOfPerson(data, "a").map { it.id }.toSet(), "m1 is tagged so only her picture; m2 has no tags so all; m3 does not name her")
        assertEquals(setOf("p2", "p4", "p5"), LinkRules.photosOfPerson(data, "b").map { it.id }.toSet())
        assertEquals(listOf("a"), LinkRules.photoPeople(data, data.photos.first()).map { it })
    }

    @Test
    fun twoBirthdaysLeaveOneThatKnowsItsYear() {
        fun b(id: String, who: String?, year: Int?, created: Long, remind: Int? = null) = ImportantDate(id, DateKind.BIRTHDAY, "Birthday", 5, 6, year, true, who, "", created, remind)
        val data = LinkData(dates = listOf(
            b("old", "a", null, 1, remind = 3), b("year", "a", 1990, 2), b("third", "a", 1991, 3),
            b("solo", "b", null, 4), b("none1", null, null, 5), b("none2", null, null, 6),
            ImportantDate("ann", DateKind.ANNIVERSARY, "Us", 1, 1, personId = "a"),
        ))
        val out = LinkRules.withOneBirthday(data)
        assertEquals(setOf("year", "solo", "none1", "none2", "ann"), out.dates.map { it.id }.toSet())
        assertEquals(3, out.dates.first { it.id == "year" }.remindDays, "it keeps the reminder of the one deleted")
        assertEquals(out, LinkRules.withOneBirthday(out), "a second pass changes nothing")
    }

    @Test
    fun anEventRowNamesTwoPeopleByFirstNameAndCountsTheRest() {
        val data = LinkData(people = listOf(Person("a", "Ana Reyes"), Person("b", "Benito Cruz", preferred = "Ben"), Person("c", "Cy"), Person("d", "Dee")))
        assertEquals("with Ana", LinkRules.withLine(data, listOf("a")))
        assertEquals("with Ana, Ben and 2 more", LinkRules.withLine(data, listOf("a", "b", "c", "d")))
        assertEquals(null, LinkRules.withLine(data, listOf("gone")))
    }
}
