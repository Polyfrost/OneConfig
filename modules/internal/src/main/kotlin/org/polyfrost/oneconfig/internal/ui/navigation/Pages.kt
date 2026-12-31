package org.polyfrost.oneconfig.internal.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.ui.v1.page.ModConfigTarget
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText
import org.polyfrost.oneconfig.internal.ui.components.ContentSlide.SwappedPage
import org.polyfrost.oneconfig.internal.ui.components.resolve
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ChangeLogGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.CreditsGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.HotwireAddRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.HotwireGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.KeybindsGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModsGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.PreferencesGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ProfilesGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ThemesGraph
import org.polyfrost.oneconfig.internal.ui.screens.Changelog
import org.polyfrost.oneconfig.internal.ui.screens.Credits
import org.polyfrost.oneconfig.internal.ui.screens.Hotwire
import org.polyfrost.oneconfig.internal.ui.screens.HudPreferences
import org.polyfrost.oneconfig.internal.ui.screens.Keybinds
import org.polyfrost.oneconfig.internal.ui.screens.Mods
import org.polyfrost.oneconfig.internal.ui.screens.Preferences
import org.polyfrost.oneconfig.internal.ui.screens.Profiles
import org.polyfrost.oneconfig.internal.ui.screens.SettingsPage
import org.polyfrost.oneconfig.internal.ui.screens.Themes
import org.polyfrost.oneconfig.internal.ui.screens.isHotwireInstalled
import org.polyfrost.oneconfig.internal.ui.search.SETTINGS_PAGE
import org.polyfrost.oneconfig.internal.ui.search.SearchCorpus
import org.polyfrost.oneconfig.internal.ui.search.SearchDocument
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Serializable
data class PageRoute(val pageId: String)

internal class BuiltinPage(
    key: String,
    englishTitle: String,
    icon: String,
    group: PageGroup,
    override val order: Int,
    val route: Any,
    val fromMod: Boolean = false,
    private val content: @Composable () -> Unit,
) : OneConfigPage(
    "oneconfig:$key",
    PageText.translatable("oneconfig.page.$key.title", englishTitle),
    icon,
    group,
) {
    override val searchPlaceholder: PageText =
        PageText.translatable("oneconfig.page.$key.search", "Filter ${englishTitle.lowercase(Locale.ROOT)}")

    @Composable
    override fun Content() = content()
}

/** The page of Settings with the options for every HUD, which needs no graph as nothing opens from it */
internal val HudPreferencesRoute = PageRoute("oneconfig:huds")

object BuiltinPages {
    internal val all: List<BuiltinPage> = listOfNotNull(
        BuiltinPage("mods", "Mods", "settings", PageGroup.MODS_AND_OPTIONS, 100, ModsGraph) { Mods() },
        BuiltinPage("profiles", "Profiles", "profiles", PageGroup.MODS_AND_OPTIONS, 200, ProfilesGraph) { Profiles() },
        BuiltinPage("keybinds", "Keybinds", "keyboard", PageGroup.MODS_AND_OPTIONS, 300, KeybindsGraph) { Keybinds() },
        // the Hotwire page only does anything with Hotwire installed
        BuiltinPage("hotwire", "Hotwire", "lightning-01", PageGroup.MODS_AND_OPTIONS, 400, HotwireGraph, fromMod = true) { Hotwire() }
            .takeIf { isHotwireInstalled },
        BuiltinPage("themes", "Themes", "paintbrush", PageGroup.MODS_AND_OPTIONS, 350, ThemesGraph) { Themes() },
        BuiltinPage("preferences", "OneConfig Menu", "grid", PageGroup.SETTINGS, 200, PreferencesGraph) { Preferences() },
        BuiltinPage("huds", "HUDs", "hud", PageGroup.SETTINGS, 250, HudPreferencesRoute) { HudPreferences() },
        BuiltinPage("changelog", "Changelog", "refresh", PageGroup.ONECONFIG, 100, ChangeLogGraph) { Changelog() },
        BuiltinPage("credits", "Credits", "star", PageGroup.ONECONFIG, 200, CreditsGraph) { Credits() },
    )

    @Volatile
    private var registered = false

    @JvmStatic
    fun register() {
        if (registered) return
        synchronized(this) {
            if (registered) return
            for (page in all) {
                val existing = OneConfigPages.byId(page.id)
                if (existing === page) continue
                if (existing != null) {
                    LOGGER.warn("Replacing page {} from {} with the built-in OneConfig page because the oneconfig namespace is reserved", page.id, existing.javaClass.name)
                    OneConfigPages.unregister(page.id)
                }
                OneConfigPages.register(page)
            }
            registered = true
        }
    }
}

