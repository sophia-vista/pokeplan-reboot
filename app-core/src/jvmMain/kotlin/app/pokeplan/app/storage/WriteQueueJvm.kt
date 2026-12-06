package app.pokeplan.app.storage

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

internal actual fun newWriteQueue(): WriteQueue = object : WriteQueue {
    private val pool = Executors.newSingleThreadExecutor { r -> Thread(r, "pokelife-save").apply { isDaemon = true } }

    override fun submit(task: () -> Unit) { pool.execute { runCatching(task) } }

    override fun flush(timeoutMillis: Long): Boolean {
        val done = CountDownLatch(1)
        pool.execute { done.countDown() }
        return done.await(timeoutMillis, TimeUnit.MILLISECONDS)
    }
}
