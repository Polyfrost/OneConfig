package org.polyfrost.oneconfig.internal.ui.shell

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import org.apache.logging.log4j.LogManager
import org.polyfrost.design.ui.internal.components.AnimationsMotionScale
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigScreenOptions
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ThemeConfig
import org.polyfrost.oneconfig.internal.ui.navigation.PageArguments
import org.polyfrost.oneconfig.internal.ui.navigation.PageRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModsGraph
import org.polyfrost.oneconfig.internal.ui.navigation.isSettingsRoute

private val LOGGER = LogManager.getLogger("OneConfig/UI")

class ShellController(val warming: Boolean = false) {
    val session = ShellSession()
    val search = ShellSearch()
    val appearance = ShellAppearance()
    val layout = ShellLayout()
    val transitions = ShellTransitions()
    val scroll = ShellScroll()
    val navigation = ShellNavigation(search, transitions, layout)
    val palette = ShellPalette()

    companion object {
        @JvmStatic
        val shared: ShellController = ShellController()
    }
}

val LocalShell = staticCompositionLocalOf { ShellController.shared }

val LocalShellNavController = staticCompositionLocalOf<NavHostController> { error("No NavHostController provided") }

class ShellSession : LifecycleOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)

    override val lifecycle: Lifecycle get() = registry

    override val viewModelStore: ViewModelStore = ViewModelStore()

    var playerName by mutableStateOf("Player")
        private set

    var versionLabel by mutableStateOf("")
        private set

    /** Wall-clock time in ms the menu was last closed used by the "Smart reset" opening behavior */
    var lastClosedAt: Long = 0L
        private set

    fun updatePlayerName(name: String) {
        playerName = name
    }

    fun updateVersionLabel(label: String) {
        versionLabel = label
    }

    fun markClosed(at: Long) {
        lastClosedAt = at
    }

    fun resume() {
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.CREATED
    }
}

class ShellSearch {
    private val byEntry = mutableStateMapOf<String, String>()

    private var entryId: String? = null

    var query by mutableStateOf("")
        private set

    /** Applied once by the search field then cleared */
    var focusRequest by mutableStateOf<SearchFocus?>(null)
        private set

    /** Mirrors the search field's focus so a reopened or rebuilt menu can put it back */
    var fieldFocused: Boolean = false
        private set

    fun update(text: String) {
        query = text
        entryId?.let { byEntry[it] = text }
    }

    fun clear() = update("")

    fun queryFor(entryId: String?): String =
        if (entryId == null || this.entryId == null || entryId == this.entryId) query else byEntry[entryId] ?: ""

    fun requestFocus(request: SearchFocus) {
        focusRequest = request
    }

    fun consumeFocusRequest() {
        focusRequest = null
    }

    fun updateFieldFocused(focused: Boolean) {
        fieldFocused = focused
    }

    internal fun bind(entryId: String?, text: String) {
        this.entryId = entryId
        query = text
        if (entryId != null) byEntry[entryId] = text
    }

    internal fun forgetEntries() {
        byEntry.clear()
        entryId = null
    }
}

class ShellPalette {
    var open by mutableStateOf(false)
        private set

    fun show() {
        open = true
    }

    fun hide() {
        open = false
    }

    fun toggle() {
        open = !open
    }
}

class ShellAppearance {
    /** Content-panel background opacity from 0 to 100 mirrored from config so slider changes apply live */
    var pageOpacity by mutableFloatStateOf(88f)
        private set

    /** Sidebar background opacity from 0 to 100 mirrored from config so slider changes apply live */
    var sidebarOpacity by mutableFloatStateOf(80f)
        private set

    /** Accent glow opacity from 0 to 100 for the two blurred circles behind the shell */
    var glowOpacity by mutableFloatStateOf(25f)
        private set

    fun update(pageOpacity: Float, sidebarOpacity: Float, glowOpacity: Float) {
        this.pageOpacity = pageOpacity
        this.sidebarOpacity = sidebarOpacity
        this.glowOpacity = glowOpacity
    }
}

@OptIn(ExperimentalOneConfigUiApi::class)
class ShellLayout {
    var hudDragging by mutableStateOf(false)
        private set

    /**
     * True while a mod card is being dragged (or settling back) so the content pane can drop its
     * clip and let the overlay card draw outside the grid
     */
    var modDragging by mutableStateOf(false)
        private set

    var shellBounds by mutableStateOf<Rect?>(null)
        private set

    /** True while the menu shows only the search bar and its results, cleared by any navigation */
    var minimal by mutableStateOf(false)
        private set

    var options by mutableStateOf(OneConfigScreenOptions.FULL)
        private set

    fun updateOptions(options: OneConfigScreenOptions) {
        this.options = options
    }

