package org.polyfrost.oneconfig.internal.ui.navigation

import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText

data class NavigationRoute(
    val id: String,
    val icon: String,
    val route: Any,
)

class NavigationGroup(
    val id: String,
    val title: PageText?,
    vararg val routes: NavigationRoute
)

private const val MAIN_SECTION = "oneconfig:main"
private const val ADDED_SECTION = "oneconfig:added_by_mods"

private val sharedGroups = setOf(PageGroup.MODS_AND_OPTIONS, PageGroup.PERSONALIZATION, PageGroup.ONECONFIG, PageGroup.ACCOUNT)

private fun OneConfigPage.sectionId(): String = when {
    this is BuiltinPage && !fromMod -> MAIN_SECTION
    group in sharedGroups -> ADDED_SECTION
    else -> group.id
}

/** OneConfig's own pages, then the groups mods made, then pages mods put in OneConfig's groups */
val NavigationGroups: List<NavigationGroup>
    get() {
        val account = accountPage()
        return registeredPages()
            .filter { it.showInSidebar && !it.inSettings && it !== account }
            .groupBy { it.sectionId() }
            .map { (id, pages) ->
                val title = when (id) {
                    MAIN_SECTION -> null
                    ADDED_SECTION -> PageText.translatable("oneconfig.sidebar.added_by_mods", "Added by mods")
                    else -> pages.first().group.title
                }
                NavigationGroup(
                    id,
                    title,
                    *pages.map { NavigationRoute(it.id.substringAfter(':'), it.icon, pageRoute(it)) }.toTypedArray(),
                )
            }
            .sortedBy {
                when (it.id) {
                    MAIN_SECTION -> 0
                    ADDED_SECTION -> 2
                    else -> 1
                }
            }
    }
