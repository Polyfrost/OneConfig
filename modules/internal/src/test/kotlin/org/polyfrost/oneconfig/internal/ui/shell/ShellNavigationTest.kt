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
import org.polyfrost.oneconfig.api.ui.v1.OneConfigScreenOptions
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModsGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ProfilesGraph

class ShellNavigationTest {
    private val host = host()
    private val shell = ShellController()
    private val navigation = shell.navigation.apply { attach(host) }
    private val page get() = host.currentBackStackEntry!!.id
    private val pageTab get() = navigation.pageTab(page)

    private fun host() = NavHostController().apply {
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = ModsGraph) {
            composable<ModsGraph> { }
            composable<ModConfigRoute> { }
            composable<ProfilesGraph> { }
        }
    }

    private fun open(route: Any) = navigation.navigate(route, animate = false)

    private fun leaveFor(route: Any) {
        val left = page
        open(route)
        navigation.forgetPageTab(left)
    }

    @Test
    fun backFromAModKeepsTheModsTab() {
        navigation.selectPageTab(page, "QOL")
        leaveFor(ModConfigRoute("mod"))
        navigation.back()
        assertEquals(ModsGraph, navigation.currentRoute)
        assertEquals("QOL", pageTab)
    }

    @Test
    fun backToProfilesKeepsItsTabAndNotTheOneOfMods() {
        navigation.selectPageTab(page, "QOL")
        leaveFor(ProfilesGraph)
        assertNull(pageTab)
        navigation.selectPageTab(page, "Favorited")
        leaveFor(ModConfigRoute("mod"))
        navigation.back()
        assertEquals("Favorited", pageTab)
        navigation.back()
        assertEquals("QOL", pageTab)
    }

    @Test
    fun goingToModsAgainOpensAllAndBackStillRestoresTheOlderTab() {
        navigation.selectPageTab(page, "QOL")
        leaveFor(ModConfigRoute("mod"))
        open(ModsGraph)
        assertNull(pageTab)
        navigation.selectPageTab(page, "HUD")
        navigation.back()
        navigation.back()
        assertEquals("QOL", pageTab)
        navigation.forward()
        navigation.forward()
        assertEquals(ModsGraph, navigation.currentRoute)
        assertEquals("HUD", pageTab)
    }

    @Test
    fun aPageThatWasReplacedByQuickSearchComesBackOnAll() {
        navigation.selectPageTab(page, "QOL")
        navigation.forgetPageTab(page)
        open(ModConfigRoute("mod"))
        navigation.back()
        assertNull(pageTab)
    }

    @Test
    fun anotherScreenAttachingKeepsTheTabOfThePageStillShown() {
        navigation.selectPageTab(page, "QOL")
        navigation.attach(host())
        navigation.attach(host)
        assertEquals("QOL", pageTab)
    }

    @Test
    fun aModOpenedInANewSessionGoesBackToMods() {
        open(ModConfigRoute("old"))
        open(ModConfigRoute("mod"))
        navigation.startSession()
        assertEquals(ModConfigRoute("mod"), navigation.currentRoute)
        navigation.back()
        assertEquals(ModsGraph, navigation.currentRoute)
        assertFalse(navigation.canGoBack())
    }

    @Test
    fun aModOpenedWithoutTheSidebarHasNoWayToMods() {
        shell.layout.updateOptions(OneConfigScreenOptions.MINIMAL)
        open(ModConfigRoute("mod"))
        navigation.startSession()
        assertFalse(navigation.canGoBack())
    }

    @Test
    fun modsOpenedInANewSessionHasNoHistory() {
        open(ModConfigRoute("old"))
        open(ModsGraph)
        navigation.selectPageTab(page, "QOL")
        navigation.startSession()
        assertFalse(navigation.canGoBack())
        assertFalse(navigation.canGoForward())
        assertEquals("QOL", pageTab)
        leaveFor(ModConfigRoute("mod"))
        navigation.back()
        assertEquals("QOL", pageTab)
    }

    @Test
    fun aModOpenedFromAnotherModGoesBackToThatMod() {
        open(ModConfigRoute("first"))
        open(ModConfigRoute("second"))
        navigation.back()
        assertEquals(ModConfigRoute("first"), navigation.currentRoute)
        navigation.back()
        assertEquals(ModsGraph, navigation.currentRoute)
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