private val LOGGER = LogManager.getLogger("OneConfig/UI")

fun registeredPages(): List<OneConfigPage> {
    BuiltinPages.register()
    return OneConfigPages.all()
}

fun pageRoute(page: OneConfigPage): Any = (page as? BuiltinPage)?.route ?: PageRoute(page.id)

fun resolveOpenTarget(target: Any?): Any? = when (target) {
    is String -> {
        BuiltinPages.register()
        OneConfigPages.byId(target)?.let(::pageRoute) ?: run {
            LOGGER.error("Cannot open unknown OneConfig page {}, opening the mods page instead", target)
            ModsGraph
        }
    }
    is OneConfigPage -> {
        BuiltinPages.register()
        val registered = OneConfigPages.byId(target.id)
        when {
            registered === target -> pageRoute(target)
            registered != null -> {
                LOGGER.warn("OneConfig page {} was opened through an instance that is not the registered one, opening the registered page", target.id)
                pageRoute(registered)
            }
            else -> {
                LOGGER.error("Cannot open OneConfig page {} because it is not registered, opening the mods page instead", target.id)
                ModsGraph
            }
        }
    }
    is ModConfigTarget -> ModConfigRoute(target.modId, target.category)
    else -> target
}

object PageArguments {
    private class Delivery(val pageId: String, val argument: Any) {
        val offeredAt: Long = System.nanoTime()
    }

    private val PENDING_TTL_NANOS = TimeUnit.SECONDS.toNanos(10)

    private var revision by mutableIntStateOf(0)

    @Volatile
    private var pending: Delivery? = null

    private val retained = ConcurrentHashMap<String, Delivery>()
    private val live = ConcurrentHashMap<String, Int>()
    private val scope = ThreadLocal<String?>()

    fun offer(pageId: String, argument: Any) {
        pending = Delivery(pageId, argument)
        Snapshot.withMutableSnapshot { revision++ }
    }

    fun clear(pageId: String) {
        val wasPending = pending?.pageId == pageId
        if (wasPending) pending = null
        if (retained.remove(pageId) != null || wasPending) Snapshot.withMutableSnapshot { revision++ }
    }

    fun retained(pageId: String): Any? = retained[pageId]?.argument

    fun take(): Any? {
        val pageId = scope.get() ?: live.keys.singleOrNull() ?: return null
        return retained[pageId]?.argument
    }

    private fun claim(pageId: String): Delivery? {
        val offered = pending ?: return null
        if (System.nanoTime() - offered.offeredAt > PENDING_TTL_NANOS) {
            pending = null
            return null
        }
        if (offered.pageId != pageId) return null
        pending = null
        retained[pageId] = offered
        return offered
    }

    private class Latest(var delivery: Delivery?)

    @Composable
    fun Deliver(pageId: String, content: @Composable () -> Unit) {
        val round = revision
        val delivered = remember(pageId, round) { claim(pageId) }
        val latest = remember(pageId) { Latest(null) }
        if (delivered != null) latest.delivery = delivered
        else if (latest.delivery != null && retained[pageId] == null) latest.delivery = null
        DisposableEffect(pageId) {
            live.merge(pageId, 1, Int::plus)
            onDispose {
                live.compute(pageId) { _, count -> if (count == null || count <= 1) null else count - 1 }
                latest.delivery?.let { retained.remove(pageId, it) }
            }
        }
        key(latest.delivery) {
            val previous = scope.get()
            scope.set(pageId)
            content()
            scope.set(previous)
        }
    }
}

fun NavGraphBuilder.pageDestinations() {
    composable<PageRoute> { entry ->
        val id = entry.toRoute<PageRoute>().pageId
        val page = OneConfigPages.byId(id)
        if (page != null) {
            SwappedPage {
                PageArguments.Deliver(id) {
                    if (page.inSettings && !page.filtersItself) SettingsPage { page.Content() } else page.Content()
                }
            }
            return@composable
        }
        val shell = LocalShell.current
        LaunchedEffect(id) {
            LOGGER.warn("OneConfig page {} is not registered, opening the mods page instead", id)
            shell.navigation.discard(PageRoute(id), ModsGraph)
        }
    }
}

