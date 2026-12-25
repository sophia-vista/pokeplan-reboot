package app.pokeplan.widgets

import app.pokeplan.AndroidTestBase
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetShinyTest : AndroidTestBase() {
    @Test
    fun aShinyWithNoShinySheetIsNotDrawnInOrdinaryColours() {
        val ordinary = assertNotNull(WidgetArt.still(context, 774, false))
        val shiny = assertNotNull(WidgetArt.still(context, 774, true))
        assertFalse(ordinary.sameAs(shiny))
    }
}
