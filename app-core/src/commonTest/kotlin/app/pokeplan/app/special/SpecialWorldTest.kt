package app.pokeplan.app.special

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.app.world.worldSettle
import app.pokeplan.core.special.SpecialWay
import app.pokeplan.core.special.SpecialWays
import app.pokeplan.world.Legends
import app.pokeplan.world.MaxLair
import app.pokeplan.world.RaidRun
import app.pokeplan.world.WorldData
import app.pokeplan.world.story.MythicalChapters
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SpecialWorldTest {
    private val clock = FakeClock()

    private fun store(world: WorldData) =
        GameStore(MemoryStorage(GameStore.json.encodeToString(AppData.serializer(), AppData(onboarded = true, world = world))), clock, rng = Random(2))

    @Test
    fun severalRepeatsSettledTogetherAllCount() {
        val quest = Legends.all.first { !it.afterGuardian }
        val s = store(WorldData(clears = mapOf(quest.dungeonId to quest.clears + 2 * SpecialWays.WORLD_AGAIN_CLEARS + 1), legends = setOf(quest.id), legendClears = mapOf(quest.id to quest.clears)))
        s.worldSettle()
        assertEquals(2, s.data.player.met[quest.speciesId])
        assertEquals(quest.clears + 2 * SpecialWays.WORLD_AGAIN_CLEARS, s.data.world.legendClears[quest.id])
        s.worldSettle()
        assertEquals(2, s.data.player.met[quest.speciesId])
    }

    @Test
    fun aFirstMeetingLeavesTheExtraClearsForTheRepeat() {
        val quest = Legends.all.first { !it.afterGuardian }
        val s = store(WorldData(clears = mapOf(quest.dungeonId to quest.clears + SpecialWays.WORLD_AGAIN_CLEARS)))
        s.worldSettle()
        assertEquals(2, s.data.player.met[quest.speciesId])
    }

    @Test
    fun aLairTripEndsInAChoiceAndRestsAfterwards() {
        val s = store(WorldData(lair = RaidRun("max-lair", clock.millis - MaxLair.MILLIS, emptyList())))
        s.worldSettle()
        val meeting = s.data.special.waiting.single()
        assertEquals(SpecialWay.LAIR, meeting.way)
        assertEquals(SpecialWays.CHOICES, meeting.speciesIds.size)
        assertEquals(clock.millis, s.data.world.lairAt)
        assertNull(MaxLair.start(s.data.world, s.data.player.pokemon, clock.millis))
    }

    @Test
    fun anInvitationIsVisitedOnceUntilTheNextOne() {
        val recruit = MythicalChapters.recruits.first()
        val s = store(WorldData(storyFlags = setOf(recruit.joinFlag)))
        assertEquals(listOf(recruit.speciesId), s.invitationChoices())
        assertNotNull(s.visitInvitation(recruit.speciesId))
        assertNull(s.visitInvitation(recruit.speciesId))
        clock.millis += SpecialWays.INVITATION_DAYS * 24L * 60 * 60 * 1000
        assertNotNull(s.visitInvitation(recruit.speciesId))
    }
}
