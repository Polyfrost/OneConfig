package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.polyfrost.design.ui.components.Divider
import org.polyfrost.design.ui.components.EmptyState
import org.polyfrost.design.ui.components.LoadState
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.SectionHeader
import org.polyfrost.design.ui.components.SectionHeaderDefaults
import org.polyfrost.design.ui.internal.components.blockInteraction
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.enableToggle
import org.polyfrost.oneconfig.api.ui.v1.ModToggles
import org.polyfrost.oneconfig.internal.ui.api.ConfigData
import org.polyfrost.oneconfig.internal.ui.api.ModFavorites
import org.polyfrost.oneconfig.internal.ui.api.ModHidden
import org.polyfrost.oneconfig.internal.ui.api.PropertyModToggle
import org.polyfrost.oneconfig.internal.ui.api.TreeConfigData
import org.polyfrost.oneconfig.internal.ui.api.isLockExempt
import org.polyfrost.oneconfig.internal.ui.api.locksOptions
import org.polyfrost.oneconfig.internal.ui.components.rememberModEnabled
import org.polyfrost.oneconfig.internal.ui.components.scrollFade
import org.polyfrost.oneconfig.internal.ui.components.settings.LocalOpenOptionPage
import org.polyfrost.oneconfig.internal.ui.components.settings.asPlainLabel
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.PreferencesGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ThemesGraph
import org.polyfrost.oneconfig.internal.ui.navigation.settingsRouteOf
import org.polyfrost.oneconfig.internal.ui.search.GlobalSettingIndex
import org.polyfrost.oneconfig.internal.ui.search.SearchCorpus
import org.polyfrost.oneconfig.internal.ui.search.SearchDocument
import org.polyfrost.oneconfig.internal.ui.search.SearchRow
import org.polyfrost.oneconfig.internal.ui.search.SearchScope
import org.polyfrost.oneconfig.internal.ui.search.SettingNode
import org.polyfrost.oneconfig.internal.ui.search.searchNode
import org.polyfrost.oneconfig.internal.ui.search.submenuTrail
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.PageGutter
import org.polyfrost.oneconfig.internal.ui.shell.ShellNavigation
import org.polyfrost.oneconfig.internal.ui.shell.rememberRestorableLazyListState

private const val MOD_GRID_COLUMNS = 4
private val MOD_GRID_GAP = 19.dp
private val LIST_GAP = 8.dp

private val MOD_ROW_EXTRA_GAP = MOD_GRID_GAP - LIST_GAP

/**
 * @param priorityModId the mod whose options are listed first, above the matching mods. Its own card is left out, as its page is already open
 * @param dropHiddenMods leaves mods hidden from the mods page out of the matching mods
 */
