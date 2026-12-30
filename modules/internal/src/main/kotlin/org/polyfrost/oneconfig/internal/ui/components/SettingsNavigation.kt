package org.polyfrost.oneconfig.internal.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.delay
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.NavItem
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.SectionHeader
import org.polyfrost.design.ui.components.SectionHeaderDefaults
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.internal.ui.navigation.aboutPages
import org.polyfrost.oneconfig.internal.ui.navigation.addedByMod
import org.polyfrost.oneconfig.internal.ui.navigation.currentPage
import org.polyfrost.oneconfig.internal.ui.navigation.filtersItself
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModsGraph
import org.polyfrost.oneconfig.internal.ui.navigation.inAbout
import org.polyfrost.oneconfig.internal.ui.navigation.inSettings
import org.polyfrost.oneconfig.internal.ui.navigation.pageRoute
import org.polyfrost.oneconfig.internal.ui.navigation.registeredPages
import org.polyfrost.oneconfig.internal.ui.navigation.settingsPages
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.LocalShellNavController
import org.polyfrost.oneconfig.internal.ui.shell.ShellController

/** Whether Settings is open, which has a sidebar of its own */
@Composable
internal fun showsSettingsSidebar(): Boolean {
    val entry by LocalShellNavController.current.currentBackStackEntryAsState()
    return LocalShell.current.layout.options.sidebar && entry.currentPage()?.inSettings == true
}

/** Whether the open page of Settings is showing what was found on all of them instead of itself */
@Composable
internal fun showsSettingsSearch(): Boolean {
    val page = LocalShellNavController.current.currentBackStackEntryAsState().value.currentPage() ?: return false
    return page.inSettings && !page.filtersItself && LocalShell.current.search.query.isNotBlank()
}

/** The sidebar of Settings: the way back, a search field and the pages, which stay where they are whatever is open */
@Composable
internal fun SettingsNavigation(modifier: Modifier = Modifier) {
    val shell = LocalShell.current
    val entry by LocalShellNavController.current.currentBackStackEntryAsState()
    val searching = showsSettingsSearch()
    val open = entry.currentPage()?.takeUnless { searching }
    // marked first, as building a page takes one long frame that would hold the highlight back
    var clicked by remember { mutableStateOf<OneConfigPage?>(null) }
    val current = clicked ?: open
    LaunchedEffect(clicked) {
        val page = clicked ?: return@LaunchedEffect
        delay(HIGHLIGHT_LEAD_MILLIS)
        shell.openPage(pageRoute(page))
        withFrameNanos { }
        clicked = null
    }
    val (added, own) = settingsPages().partition { it.addedByMod }
    val about = aboutPages()
    Column(modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        NavItem(false, PageGroup.SETTINGS.title.resolve(), { shell.leaveSettings() }, Modifier.width(SidebarEntryWidth), icon = "left-arrow")
        GlobalSearchBar(
            leading = { Icon("search", color = LocalTheme.current.textColorSecondary, modifier = Modifier.width(15.dp)) },
            modifier = Modifier.padding(top = 8.dp, bottom = 10.dp).width(SidebarEntryWidth),
            size = ControlSize.Regular,
        )
        ScrollContainer(rememberScrollState(), Modifier.fillMaxWidth().weight(1f), fadingEdges = true) {
            Column(
                Modifier.padding(start = (SidebarWidth - SidebarEntryWidth) / 2, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                own.forEach { SettingsEntry(it.title.resolve(), it.icon, it.id == current?.id) { clicked = it } }
                about.firstOrNull()?.let { first ->
                    SettingsEntry(translated("oneconfig.settings.whats_new", "What's New"), "star", current?.inAbout == true) { clicked = first }
                }
                if (added.isNotEmpty()) {
                    SectionHeader(
                        translated("oneconfig.sidebar.added_by_mods", "Added by mods"),
                        Modifier.width(SidebarEntryWidth),
                        contentPadding = PaddingValues(start = 12.dp, top = 10.dp, bottom = 2.dp),
                        textStyle = SectionHeaderDefaults.labelStyle,
                        color = LocalTheme.current.textColorSecondary,
                    )
                    added.forEach { SettingsEntry(it.title.resolve(), it.icon, it.id == current?.id) { clicked = it } }
                }
            }
        }
    }
}

@Composable
private fun SettingsEntry(label: String, icon: String, selected: Boolean, onSelect: () -> Unit) {
    NavItem(selected, label, onSelect, Modifier.width(SidebarEntryWidth), icon = icon)
}

/** Changelog and Credits are one entry in the sidebar, so their page has the switch between them */
@Composable
internal fun AboutTabs(modifier: Modifier = Modifier) {
    val current = LocalShellNavController.current.currentBackStackEntryAsState().value.currentPage() ?: return
    if (!current.inAbout) return
    val shell = LocalShell.current
    val pages = aboutPages()
    TabStrip(
        pages.map { StripTab(it.id, it.title.resolve()) },
        current.id,
        { id -> pages.firstOrNull { it.id == id }?.let { shell.openPage(pageRoute(it)) } },
        modifier,
    )
}

private const val HIGHLIGHT_LEAD_MILLIS = 40L

private fun ShellController.leaveSettings() {
    val inside = registeredPages().filter { it.inSettings }.map(::pageRoute)
    search.clear()
    navigation.navigate(navigation.lastRouteOutside { it in inside } ?: ModsGraph)
}
