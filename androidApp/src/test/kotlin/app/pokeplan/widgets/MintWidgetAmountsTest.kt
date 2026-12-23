package app.pokeplan.widgets

import app.pokeplan.AndroidTestBase
import app.pokeplan.mint.AccountType
import app.pokeplan.mintStore
import app.pokeplan.widgetStore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class MintWidgetAmountsTest : AndroidTestBase() {
    @Test fun theMintHomeScreenWidgetsHideAmountsUntilTapped() {
        mintStore(context, widgetStore(context)).addAccount("Quokkabank", AccountType.entries.first(), "PHP")

        val (state, _) = loadMint(context)
        assertTrue(state.hidden)
        assertFalse(money(state, 123_456).any { it.isDigit() })

        MintReveal.show(context, System.currentTimeMillis())
        assertTrue(money(loadMint(context).first, 123_456).any { it.isDigit() })
    }
}
