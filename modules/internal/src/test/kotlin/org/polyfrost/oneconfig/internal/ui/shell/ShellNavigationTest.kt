package org.polyfrost.oneconfig.internal.ui.shell

import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModsGraph

class ShellNavigationTest {
    private val shell = ShellController()
    private val navigation = shell.navigation.apply { attach(host()) }
    private val modsTab get() = navigation.selectedCategory(MODS_PAGE_KEY)

    private fun host() = NavHostController().apply {
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = ModsGraph) {
            composable<ModsGraph> { }
            composable<ModConfigRoute> { }
        }
    }

    private fun open(route: Any) = navigation.navigate(route, animate = false)

    @Test
    fun backFromAModKeepsTheModsTab() {
        navigation.switchCategory(MODS_PAGE_KEY, "QOL")
        open(ModConfigRoute("mod"))
        navigation.back()
        assertEquals(ModsGraph, navigation.currentRoute)
        assertEquals("QOL", modsTab)
    }

    @Test
    fun switchingTheModsTabAddsNoBackStep() {
        navigation.switchCategory(MODS_PAGE_KEY, "QOL")
        navigation.switchCategory(MODS_PAGE_KEY, "HUD")
        assertFalse(navigation.canGoBack())
    }

    @Test
    fun goingToModsAgainOpensAllAndBackStillRestoresTheOlderTab() {
        navigation.switchCategory(MODS_PAGE_KEY, "QOL")
        open(ModConfigRoute("mod"))
        open(ModsGraph)
        assertNull(modsTab)
        navigation.back()
        navigation.back()
        assertEquals("QOL", modsTab)
        navigation.forward()
        navigation.forward()
        assertEquals(ModsGraph, navigation.currentRoute)
        assertNull(modsTab)
    }

    @Test
    fun reopeningTheMenuOnAModKeepsTheModsTabBehindIt() {
        navigation.switchCategory(MODS_PAGE_KEY, "QOL")
        navigation.attach(host(), restoring = true)
        assertEquals("QOL", modsTab)
        navigation.navigate(ModConfigRoute("mod"), clearSearch = false, animate = false)
        open(ModsGraph)
        assertNull(modsTab)
        navigation.back()
        navigation.back()
        assertEquals("QOL", modsTab)
    }

    @Test
    fun openingTheMenuFreshOpensAll() {
        navigation.switchCategory(MODS_PAGE_KEY, "QOL")
        navigation.attach(host())
        assertNull(modsTab)
        open(ModConfigRoute("mod"))
        navigation.back()
        assertNull(modsTab)
    }

    @Test
    fun openingTheMenuOnAnotherPageForgetsTheTabItWasClosedOn() {
        navigation.switchCategory(MODS_PAGE_KEY, "QOL")
        shell.transitions.beginOpening()
        open(ModConfigRoute("mod"))
        shell.transitions.finishOpening()
        navigation.back()
        assertEquals(ModsGraph, navigation.currentRoute)
        assertNull(modsTab)
    }

    @Test
    fun openingAQuickSearchResultForgetsTheTabTheMenuWasClosedOn() {
        navigation.switchCategory(MODS_PAGE_KEY, "QOL")
        shell.layout.updateMinimal(true)
        open(ModConfigRoute("mod"))
        navigation.back()
        assertEquals(ModsGraph, navigation.currentRoute)
        assertNull(modsTab)
    }

    @Test
    fun settingsTabsStillAddABackStep() {
        open(ModConfigRoute("mod"))
        navigation.selectCategory("mod", "General")
        navigation.selectCategory("mod", "Colors")
        navigation.back()
        assertEquals("General", navigation.selectedCategory("mod"))
        assertTrue(navigation.canGoBack())
    }
}
