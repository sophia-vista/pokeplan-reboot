package app.pokeplan

import android.content.Intent
import app.pokeplan.ui.Place
import app.pokeplan.ui.launcher.PanelTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
class ShortcutsTest : AndroidTestBase() {
    @Test fun everyShortcutNamesAPlaceAndATargetThatExist() {
        val xml = context.resources.getXml(R.xml.shortcuts)
        var places = 0
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.eventType != XmlPullParser.START_TAG || xml.name != "extra") continue
            val android = "http://schemas.android.com/apk/res/android"
            val name = xml.getAttributeValue(android, "name")
            val value = xml.getAttributeValue(android, "value")
            if (name == MainActivity.EXTRA_TAB) { places++; assertTrue(value, Place.entries.any { it.name == value }) }
            if (name == MainActivity.EXTRA_PANEL_TARGET) assertNotNull(value, PanelTarget.of(value))
        }
        assertEquals(9, places)
    }

    @Test fun startFocusAnswersOnce() {
        val intent = Intent().putExtra(MainActivity.EXTRA_START_FOCUS, "true")
        assertTrue(takeStartFocus(intent))
        assertFalse(takeStartFocus(intent))
    }

    @Test fun reopeningFromRecentsStartsNothing() {
        val intent = Intent().putExtra(MainActivity.EXTRA_START_FOCUS, "true").addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertFalse(takeStartFocus(intent))
    }

    @Test fun theClockIconOpensTheClockButNotFromRecents() {
        val intent = Intent(Intent.ACTION_MAIN).setClassName(context.packageName, MainActivity.CLOCK_ENTRY)
        assertTrue(fromClock(intent))
        assertFalse(fromClock(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)))
        assertFalse(fromClock(Intent(context, MainActivity::class.java)))
        val info = context.packageManager.getActivityInfo(android.content.ComponentName(context.packageName, MainActivity.CLOCK_ENTRY), 0)
        assertEquals(MainActivity::class.java.name, info.targetActivity)
    }
}
