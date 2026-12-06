package app.pokeplan.app.storage

internal actual fun newWriteQueue(): WriteQueue = object : WriteQueue {
    override fun submit(task: () -> Unit) = task()
    override fun flush(timeoutMillis: Long): Boolean = true
}
