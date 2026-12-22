package org.polyfrost.oneconfig.internal.ui.shell

import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModsGraph

class ShellNavigationTest {
    private val host = host()
    private val navigation = ShellController().navigation.apply { attach(host) }
    private val page get() = host.currentBackStackEntry!!.id
    private val modsTab get() = navigation.modsTab(page)

    private fun host() = NavHostController().apply {
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = ModsGraph) {
            composable<ModsGraph> { }
            composable<ModConfigRoute> { }
        }
    }

    private fun open(route: Any) = navigation.navigate(route, animate = false)

    private fun leaveModsFor(route: Any) {
        val mods = page
        open(route)
        navigation.forgetModsTab(mods)
    }

    @Test
    fun backFromAModKeepsTheModsTab() {
        navigation.selectModsTab(page, "QOL")
        leaveModsFor(ModConfigRoute("mod"))
        navigation.back()
        assertEquals(ModsGraph, navigation.currentRoute)
        assertEquals("QOL", modsTab)
    }

    @Test
    fun goingToModsAgainOpensAllAndBackStillRestoresTheOlderTab() {
        navigation.selectModsTab(page, "QOL")
        leaveModsFor(ModConfigRoute("mod"))
        open(ModsGraph)
        assertNull(modsTab)
        navigation.selectModsTab(page, "HUD")
        navigation.back()
        navigation.back()
        assertEquals("QOL", modsTab)
        navigation.forward()
        navigation.forward()
        assertEquals(ModsGraph, navigation.currentRoute)
        assertEquals("HUD", modsTab)
    }

    @Test
    fun aPageThatWasReplacedByQuickSearchComesBackOnAll() {
        navigation.selectModsTab(page, "QOL")
        navigation.forgetModsTab(page)
        open(ModConfigRoute("mod"))
        navigation.back()
        assertNull(modsTab)
    }

    @Test
    fun anotherScreenAttachingKeepsTheTabOfThePageStillShown() {
        navigation.selectModsTab(page, "QOL")
        navigation.attach(host())
        navigation.attach(host)
        assertEquals("QOL", modsTab)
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
