package org.polyfrost.oneconfig.internal.ui.screens

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import java.util.UUID

class HotwireTest {
    @Test
    fun noMoreModsArePickedThanASwitchTakes() {
        val picked = mutableSetOf("a", "b")
        assertFalse(picked.pick("c", most = 2))
        assertTrue(picked.pick("a", most = 2))
        assertTrue(picked.pick("c", most = 2))
        assertEquals(setOf("b", "c"), picked)
    }

    @Test
    fun aModThatDiffersTwiceFromAnotherPlayerCountsOnce() {
        val mine = listOf(
            HotwireBridge.ModState("same", "Same", "1", null, on = true, switchable = true),
            HotwireBridge.ModState("both", "Both", "1", null, on = true, switchable = true),
        ).associateBy { it.id }
        val theirs = HotwireBridge.OtherPlayer(
            UUID.randomUUID(),
            "Alex",
            sharing = true,
            listOf(
                HotwireBridge.OtherPlayer.Mod("same", on = true, version = "1", project = "p"),
                // off for them and at another version
                HotwireBridge.OtherPlayer.Mod("both", on = false, version = "2", project = "p"),
                HotwireBridge.OtherPlayer.Mod("new", on = true, version = "1", project = ""),
            ),
        )
        val differences = ModDifferences(theirs, mine)
        assertEquals(listOf("both"), differences.toTurnOff.map { it.id })
        assertEquals(listOf("both"), differences.otherVersion.map { it.id })
        assertEquals(listOf("new"), differences.notOnModrinth.map { it.id })
        assertEquals(2, differences.count)
        // Hotwire's match neither changes versions nor adds what isn't on Modrinth
        assertEquals(1, differences.matchable)
    }

    @Test
    fun aProfileThatOnlyMatchesTheModsOnNowCanStillBeSwitchedTo() {
        fun profile(active: Boolean) = HotwireBridge.Profile("a", emptyList(), emptyList(), packs = false, shader = false, active)
        assertTrue(profile(active = false).offersSwitch(current = "b"))
        assertTrue(profile(active = false).offersSwitch(current = "a"))
        assertTrue(profile(active = true).offersSwitch(current = null))
        assertFalse(profile(active = true).offersSwitch(current = "a"))
    }

    @Test
    fun onlyACacheLimitHotwireTakesCanBeSet() {
        assertEquals(16, cacheLimit("16"))
        assertEquals(1024, cacheLimit(" 1024 "))
        // Hotwire would move these to the nearest limit it takes, without saying so
        assertNull(cacheLimit("15"))
        assertNull(cacheLimit("1025"))
        assertNull(cacheLimit(""))
    }
}
