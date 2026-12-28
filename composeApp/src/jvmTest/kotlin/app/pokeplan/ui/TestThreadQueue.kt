package app.pokeplan.ui

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable

internal class TestThreadQueue : CoroutineDispatcher() {
    private val waiting = ConcurrentLinkedQueue<Runnable>()
    override fun dispatch(context: CoroutineContext, block: Runnable) { waiting.add(block) }
    fun drain() { while (true) (waiting.poll() ?: return).run() }
}
