package app.pokeplan.ui.base

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WebAddressTest {
    @Test fun aBareAddressOpensOverHttps() {
        assertEquals("https://example.com/adobo", webAddress(" example.com/adobo "))
        assertEquals("https://example.com", webAddress("http://example.com"))
    }

    @Test fun wordsAndOtherSchemesAreRefused() {
        assertNull(webAddress("chicken adobo"))
        assertNull(webAddress("adobo"))
        assertNull(webAddress("file:///sdcard/x.html"))
        assertNull(webAddress("https://me:secret@example.com"))
    }
}
