package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import org.junit.jupiter.api.Test

import org.junit.jupiter.api.Assertions.assertEquals
import org.polyfrost.oneconfig.internal.legacy.LegacyOptionsFormat.toLegacyLine
import org.polyfrost.oneconfig.internal.legacy.LegacyOptionsFormat.toModernLine

class LegacyOptionsFormatTest {

    @Test
    fun keysRoundTrip() {
        roundTrips("key_key.forward:17", "key_key.forward:key.keyboard.w")
        roundTrips("key_key.chat:0", "key_key.chat:key.keyboard.unknown")
        roundTrips("key_key.attack:-100", "key_key.attack:key.mouse.left")
        roundTrips("key_key.pickItem:-98", "key_key.pickItem:key.mouse.middle")
        roundTrips("key_key.sneak:-97", "key_key.sneak:key.mouse.4")
        roundTrips("key_key.drop:-93", "key_key.drop:key.mouse.8")
        roundTrips("key_mod:key.zoom:44", "key_mod:key.zoom:key.keyboard.z")
        assertEquals("key_key.forward:17", toModernLine("key_key.forward:17", 1445), "numeric before named keys")
    }

    @Test
    fun languageRoundTrips() {
        roundTrips("lang:en_US", "lang:en_us")
        assertEquals("lang:en_US", toModernLine("lang:en_US", 815), "kept before lowercase languages")
    }

    @Test
    fun ambientOcclusionBecomesBoolean() {
        assertEquals("ao:true", toModernLine("ao:2", MODERN))
        assertEquals("ao:false", toModernLine("ao:0", MODERN))
        assertEquals("ao:2", toModernLine("ao:2", 3213))
    }

    @Test
    fun cloudsDropTheirQuotes() {
        assertEquals("renderClouds:fast", toLegacyLine("renderClouds:\"fast\""))
    }

    private companion object {
        private const val MODERN = 3955
        // 1.21.1, past every options fix

        private fun roundTrips(legacy: String, modern: String) {
            assertEquals(modern, toModernLine(legacy, MODERN))
            assertEquals(legacy, toLegacyLine(modern))
        }
    }
}
*///?}
