package org.polyfrost.oneconfig.internal.ui.screens

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge.PendingTask.Kind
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
    fun aProfileWithTheModsOnNowCanStillBringBackItsLooks() {
        val plain = HotwireBridge.Profile("plain", emptyList(), emptyList(), packs = false, shader = false)
        val packs = HotwireBridge.Profile("packs", emptyList(), emptyList(), packs = true, shader = false)
        assertTrue(plain.offersSwitch(current = "packs", loaded = "packs"))
        assertFalse(plain.offersSwitch(current = "plain", loaded = null))
        assertTrue(packs.offersSwitch(current = "packs", loaded = "plain"))
        // Hotwire keeps the looks of the profile it switched to last up to date, so there is nothing to bring back
        assertFalse(packs.offersSwitch(current = "packs", loaded = "packs"))
    }

    @Test
    fun onlyTheTaskHotwireWouldUndoCanBeUndone() {
        val older = HotwireBridge.PendingTask("a", "Alpha", Kind.Revertable)
        val update = HotwireBridge.PendingTask("a", "Alpha", Kind.Update)
        val copied = HotwireBridge.PendingTask("a", "Alpha", Kind.Copied)
        val other = HotwireBridge.PendingTask("b", "Beta", Kind.Copied)
        assertEquals(listOf(older, update, other), listOf(older, update, copied, other).undoable())
    }

    @Test
    fun aProfileNameThatOnlyDiffersInWhatHotwireDropsIsTheSameProfile() {
        assertEquals("PvP", savedProfileName(" #PvP "))
        assertEquals("PvP", savedProfileName("@ PvP"))
        assertEquals("A-B", savedProfileName("A=B"))
        assertEquals("", savedProfileName("#"))
        // Hotwire keeps a profile per line, so the rest of a pasted one would be read as a profile of its own
        assertEquals("Other PvP", savedProfileName("Other\nPvP\r\n"))
    }
}
