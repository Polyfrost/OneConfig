package org.polyfrost.oneconfig.internal.compat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.IOException

/**
 * Hotwire isn't there when tests run, which is the same to these calls as an update that took its classes away.
 */
class HotwireInternalsTest {

    @Test
    fun missingClassesGiveTheFallback() {
        assertEquals(true, askHotwireInternals(true) { choicesMade() })
        assertEquals("none", askHotwireInternals("none") { loadedProfile() })
        assertEquals(setOf("none"), askHotwireInternals(setOf("none")) { greyedOutSettings() })
    }

    @Test
    fun checkedExceptionsGiveTheFallback() {
        assertEquals("none", askHotwireInternals("none") { throw IOException() })
    }
}
