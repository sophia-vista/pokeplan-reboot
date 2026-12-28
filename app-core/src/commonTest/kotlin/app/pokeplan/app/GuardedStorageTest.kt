package app.pokeplan.app

import app.pokeplan.app.heal.HealStore
import app.pokeplan.app.storage.GuardedStorage
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.storage.Storage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.heal.ActivityType
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GuardedStorageTest {
    private val clock = FakeClock(1_793_000_000_000L)

    private class Watched(val inner: MemoryStorage) : Storage by inner {
        var touched = 0
        override fun load(): String? { touched++; return inner.load() }
        override fun save(text: String) { touched++; inner.save(text) }
        override fun saved(text: String): Boolean { touched++; return inner.saved(text) }
        override fun keepAside(text: String) { touched++; inner.keepAside(text) }
        override fun sweepPhotos(keep: Set<String>, graceMillis: Long) { touched++ }
    }

    private fun heal(storage: Storage) = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7)).let { HealStore(storage, clock, it, TimeZone.UTC, rng = Random(3)) }

    @Test
    fun aModuleThatCannotOpenNeverReachesItsRecordsEvenAfterTheKeyAnswers() {
        val records = Watched(MemoryStorage("""{"activities":[]}"""))
        var opens = false
        val storage = GuardedStorage(records) { opens }
        assertFalse(storage.locked, "nothing is asked before it is needed")
        val store = heal(storage)
        assertTrue(storage.locked)
        opens = true
        store.logActivity(ActivityType.WALK, 10)
        storage.sweepPhotos(emptySet(), 0)
        assertEquals(0, records.touched)
        assertEquals("""{"activities":[]}""", records.inner.text)
        assertNull(storage.shareKey, "what is typed while locked is not shared with a store that opened")
    }

    @Test
    fun aModuleThatOpensIsReadAndWrittenAsBeforeAndAskedOnce() {
        val records = Watched(MemoryStorage())
        var asked = 0
        val storage = GuardedStorage(records) { asked++; true }
        heal(storage).logActivity(ActivityType.WALK, 10)
        assertFalse(storage.locked)
        assertEquals(1, heal(storage).data.activities.size)
        assertEquals(1, asked)
    }
}
