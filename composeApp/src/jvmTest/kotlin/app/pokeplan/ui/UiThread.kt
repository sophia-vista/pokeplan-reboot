package app.pokeplan.ui

import androidx.compose.runtime.snapshots.Snapshot
import javax.swing.SwingUtilities
import kotlin.test.assertTrue
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

class UiThread : TestRule {
    override fun apply(base: Statement, description: Description) = object : Statement() {
        override fun evaluate() {
            var failure: Throwable? = null
            SwingUtilities.invokeAndWait { failure = runCatching { base.evaluate() }.exceptionOrNull() }
            failure?.let { throw it }
        }
    }
}

internal fun performUiAction(label: String, action: () -> Boolean) {
    check(SwingUtilities.isEventDispatchThread())
    assertTrue(Snapshot.withMutableSnapshot { action() }, "The scene refused $label")
}
