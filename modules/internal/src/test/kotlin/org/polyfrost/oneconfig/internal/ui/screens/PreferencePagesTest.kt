package org.polyfrost.oneconfig.internal.ui.screens

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.internal.ui.search.SETTINGS_PAGE
import org.polyfrost.oneconfig.internal.ui.search.sections

class PreferencePagesTest {
    private fun tree(vararg ids: String) = Tree.tree("oneconfig.json").apply {
        ids.forEach { put(Properties.simple(it, it, "", true)) }
    }

    private fun Tree.shown() = sections.orEmpty().values.flatten().map { it.id }

    @Test
    fun everyOptionIsOnExactlyOnePage() {
        val tree = tree("pauseGame", "hideHudInMenu", "restoreHudEditor", "newOption")
        assertEquals(listOf("pauseGame", "newOption"), menuPage(tree).shown())
        assertEquals(listOf("hideHudInMenu", "restoreHudEditor"), hudPage(tree).shown())
    }

    @Test
    fun searchOpensAnOptionOnThePageItIsOn() {
        val tree = tree("pauseGame", "hudFirst", "hudUndoKeybind")
        tree.getProp("hudUndoKeybind")?.addMetadata("keybindsPageOnly", true)
        markPreferences(tree)
        assertEquals(
            listOf("oneconfig:preferences", "oneconfig:huds", "oneconfig:keybinds"),
            listOf("pauseGame", "hudFirst", "hudUndoKeybind").map { tree.getProp(it)?.getMetadata<String>(SETTINGS_PAGE) },
        )
    }
}
