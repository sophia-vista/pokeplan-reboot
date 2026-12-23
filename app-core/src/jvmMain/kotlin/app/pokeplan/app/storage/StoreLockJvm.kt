package app.pokeplan.app.storage

import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

private val lock = ReentrantLock()

internal actual fun newStoreLock(): StoreLock = reentrant(lock)

internal actual fun newListenerLock(): StoreLock = reentrant(ReentrantLock())

private fun reentrant(lock: ReentrantLock): StoreLock = object : StoreLock {
    override fun <T> withLock(block: () -> T): T = lock.withLock(block)
    override fun <T> tryWithLock(block: () -> T): T? = if (lock.tryLock()) try { block() } finally { lock.unlock() } else null
}
