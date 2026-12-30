package org.polyfrost.oneconfig.internal.ui.navigation

import androidx.compose.runtime.Composable
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText
import org.polyfrost.oneconfig.internal.ui.navigation.graph.PreferencesGraph

class SidebarSectionsTest {
    private val added = mutableListOf<String>()

    private fun page(id: String, group: PageGroup, shown: Boolean = true) {
        added += id
        OneConfigPages.register(object : OneConfigPage(id, PageText.literal(id), "cog", group) {
            override val showInSidebar: Boolean get() = shown

            @Composable
            override fun Content() = Unit
        })
    }

    private fun sections() = NavigationGroups.map { group -> group.id.substringAfter(':') to group.routes.map { it.id } }

    @AfterEach
    fun removePages() = added.forEach { OneConfigPages.unregister(it) }

    @Test
    fun ownPagesComeFirstAndPagesFromModsLast() {
        page("a:shared", PageGroup.MODS_AND_OPTIONS)
        page("a:look", PageGroup.PERSONALIZATION)
        page("a:own", PageGroup.create("a:group", PageText.literal("A"), 9000))
        page("a:hidden", PageGroup.MODS_AND_OPTIONS, shown = false)
        assertEquals(
            listOf(
                "mods_and_options" to listOf("mods", "profiles", "keybinds"),
                "personalization" to listOf("themes"),
                "group" to listOf("own"),
                "added_by_mods" to listOf("shared", "look"),
            ),
            sections(),
        )
    }

    @Test
    fun everySidebarSectionHasAHeading() {
        page("a:shared", PageGroup.MODS_AND_OPTIONS)
        assertEquals(listOf("Mods & Options", "Personalization", "Added by mods"), sidebarSections().map { it.title })
    }

    @Test
    fun settingsPagesAreNotSidebarEntries() {
        // mods built against an older OneConfig make the group themselves
        page("a:options", PageGroup.create("oneconfig:settings", PageText.literal("A"), 400))
        assertEquals(listOf("a:options", "oneconfig:preferences", "oneconfig:huds"), settingsPages().map { it.id })
        // a page that does not say where it goes is listed last, so Settings opens on one of its own
        assertEquals(listOf("a:options"), settingsPages().filter { it.addedByMod }.map { it.id })
        assertEquals(PreferencesGraph, settingsRoute())
        assertEquals(listOf("mods_and_options", "personalization"), sections().map { it.first })
    }

    @Test
    fun changelogAndCreditsAreInSettingsInsteadOfTheSidebar() {
        assertEquals(listOf("oneconfig:changelog", "oneconfig:credits"), aboutPages().map { it.id })
        assertEquals(listOf("mods", "profiles", "keybinds", "themes"), sections().flatMap { it.second })
    }

    @Test
    fun onlyTheFirstAccountPageGoesOnThePlayerHead() {
        page("a:wardrobe", PageGroup.ACCOUNT)
        page("b:second", PageGroup.ACCOUNT)
        assertEquals("a:wardrobe", accountPage()?.id)
        assertEquals("added_by_mods" to listOf("second"), sections().last())
    }
}
