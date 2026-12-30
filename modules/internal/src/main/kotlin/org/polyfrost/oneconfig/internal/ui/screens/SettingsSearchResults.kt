package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.polyfrost.design.ui.components.EmptyState
import org.polyfrost.design.ui.components.LoadState
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages
import org.polyfrost.oneconfig.internal.ui.components.resolve
import org.polyfrost.oneconfig.internal.ui.components.scrollFade
import org.polyfrost.oneconfig.internal.ui.components.settings.LocalOpenOptionPage
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.navigation.settingsRouteOf
import org.polyfrost.oneconfig.internal.ui.search.ConfigListEntry
import org.polyfrost.oneconfig.internal.ui.search.SETTINGS_PAGE
import org.polyfrost.oneconfig.internal.ui.search.SearchCorpus
import org.polyfrost.oneconfig.internal.ui.search.SearchScope
import org.polyfrost.oneconfig.internal.ui.search.SettingNode
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.PageGutter
import org.polyfrost.oneconfig.internal.ui.shell.pageSearchQuery
import org.polyfrost.oneconfig.internal.ui.shell.rememberRestorableLazyListState

/** A page of Settings, or what the search found on all of them */
@Composable
internal fun SettingsPage(content: @Composable () -> Unit) {
    val query = pageSearchQuery().trim()
    if (query.isEmpty()) content() else SettingsSearchResults(query)
}

/** The options on any page of Settings matching [query], grouped by the page they are on */
@Composable
internal fun SettingsSearchResults(query: String, defaultDispatcher: CoroutineDispatcher = Dispatchers.Default) {
    var found by remember { mutableStateOf<List<Pair<OneConfigPage, List<Property<*>>>>>(emptyList()) }
    var searched by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(query, SearchCorpus.revision) {
        found = withContext(defaultDispatcher) { searchSettings(query) }
        searched = query
    }
    val list = rememberRestorableLazyListState("settings-search", query, searched)
    if (found.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (searched == null) EmptyState(translated("oneconfig.search.searching", "Searching..."), state = LoadState.Loading)
            else EmptyState(translated("oneconfig.search.no_settings_match", "No settings match \"%s\"", searched.orEmpty()), icon = "search")
        }
        return
    }
    val navigation = LocalShell.current.navigation
    val openPage = remember(navigation) {
        { option: Property<*> ->
            settingsRouteOf(option)?.let {
                navigation.jumpAfterNextNavigation(option)
                navigation.navigate(it)
            }
            Unit
        }
    }
    CompositionLocalProvider(LocalOpenOptionPage provides openPage) {
        ScrollContainer(list, Modifier.fillMaxSize(), gutter = PageGutter) {
            LazyColumn(Modifier.fillMaxSize().scrollFade(list), list, PaddingValues(horizontal = PageGutter)) {
                found.forEachIndexed { index, (page, options) ->
                    groupedSection(
                        key = page.id,
                        title = page.title.resolve(),
                        items = options,
                        collapsed = false,
                        collapsible = false,
                        first = index == 0,
                        topGap = 8.dp,
                        onToggle = {},
                    ) { ConfigListRow(ConfigListEntry.Item(SettingNode.Leaf(it))) }
                }
            }
        }
    }
}

private fun searchSettings(query: String): List<Pair<OneConfigPage, List<Property<*>>>> =
    SearchCorpus.search(query, setOf(SearchScope.Options, SearchScope.Keybinds))
        .mapNotNull { it.payload as? Property<*> }
        .distinctBy(System::identityHashCode)
        .filter { it.display != Property.Display.HIDDEN }
        .groupBy { it.getMetadata<String>(SETTINGS_PAGE) }
        .mapNotNull { (id, options) -> id?.let(OneConfigPages::byId)?.let { it to options } }