    fun updateMinimal(minimal: Boolean) {
        this.minimal = minimal
    }

    fun markHudDragging(dragging: Boolean) {
        hudDragging = dragging
    }

    fun markModDragging(dragging: Boolean) {
        modDragging = dragging
    }

    fun updateShellBounds(bounds: Rect?) {
        shellBounds = bounds
    }
}

class ShellTransitions {
    /**
     * True while the menu is composed but has not yet navigated to the page it is opening on
     *
     * The nav host must be composed before it can be navigated so it briefly holds the mod grid and this
     * keeps that placeholder from being drawn
     */
    var awaitingInitialRoute by mutableStateOf(false)
        private set

    var animatePages: Boolean = false
        private set

    /**
     * True while the most recent navigation was arrow-back so the shared enter/exit transition
     * can mirror the old pop direction. Plain field on purpose: it is only read by NavHost
     * transition lambdas at navigation time, and must not itself trigger recomposition.
     */
    var lastNavWasBack: Boolean = false
        private set

    fun animates(): Boolean = !awaitingInitialRoute && animatePages && AnimationsMotionScale.animations

    fun beginOpening() {
        awaitingInitialRoute = true
        animatePages = false
    }

    fun finishOpening() {
        awaitingInitialRoute = false
    }

    internal fun prepare(animate: Boolean, back: Boolean) {
        animatePages = animate
        lastNavWasBack = back
    }
}

class ShellScroll {
    /** Where each scrollable page was left keyed by page key see [rememberRestorableLazyListState] */
    private val anchors = HashMap<String, ScrollAnchor>()

    private val grids = HashMap<String, LazyGridState>()

    fun anchor(key: String): ScrollAnchor? = anchors[key]

    fun saveAnchor(key: String, anchor: ScrollAnchor) {
        anchors[key] = anchor
    }

    fun grid(key: String): LazyGridState? = grids[key]

    fun attachGrid(key: String, state: LazyGridState) {
        grids[key] = state
    }

    fun detachGrid(key: String, state: LazyGridState) {
        if (grids[key] === state) grids.remove(key)
    }
}

