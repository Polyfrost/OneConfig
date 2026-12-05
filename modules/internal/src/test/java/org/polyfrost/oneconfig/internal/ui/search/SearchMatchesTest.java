package org.polyfrost.oneconfig.internal.ui.search;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchMatchesTest {
    @Test
    void fuzzyMatchesCamelCaseWords() {
        assertTrue(DefaultSearchProviderKt.searchMatches("PolyNametag", "nametags", 2));
        assertTrue(DefaultSearchProviderKt.searchMatches("PolyNametag", "nametag", 2));
        assertTrue(DefaultSearchProviderKt.searchMatches("My PolyNametag Settings", "polynametags", 2));
        assertFalse(DefaultSearchProviderKt.searchMatches("PolyNametag", "sprint", 2));
        assertTrue(DefaultSearchProviderKt.searchMatches("FPSCounter", "countr", 2));
        assertFalse(DefaultSearchProviderKt.searchMatches("PolyNametag", "play", 2));
        assertFalse(DefaultSearchProviderKt.searchMatches("FPSCounter", "fly", 2));
    }

    @Test
    void shortQueriesOnlyTolerateSwappedLetters() {
        assertTrue(DefaultSearchProviderKt.searchMatches("HUD Editor", "hdu", 2));
        assertFalse(DefaultSearchProviderKt.searchMatches("Field of view for zoom", "fov", 2));
        assertFalse(DefaultSearchProviderKt.searchMatches("Show this and that", "hud", 2));
    }

    @Test
    void mediumQueriesTolerateOneTypo() {
        assertTrue(DefaultSearchProviderKt.searchMatches("Keybind", "keybnd", 2));
        assertTrue(DefaultSearchProviderKt.searchMatches("Chat Heads", "chta", 2));
        assertFalse(DefaultSearchProviderKt.searchMatches("Keybind", "kybnd", 2));
    }

    @Test
    void longQueriesTolerateConfiguredDistance() {
        assertTrue(DefaultSearchProviderKt.searchMatches("Notifications", "notifcatins", 2));
        assertFalse(DefaultSearchProviderKt.searchMatches("Notifications", "notifcatins", 1));
    }

    @Test
    void zeroDistanceOnlyMatchesSubstrings() {
        assertTrue(DefaultSearchProviderKt.searchMatches("HUD Editor", "edit", 0));
        assertFalse(DefaultSearchProviderKt.searchMatches("HUD Editor", "hdu", 0));
    }
}