fun NavBackStackEntry?.isOn(route: Any): Boolean {
    val entry = this ?: return false
    val destination = entry.destination
    if (route is PageRoute) {
        return destination.hasRoute(PageRoute::class) && runCatching { entry.toRoute<PageRoute>().pageId }.getOrNull() == route.pageId
    }
    return destination.hierarchy.any { it.hasRoute(route::class) }
}

fun NavBackStackEntry?.currentPage(): OneConfigPage? {
    val entry = this ?: return null
    if (entry.destination.hasRoute(PageRoute::class)) {
        val id = runCatching { entry.toRoute<PageRoute>().pageId }.getOrNull() ?: return null
        return OneConfigPages.byId(id)
    }
    return registeredPages().firstOrNull { it is BuiltinPage && entry.isOn(it.route) }
}

/** Changelog and Credits, which come last in Settings */
val OneConfigPage.inAbout: Boolean get() = this is BuiltinPage && group == PageGroup.ONECONFIG

val OneConfigPage.inSettings: Boolean get() = group == PageGroup.SETTINGS || inAbout

fun isSettingsRoute(route: Any): Boolean = registeredPages().any { it.inSettings && pageRoute(it) == route }

fun aboutPages(): List<OneConfigPage> = registeredPages().filter { it.inAbout && it.showInSidebar }

/** The pages of Settings, except the ones in [aboutPages] */
fun settingsPages(): List<OneConfigPage> = registeredPages().filter { it.group == PageGroup.SETTINGS && it.showInSidebar }

fun settingsRoute(): Any = settingsPages().firstOrNull { !it.addedByMod }?.let(::pageRoute) ?: PreferencesGraph

/** Whether a page of Settings is listed under "Extras", which is any that does not say where it goes */
val OneConfigPage.addedByMod: Boolean get() = this !is BuiltinPage && order <= 0

/** The pages of Settings with options its search finds */
private val searchedPages: Set<String> by derivedStateOf {
    SearchCorpus.revision
    pagesOf(SearchCorpus.corpus.values)
}

internal fun pagesOf(documents: Collection<SearchDocument<*>>): Set<String> =
    documents.mapNotNullTo(HashSet()) { (it.payload as? Node)?.getMetadata<String>(SETTINGS_PAGE) }

/** Whether a page's search field filters that page instead of searching all of Settings, which would not find its options */
val OneConfigPage.filtersItself: Boolean get() = if (this is BuiltinPage) group != PageGroup.SETTINGS else id !in searchedPages

/** The page of Settings [option] is on, where search takes the player instead of to its config's own page */
fun settingsRouteOf(option: Any?): Any? = (option as? Node)?.getMetadata<String>(SETTINGS_PAGE)?.let(OneConfigPages::byId)?.let(::pageRoute)

/** The page the player head opens */
fun accountPage(): OneConfigPage? = registeredPages().firstOrNull { it.group == PageGroup.ACCOUNT && it.showInSidebar }

class SidebarEntry(val icon: String, val label: String, val route: Any)

class SidebarSection(val id: String, val title: String, val entries: List<SidebarEntry>)

fun sidebarSections(): List<SidebarSection> {
    val pages = registeredPages()
    return NavigationGroups.map { group ->
        SidebarSection(
            group.id,
            group.title.resolve(),
            group.routes.map { def ->
                val page = pages.firstOrNull { pageRoute(it) == def.route }
                val label = page?.title?.resolve()
                    ?: def.id.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                SidebarEntry(def.icon, label, def.route)
            },
        )
    }
}

fun NavBackStackEntry?.currentPageTitle(): String? =
    currentPage()?.title?.resolve()
        ?: sidebarSections().asSequence().flatMap { it.entries }.firstOrNull { isOn(it.route) }?.label

fun searchPlaceholder(entry: NavBackStackEntry?): String {
    if (entry?.destination?.hasRoute(ModConfigRoute::class) == true) return translated("oneconfig.header.filter.mod", "Filter this mod")
    // the add page's search goes to Modrinth, not the Hotwire page it belongs to
    if (entry?.destination?.hasRoute(HotwireAddRoute::class) == true) {
        return translated("oneconfig.page.hotwire.add.search", "Search mods...")
    }
    val page = entry.currentPage()
    if (page?.inSettings == true && !page.filtersItself) return translated("oneconfig.settings.search", "Search settings")
    return searchPlaceholder(page, entry.currentPageTitle())
}

fun searchPlaceholder(page: OneConfigPage?, title: String?): String {
    page?.searchPlaceholder?.let { return it.resolve() }
    if (title == null) return translated("oneconfig.header.filter", "Filter")
    return translated("oneconfig.header.filter.page", "Filter %s", title)
}