@OptIn(ExperimentalOneConfigUiApi::class)
class ShellNavigation internal constructor(
    private val search: ShellSearch,
    private val transitions: ShellTransitions,
    private val layout: ShellLayout,
) {
    /**
     * One step of history
     *
     * [categoryKey] and [category] record the settings tab selected on the page at that point so
     * switching tabs inside a page is undoable without touching the nav host
     *
     * [searchQuery] records the page's search when it was left so going back or forward to it brings the
     * search back
     */
    private data class Entry(
        val route: Any,
        val categoryKey: String? = null,
        val category: String? = null,
        val searchQuery: String = "",
        val pageArgument: Any? = null,
        val pageTab: Any? = null,
    )

    private var host: NavHostController? = null

    private val backStack = ArrayDeque<Entry>()
    private val forwardStack = ArrayDeque<Entry>()

    // Bumped on every history mutation so composition can observe the (non-snapshot) deques
    // below; the deques stay ArrayDeque and remain the single source of truth.
    private var historyRevisionState by mutableIntStateOf(0)

    /** Read during composition to subscribe to history changes, then query [canGoBack]/[canGoForward] */
    val historyRevision: Int get() = historyRevisionState

    /** Last selected settings tab per page key restored when a page is reopened or navigated back to */
    private val selectedCategories = mutableStateMapOf<String, String>()

    /** The tab picked on each page still being shown, by its nav entry id */
    private val pageTabs = mutableStateMapOf<String, Any>()

    fun pageTab(entryId: String): Any? = pageTabs[entryId]

    fun selectPageTab(entryId: String, tab: Any) {
        pageTabs[entryId] = tab
    }

    fun forgetPageTab(entryId: String) {
        pageTabs.remove(entryId)
    }

    private fun recordPageTab() {
        currentEntry = currentEntry.copy(pageTab = host?.currentBackStackEntry?.id?.let(pageTabs::get))
    }

    private fun restorePageTab(host: NavHostController, entry: Entry) {
        val id = host.currentBackStackEntry?.id ?: return
        entry.pageTab?.let { pageTabs[id] = it }
    }

    /**
     * The option or group the page just opened should scroll to and highlight, see [jumpTo]
     *
     * Any other navigation clears it so a row the page could not show is not jumped to later
     */
    var pendingJump: Any? by mutableStateOf(null)
        private set

    /** Has the page opened by the last navigation scroll to and highlight the row for [anchor] */
    fun jumpTo(anchor: Any) {
        pendingJump = anchor
    }

    fun consumeJump(anchor: Any) {
        if (pendingJump === anchor) pendingJump = null
    }

    private var queuedJump: Any? = null
    private var queuedSearch: String? = null

    fun jumpAfterNextNavigation(anchor: Any) {
        queuedJump = anchor
    }

    fun searchAfterNextNavigation(text: String) {
        queuedSearch = text
    }

    fun takeQueued() {
        val jump = queuedJump
        queuedJump = null
        if (jump != null) {
            search.clear()
            pendingJump = jump
        }
        applyQueuedSearch()
    }

    private fun applyQueuedSearch() {
        val text = queuedSearch ?: return
        queuedSearch = null
        search.update(text)
    }

    /** Last top-level route navigated to used by the "Previous page" and "Smart reset" opening behaviors */
    var lastRoute: Any? = null
        private set

    private var currentEntry = Entry(ModsGraph)

    val currentRoute: Any get() = currentEntry.route

    /** True once a nav host is attached meaning the OC UI is open and navigable */
    val isReady: Boolean get() = host?.currentDestination != null

    fun attach(controller: NavHostController) {
        if (host === controller) return
        host = controller
        reset()
    }

    fun detach(controller: NavHostController) {
        if (host === controller) host = null
    }

    fun recordLastRoute(route: Any?) {
        lastRoute = route
    }

    fun selectedCategory(pageKey: String): String? = selectedCategories[pageKey]

    /** The page last shown for which [matches] is false, for leaving a group of pages in one step */
    fun lastRouteOutside(matches: (Any) -> Boolean): Any? = backStack.lastOrNull { !matches(it.route) }?.route

    fun canGoBack(): Boolean = backStack.isNotEmpty()

    fun canGoForward(): Boolean = forwardStack.isNotEmpty()

    private fun updateArrows() {
        historyRevisionState++
    }

    fun reset() {
        backStack.clear()
        forwardStack.clear()
        currentEntry = Entry(ModsGraph)
        search.forgetEntries()
        updateArrows()
    }

    /** Drops the steps of the previous session, which outlive a close with the retained scene, so back leads to Mods */
    fun startSession() {
        backStack.clear()
        forwardStack.clear()
        if (layout.options.sidebar && currentEntry.route != ModsGraph) backStack.addLast(Entry(ModsGraph))
        updateArrows()
    }

    private fun readyHost(): NavHostController? = if (isReady) host else null

    /** Whether the last navigation went into, out of or around Settings, where pages replace each other without sliding */
    var swapsPages = false
        private set

    private fun prepareSwap(to: Any) {
        swapsPages = isSettingsRoute(currentEntry.route) || isSettingsRoute(to)
    }

    /** [clearSearch] is off when the navigation only restores a page the user was already on */
    fun navigate(route: Any, clearSearch: Boolean = true, animate: Boolean = ThemeConfig.showPageAnimations) {
        pendingJump = queuedJump
        queuedJump = null
        // the menu's own opening navigation keeps the minimal search bar, anything after it is the user opening a result
        if (!transitions.awaitingInitialRoute) layout.updateMinimal(false)
        if (route == currentEntry.route) {
            if (clearSearch && pendingJump != null) search.clear()
            applyQueuedSearch()
            return
        }
        val host = readyHost() ?: return
        val query = if (clearSearch) "" else search.query
        prepareSwap(route)
        transitions.prepare(animate, back = false)
        recordPageTab()
        host.navigate(route)
        forwardStack.clear()
        if (!layout.options.sidebar && transitions.awaitingInitialRoute) backStack.clear()
        else backStack.addLast(currentEntry.withCurrentState())
        currentEntry = Entry(route, searchQuery = query)
        lastRoute = route
        seedRouteCategory(route)
        updateArrows()
        search.bind(host.currentBackStackEntry?.id, query)
        applyQueuedSearch()
        if (clearSearch) instantSearch()
    }

    /** Sets the tab [pageKey] opens on without adding a history step */
    fun rememberCategory(pageKey: String, category: String) {
        selectedCategories[pageKey] = category
    }

    fun discard(route: Any, fallback: Any) {
        val removed = backStack.removeAll { it.route == route } or forwardStack.removeAll { it.route == route }
        if (lastRoute == route) lastRoute = fallback
        if (currentEntry.route != route) {
            if (removed) updateArrows()
            return
        }
        val host = readyHost() ?: return
        transitions.prepare(false, back = false)
        host.navigate(fallback)
        currentEntry = Entry(fallback)
        lastRoute = fallback
        seedRouteCategory(fallback)
        updateArrows()
        search.bind(host.currentBackStackEntry?.id, "")
    }

    /**
     * Records an in-page settings tab switch so back and forward walk tabs the same way they walk pages
     *
     * [pageKey] identifies the page whose tab changed such as a mod id or "preferences"
     */
    fun selectCategory(pageKey: String, category: String) {
        val previous = selectedCategories[pageKey]
        if (previous == category) return
        forwardStack.clear()
        backStack.addLast(currentEntry.copy(categoryKey = pageKey, category = previous))
        currentEntry = currentEntry.copy(categoryKey = pageKey, category = category)
        selectedCategories[pageKey] = category
        updateArrows()
    }

    fun back() {
        pendingJump = null
        val previous = backStack.lastOrNull() ?: return
        // same page with only the tab changed so restore it in place with no screen transition
        if (previous.route == currentEntry.route) {
            backStack.removeLast()
            forwardStack.addLast(currentEntry.withCurrentState())
            currentEntry = previous
            applyCategory(previous)
            updateArrows()
            return
        }
        val host = readyHost() ?: return
        // Route back through navigate() instead of popBackStack(): this NavHost version never
        // plays its pop transitions from a resting state, while the forward enter/exit
        // transition reliably plays (matching the existing forward() path below). The shared
        // transition in Shell mirrors the old pop direction while lastNavWasBack is set.
        // This leaves the host's own back stack growing by an entry per back press. Don't trim it with
        // popUpTo here: popping the outgoing entry drops its content mid-transition, so the page snaps
        // instead of animating. The host is rebuilt every time the menu opens, which bounds the growth
        // to one session; this wrapper's stacks are the real history.
        prepareSwap(previous.route)
        transitions.prepare(ThemeConfig.showPageAnimations, back = true)
        restoreArgument(previous)
        recordPageTab()
        runCatching { host.navigate(previous.route) }.onFailure {
            LOGGER.error("Failed to navigate back to {}", previous.route, it)
            (previous.route as? PageRoute)?.let { route -> PageArguments.clear(route.pageId) }
            transitions.prepare(ThemeConfig.showPageAnimations, back = false)
            return
        }
        forwardStack.addLast(currentEntry.withCurrentState())
        currentEntry = backStack.removeLast()
        applyCategory(currentEntry)
        restorePageTab(host, currentEntry)
        search.bind(host.currentBackStackEntry?.id, currentEntry.searchQuery)
        lastRoute = currentEntry.route
        instantSearch()
        updateArrows()
    }

    fun forward() {
        pendingJump = null
        val next = forwardStack.lastOrNull() ?: return
        val samePage = next.route == currentEntry.route
        prepareSwap(next.route)
        val host = if (samePage) null else (readyHost() ?: return)
        forwardStack.removeLast()
        if (host != null) recordPageTab()
        backStack.addLast(currentEntry.withCurrentState())
        currentEntry = next
        if (host != null) seedRouteCategory(next.route)
        applyCategory(next)
        if (host == null) {
            updateArrows()
            return
        }
        lastRoute = next.route
        transitions.prepare(ThemeConfig.showPageAnimations, back = false)
        updateArrows()
        restoreArgument(next)
        host.navigate(next.route)
        restorePageTab(host, next)
        search.bind(host.currentBackStackEntry?.id, next.searchQuery)
        instantSearch()
    }

    /** Lets the player type a search right away, which opening a page does already */
    fun instantSearch() {
        if (OneConfigConfig.instantSearch) search.requestFocus(SearchFocus.SelectAll)
    }

    /** A route that names a category such as an external deep link overrides the remembered tab */
    private fun seedRouteCategory(route: Any) {
        val modConfig = route as? ModConfigRoute ?: return
        val category = modConfig.category ?: return
        selectedCategories[modConfig.pageKey] = category
    }

    /** Restores the tab an entry was recorded with where a null category means the page default */
    private fun applyCategory(entry: Entry) {
        val key = entry.categoryKey ?: return
        if (entry.category == null) selectedCategories.remove(key)
        else selectedCategories[key] = entry.category
    }

    private fun Entry.withCurrentState() =
        copy(searchQuery = search.query, pageArgument = (route as? PageRoute)?.let { PageArguments.retained(it.pageId) })

    private fun restoreArgument(entry: Entry) {
        val route = entry.route as? PageRoute ?: return
        val argument = entry.pageArgument ?: return
        PageArguments.offer(route.pageId, argument)
    }
}

@Composable
fun rememberPageTabEntry(): String {
    val navigation = LocalShell.current.navigation
    val entryId = (LocalLifecycleOwner.current as? NavBackStackEntry)?.id.orEmpty()
    DisposableEffect(entryId) {
        onDispose { navigation.forgetPageTab(entryId) }
    }
    return entryId
}

@Composable
fun pageSearchQuery(): String {
    val entry = LocalLifecycleOwner.current as? NavBackStackEntry
    return LocalShell.current.search.queryFor(entry?.id)
}

@Composable
fun pageSearchQueryOrNull(): String? {
    val entry = LocalLifecycleOwner.current as? NavBackStackEntry ?: return null
    return LocalShell.current.search.queryFor(entry.id)
}
