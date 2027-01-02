package org.polyfrost.oneconfig.internal.ui.search

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.internal.ui.search.searchMatches

class SearchMatchesTest {
    @Test
    fun fuzzyMatchesCamelCaseWords() {
        assertTrue(searchMatches("PolyNametag", "nametags", 2))
        assertTrue(searchMatches("PolyNametag", "nametag", 2))
        assertTrue(searchMatches("My PolyNametag Settings", "polynametags", 2))
        assertFalse(searchMatches("PolyNametag", "sprint", 2))
        assertTrue(searchMatches("FPSCounter", "countr", 2))
        assertFalse(searchMatches("PolyNametag", "play", 2))
        assertFalse(searchMatches("FPSCounter", "fly", 2))
    }
    @Test
    fun shortQueriesOnlyTolerateSwappedLetters() {
        assertTrue(searchMatches("HUD Editor", "hdu", 2))
        assertFalse(searchMatches("Field of view for zoom", "fov", 2))
        assertFalse(searchMatches("Show this and that", "hud", 2))
    }

    @Test
    fun mediumQueriesTolerateOneTypo() {
        assertTrue(searchMatches("Keybind", "keybnd", 2))
        assertTrue(searchMatches("Chat Heads", "chta", 2))
        assertFalse(searchMatches("Keybind", "kybnd", 2))
    }

    @Test
    fun longQueriesTolerateConfiguredDistance() {
        assertTrue(searchMatches("Notifications", "notifcatins", 2))
        assertFalse(searchMatches("Notifications", "notifcatins", 1))
    }

    @Test
    fun zeroDistanceOnlyMatchesSubstrings() {
        assertTrue(searchMatches("HUD Editor", "edit", 0))
        assertFalse(searchMatches("HUD Editor", "hdu", 0))
    }
}
