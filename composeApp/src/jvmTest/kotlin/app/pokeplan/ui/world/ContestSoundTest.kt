package app.pokeplan.ui.world

import app.pokeplan.ui.Sfx
import app.pokeplan.ui.SfxPart
import app.pokeplan.world.ContestAct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContestSoundTest {
    private val plain = ContestAct(0, "tackle", hearts = 4, crowd = 1)

    @Test
    fun anOrdinaryAppealLeavesTheSoundToTheCry() {
        assertNull(contestSound(plain))
        assertNull(contestSound(ContestAct(0, idle = true)))
    }

    @Test
    fun everyKindOfNewsHasItsOwnSound() {
        val news = listOf(
            plain.copy(burst = true) to Sfx.APPLAUSE, plain.copy(combo = true) to Sfx.ALL_EYES, plain.copy(jams = listOf(0, 2)) to Sfx.DAMAGE,
            plain.copy(star = true) to Sfx.POWER_UP, plain.copy(crowd = -1) to Sfx.SAD, plain.copy(repeated = true) to Sfx.CONFUSED, ContestAct(0, nervous = true) to Sfx.CONFUSED,
        )
        news.forEach { (act, sound) -> assertEquals(sound, contestSound(act)) }
        assertTrue(news.all { it.second.part == SfxPart.RESULT })
    }

    @Test
    fun theBiggestNewsIsHeardFirst() {
        val all = plain.copy(burst = true, combo = true, jams = listOf(0, 1), star = true)
        assertEquals(Sfx.APPLAUSE, contestSound(all))
        assertEquals(Sfx.ALL_EYES, contestSound(all.copy(burst = false)))
        assertEquals(Sfx.DAMAGE, contestSound(all.copy(burst = false, combo = false)))
    }
}
