package app.pokeplan.agent

import android.content.Intent
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.testing.AppFunctionTestRule
import androidx.appfunctions.AppFunctionSearchSpec
import app.pokeplan.AndroidTestBase
import app.pokeplan.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AgentSpikeTest : AndroidTestBase() {
    @get:Rule val functions = AppFunctionTestRule(androidx.test.core.app.ApplicationProvider.getApplicationContext())

    @Test fun theFunctionIsIndexed() = runBlocking {
        val found = functions.getAppFunctionManager().searchAppFunctions(AppFunctionSearchSpec(setOf(context.packageName)))
        assertEquals(listOf("addToPokeLife"), found.map { it.id.substringAfter('#') })
    }

    @Test fun anAnswerFileBecomesAShareToTheAddScreen() {
        val answer = """{"pokelife":1,"items":[]}"""
        val intent = shadowOf(addScreen(context, answer)).savedIntent
        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals(answer, intent.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test fun otherTextIsRefused() {
        assertThrows(AppFunctionInvalidArgumentException::class.java) { addScreen(context, "hello") }
    }
}
