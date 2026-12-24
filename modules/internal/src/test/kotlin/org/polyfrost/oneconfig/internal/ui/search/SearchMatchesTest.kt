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
}