@Composable
fun SearchResultsScreen(
    query: String,
    columns: Int = MOD_GRID_COLUMNS,
    priorityModId: String? = null,
    dropHiddenMods: Boolean = false,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    var searchedQuery by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<Map<SearchRow?, List<SearchDocument<*>>>>(emptyMap()) }
    LaunchedEffect(query, SearchCorpus.revision, priorityModId) {
        val scopes = setOfNotNull(SearchScope.Mods, SearchScope.Options, priorityModId?.let(SearchScope::Config))
        val found = withContext(defaultDispatcher) {
            SearchCorpus.searchGrouped(query, scopes, GlobalSettingIndex::rowOf)
        }
        results = found
        searchedQuery = query
    }

    val hiddenRevision = if (dropHiddenMods) ModHidden.revision else 0
    val matchingMods: List<ConfigData> = remember(results, hiddenRevision, priorityModId) {
        results[null].orEmpty().map { it.payload }.filterIsInstance<ConfigData>()
            .filter { it.id != priorityModId && (!dropHiddenMods || !ModHidden.isHidden(it.id)) }
            .sortedWith(compareByDescending<ConfigData> { ModFavorites.isFavorite(it.id) })
    }
    // grouped by owning mod in order of first appearance so a mod is headed once while keeping its best
    // hit's rank and accordions collapse into one row each
    val displayRevision = rememberPropertyDisplayRevision(remember(results) {
        results.keys.flatMap { row ->
            when (val node = row?.node) {
                is SettingNode.Leaf -> listOf(node.prop)
                is SettingNode.Accordion -> node.body + listOfNotNull(node.head)
                else -> emptyList()
            }
        }
    })
    val groupedOptions: Map<String, List<Pair<SettingNode, SearchRow>>> = remember(results, displayRevision) {
        val byGroup = LinkedHashMap<String, MutableList<Pair<SettingNode, SearchRow>>>()
        results.forEach { (row, documents) ->
            if (row == null || documents.isEmpty()) return@forEach
            val node = searchNode(row.node, documents) ?: return@forEach
            val mod = row.modTitle ?: translated("oneconfig.search.other", "Other")
            byGroup.getOrPut(row.groupLabel?.let { "$mod / $it" } ?: mod) { ArrayList() } += (node to row)
        }
        byGroup
    }

    val modRows = remember(matchingMods, columns) { matchingMods.chunked(columns) }
    val (priorityOptions, otherOptions) = remember(groupedOptions, priorityModId) {
        groupedOptions.entries.partition { (_, nodes) -> priorityModId != null && nodes.first().second.mod?.id == priorityModId }
    }

    val listState = rememberRestorableLazyListState("global-search", query, searchedQuery)

    if (matchingMods.isEmpty() && groupedOptions.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // nothing to say until the first search comes back
            val searched = searchedQuery
            if (searched != null) {
                EmptyState(translated("oneconfig.search.no_results", "No results for \"%s\"", searched), icon = "search")
            } else {
                EmptyState(translated("oneconfig.search.searching", "Searching..."), state = LoadState.Loading)
            }
        }
        return
    }

    ScrollContainer(listState, Modifier.fillMaxSize(), gutter = PageGutter) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().scrollFade(listState),
            contentPadding = PaddingValues(horizontal = PageGutter),
            verticalArrangement = Arrangement.spacedBy(LIST_GAP),
        ) {
            fun LazyListScope.optionGroup(group: String, nodes: List<Pair<SettingNode, SearchRow>>) {
                item(key = "header:opts:$group") {
                    SectionHeader(
                        group.asPlainLabel(),
                        Modifier.padding(top = 4.dp),
                        textStyle = SectionHeaderDefaults.labelStyle,
                        color = PolyTheme.current.textColorSecondary,
                    )
                }
                nodes.forEachIndexed { idx, (node, row) ->
                    val mod = row.mod
                    item(key = "opt:$group:$idx") {
                        val toggle = remember(mod, ModToggles.revision) { mod?.toggle }
                        val enabled by rememberModEnabled(toggle)
                        val ownSwitch = (toggle as? PropertyModToggle)?.property
                        val isOwnSwitch = ownSwitch != null && (node as? SettingNode.Leaf)?.prop === ownSwitch
                        val exempt = when (node) {
                            is SettingNode.Leaf -> node.prop.isLockExempt()
                            is SettingNode.Accordion -> node.tree.isLockExempt()
                            is SettingNode.Submenu -> node.tree.isLockExempt()
                        }
                        val (submenuToggles, pageExempt) = remember(row) {
                            val root = (mod as? TreeConfigData)?.tree
                            val trail = row.submenu?.let { root?.submenuTrail(it) }.orEmpty()
                                .filter { it !== (node as? SettingNode.Submenu)?.tree }
                            trail.mapNotNull { it.enableToggle } to ((trail.lastOrNull() ?: root)?.isLockExempt() == true)
                        }
                        val submenuOff = submenuToggles.map { rememberSwitchValue(it) }.any { it == false }
                        val lock = (!enabled && toggle.locksOptions() && !isOwnSwitch && !exempt && !pageExempt) || submenuOff
                        val navigation = LocalShell.current.navigation
                        val openPage = remember(row) { { option: Property<*> -> navigation.openPageOf(row, option) } }
                        CompositionLocalProvider(
                            LocalConfigId provides mod?.id,
                            LocalSubmenuPath provides row.submenu,
                            LocalSearchExpands provides true,
                            LocalOpenOptionPage provides openPage,
                        ) {
                            Box(
                                Modifier.alpha(if (lock) 0.45f else 1f).blockInteraction(lock, keyboard = true)
                            ) { SettingEntryRow(node) }
                        }
                    }
                }
            }

            priorityOptions.forEach { (group, nodes) -> optionGroup(group, nodes) }
            if (priorityOptions.isNotEmpty() && (matchingMods.isNotEmpty() || otherOptions.isNotEmpty())) {
                item(key = "header:elsewhere") {
                    Divider(Modifier.padding(vertical = 8.dp))
                }
            }
            if (matchingMods.isNotEmpty()) {
                item(key = "header:mods") {
                    SectionHeader(
                        translated("oneconfig.search.mods_header", "MODS"),
                        textStyle = SectionHeaderDefaults.labelStyle,
                        color = PolyTheme.current.textColorSecondary,
                        uppercase = false,
                    )
                }
                items(modRows.size, key = { "mods-row:$it" }) { index ->
                    BoxWithConstraints(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (index == modRows.lastIndex) 0.dp else MOD_ROW_EXTRA_GAP)
                    ) {
                        val cellWidth = with(LocalDensity.current) {
                            val gap = MOD_GRID_GAP.roundToPx()
                            ((maxWidth.roundToPx() - gap * (columns - 1)) / columns).toDp()
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(MOD_GRID_GAP)) {
                            modRows[index].forEach { mod ->
                                Box(Modifier.width(cellWidth)) { ModCard(mod) }
                            }
                        }
                    }
                }
            }

            otherOptions.forEach { (group, nodes) -> optionGroup(group, nodes) }
        }
    }
}

/**
 * Opens the page [row] is on and has that page scroll to and highlight [option], which in the minimal menu also
 * expands it to the full menu
 */
private fun ShellNavigation.openPageOf(row: SearchRow, option: Property<*>) {
    val id = row.mod?.id ?: return
    // queued rather than set after navigating so a jump to the page already open still clears its search
    jumpAfterNextNavigation(option)
    when {
        row.submenu != null -> navigate(ModConfigRoute(id, submenu = row.submenu))
        settingsRouteOf(option) != null -> settingsRouteOf(option)?.let { navigate(it) }
        // OneConfig's own configs have pages of their own rather than a mod page
        id == PREFERENCES_ID -> navigate(PreferencesGraph)
        id == THEMES_ID -> navigate(ThemesGraph)
        else -> navigate(ModConfigRoute(id))
    }
}
