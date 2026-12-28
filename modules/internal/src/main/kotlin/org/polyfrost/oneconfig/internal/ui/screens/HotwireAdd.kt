package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.future.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.polyfrost.design.ui.a11y.Announce
import org.polyfrost.design.ui.components.Card
import org.polyfrost.design.ui.components.Chip
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.EmptyState
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.LoadState
import org.polyfrost.design.ui.components.ProgressBar
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.PageGutter
import org.polyfrost.oneconfig.internal.ui.shell.pageSearchQuery
import org.polyfrost.oneconfig.internal.ui.shell.rememberPageTabEntry
import org.polyfrost.oneconfig.utils.v1.NetworkUtils
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.CompletableFuture

private enum class AddSource { File, Modrinth, Updates }

private data class AddTabs(
    val source: AddSource = AddSource.Modrinth,
    val kind: HotwireBridge.StoreKind = HotwireBridge.StoreKind.Mod,
    /** The name of the chosen group of categories, or null for the first */
    val group: String? = null,
    val category: String = "",
)

/**
 * Adds or updates a mod through Hotwire from a jar on disk, a Modrinth project, or an update Hotwire found, always
 * showing what Hotwire would do before doing it, as Hotwire's own add and update panels offer
 */
@Composable
fun HotwireAdd(ioDispatcher: CoroutineDispatcher = Dispatchers.IO) {
    val bridge = HotwireBridge.instance ?: return HotwireUnavailable()
    // Forward still leads here from the Hotwire page, whose button for it is off while a search runs
    val search = remember(HotwireBridge.revision) { bridge.brokenModSearch() }
    if (search?.underWay == true) return HotwireUnavailable(searchRunning())
    // planning a change is refused until the prompt was shown, and this page can be reached without the Hotwire page
    // read again once Hotwire changed anything, as it may have been accepted in Hotwire's own screen
    var prompt by remember(HotwireBridge.revision) { mutableStateOf(bridge.openingPrompt()) }
    prompt?.let {
        OpeningPromptCard(it) { prompt = null }
        return
    }

    val scope = rememberCoroutineScope()
    val navigation = LocalShell.current.navigation
    val entryId = rememberPageTabEntry()
    val tabs = navigation.pageTab(entryId) as? AddTabs ?: AddTabs()
    val source = tabs.source
    val browse = remember { ModrinthBrowse() }
    var reading by remember { mutableStateOf(false) }
    var plan by remember { mutableStateOf<HotwireBridge.JarPlan?>(null) }
    var planIcon by remember { mutableStateOf<String?>(null) }
    // bumped whenever the preview is left, so a download still running then can't bring it back
    var request by remember { mutableIntStateOf(0) }
    // the tag of the downloads the plan being read starts, which are the ones its wait shows and stops
    var tag by remember { mutableStateOf("") }
    // whether one of the plan's actions was picked, after which the card shows how it went
    var started by remember { mutableStateOf(false) }
    val revision = HotwireBridge.revision
    var planRevision by remember { mutableIntStateOf(revision) }

    fun dropPending() {
        if (reading) bridge.stopDownloads(tag)
        plan?.onCancel?.invoke()
    }

    // leaving the page drops a pending add the same way Back does
    DisposableEffect(Unit) { onDispose { dropPending() } }

    fun leavePreview() {
        request++
        dropPending()
        reading = false
        plan = null
        started = false
    }

    // a plan only holds for the mods there were when it was made, so one not acted on is left once Hotwire changed mods
    LaunchedEffect(revision) {
        if (revision != planRevision && !started && (reading || plan != null)) leavePreview()
        planRevision = revision
    }

    /** Loads a plan and its icon off the UI thread, since they can wait on a dialog, a download or Modrinth */
    fun review(name: String, icon: () -> String?, load: (String) -> CompletableFuture<HotwireBridge.JarPlan>?) {
        // only a second click before the page redraws gets here with a preview already up
        if (reading || plan != null) return
        leavePreview()
        val id = request
        val planTag = HotwireBridge.newTag()
        tag = planTag
        planRevision = HotwireBridge.revision
        reading = true
        planIcon = null
        scope.launch {
            val iconPath = withContext(ioDispatcher) { runCatching(icon).getOrNull() }
            if (id == request) planIcon = iconPath
        }
        scope.launch {
            val loaded = HotwireBridge.catching { withContext(ioDispatcher) { load(planTag) }?.await() }
            if (id != request) {
                loaded.getOrNull()?.onCancel?.invoke()
                return@launch
            }
            reading = false
            plan = loaded.fold({ it }) {
                val reason = it.cause ?: it
                HotwireBridge.JarPlan(name, "", listOf(reason.message ?: reason.toString()), emptyList())
            }
        }
    }

    fun show(next: AddSource) {
        leavePreview()
        navigation.selectPageTab(entryId, tabs.copy(source = next))
    }

    Column(verticalArrangement = Arrangement.spacedBy(19.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = PageGutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(translated("oneconfig.page.hotwire.source.modrinth", "Modrinth"), source == AddSource.Modrinth, { show(AddSource.Modrinth) }, icon = "search")
            Chip(translated("oneconfig.page.hotwire.source.updates", "Updates"), source == AddSource.Updates, { show(AddSource.Updates) }, icon = "refresh")
            Chip(translated("oneconfig.page.hotwire.source.file", "From file"), source == AddSource.File, { show(AddSource.File) }, icon = "folder")
            Spacer(Modifier.weight(1f))
            Chip(translated("oneconfig.page.hotwire.downloads_folder", "Downloads folder"), false, bridge::openDownloads, icon = "external-link")
        }
        fun reviewUpdate(update: HotwireBridge.StoreUpdate, icon: () -> String?) = review(update.name, icon) { bridge.planUpdate(listOf(update), it) }

        if (reading || plan != null) {
            // read from the state, so a second click before the card redraws starts nothing
            val start = {
                val first = !started
                started = true
                first
            }
            PlanCard(bridge, reading, plan, planIcon, tag, started, onStart = start, onBack = ::leavePreview)
        } else {
            when (source) {
                AddSource.File -> FileSource(bridge) { jar -> review("", { null }) { jar()?.let(bridge::planFor) } }
                AddSource.Modrinth -> ModrinthSource(
                    bridge,
                    browse,
                    tabs,
                    onPick = { navigation.selectPageTab(entryId, it) },
                    onInstall = { hit -> review(hit.title, { hit.iconUrl?.let { HotwireBridge.iconFor(it).toString() } }) { bridge.storePlan(hit, it) } },
                    onUpdate = { update, hit -> reviewUpdate(update) { hit.iconUrl?.let { HotwireBridge.iconFor(it).toString() } } },
                )
                AddSource.Updates -> UpdatesSource(bridge) { update -> reviewUpdate(update) { modIconPath(bridge, update.modId, update.installedVersion) } }
            }
        }
    }
}

/** A row's icon, loaded off the UI thread so scrolling never waits on a jar or the network */
@Composable
private fun RowIcon(key: Any, ioDispatcher: CoroutineDispatcher = Dispatchers.IO, load: () -> String?) {
    val currentLoad by rememberUpdatedState(load)
    val path by produceState<String?>(null, key) {
        // a row reused for another item mustn't keep the last one's icon while this one loads
        value = null
        val loader = currentLoad
        value = withContext(ioDispatcher) { runCatching(loader).getOrNull().orEmpty() }
    }
    // keeps names lined up while an icon loads
    Box(Modifier.size(36.dp)) {
        path?.let { IconOrPlaceholder(it) }
    }
}

@Composable
private fun AddCard(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.padding(horizontal = PageGutter).fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
    }
}

/** Picks a mod jar with the system file dialog, handing back a way to read its path, or a pack, which is copied in right away */
@Composable
private fun FileSource(bridge: HotwireBridge, ioDispatcher: CoroutineDispatcher = Dispatchers.IO, onPick: (() -> Path?) -> Unit) {
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf(false) }

    fun addPack(kind: HotwireBridge.StoreKind, title: String) {
        if (picking) return
        picking = true
        scope.launch {
            // the file dialog holds its thread until it's closed
            val file = try {
                withContext(ioDispatcher) { pickFile(title, "*.zip", translated("oneconfig.page.hotwire.add.pack_filter", "Packs")) }
            } finally {
                picking = false
            }
            if (file == null) return@launch
            val result = HotwireBridge.catching { bridge.addPack(kind, file).await() }
                .getOrElse { HotwireBridge.Result(false, (it.cause ?: it).message.orEmpty()) }
            // Hotwire's own words send the player to a switch that only its own screen has for a file
            notifyHotwireResult(bridge, if (result.ok) HotwireBridge.Result(true, packAdded(kind, file.fileName.toString())) else result)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(19.dp)) {
        FileCard(
            translated("oneconfig.page.hotwire.add.title", "Add or update a mod"),
            translated(
                "oneconfig.page.hotwire.add.hint",
                "Pick a mod jar. Hotwire shows what it would change before anything happens, and updates the mod if it's already installed.",
            ),
        ) {
            val title = translated("oneconfig.page.hotwire.add.pick", "Choose a mod jar")
            TextButton(title, "folder", { onPick { pickFile(title, "*.jar", translated("oneconfig.page.hotwire.add.pick_filter", "Mod jars")) } }, style = ControlStyle.Primary)
        }
        FileCard(
            translated("oneconfig.page.hotwire.add.pack_title", "Add a resource pack or shader"),
            translated("oneconfig.page.hotwire.add.pack_hint", "Pick its zip file. Hotwire copies it to where the game looks for it, and it stays off until you turn it on."),
        ) {
            val resourcePack = translated("oneconfig.page.hotwire.add.pick_resource_pack", "Choose a resource pack")
            TextButton(resourcePack, "folder", { addPack(HotwireBridge.StoreKind.ResourcePack, resourcePack) }, enabled = !picking)
            val shader = translated("oneconfig.page.hotwire.add.pick_shader", "Choose a shader")
            TextButton(shader, "folder", { addPack(HotwireBridge.StoreKind.Shader, shader) }, enabled = !picking)
        }
    }
}

private fun packAdded(kind: HotwireBridge.StoreKind, name: String) = if (kind == HotwireBridge.StoreKind.Shader) {
    translated("oneconfig.page.hotwire.add.shader_added", "%s is in your shaders folder. Turn it on in your shader mod's settings.", name)
} else {
    translated("oneconfig.page.hotwire.add.pack_added", "%s is in your resource packs folder. Turn it on in the game's options, under Resource Packs.", name)
}

private fun pickFile(title: String, pattern: String, filter: String): Path? = TinyFdApi.getInstance().openFileSelector(title, null, arrayOf(pattern), filter)

@Composable
private fun FileCard(title: String, hint: String, buttons: @Composable RowScope.() -> Unit) {
    val theme = LocalTheme.current
    AddCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon("plus", color = theme.textColor, modifier = Modifier.size(32.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = theme.textColor, fontSize = 18.sp)
                Text(hint, color = theme.textColorSecondary, fontSize = 13.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = buttons)
    }
}

/** A category's or [section]'s name from Hotwire's own translations, or the tag made readable, where a blank tag means every category */
private fun categoryLabel(tag: String, section: Boolean = false): String {
    val key = tag.ifBlank { "all" }
    return translated("hotwire.store.${if (section) "section" else "category"}.$key", key.replace('-', ' ').replaceFirstChar { it.uppercase() })
}

/** What the Modrinth tab found and where it was, kept while a plan takes its place */
private class ModrinthBrowse {
    var hits by mutableStateOf<Result<List<HotwireBridge.StoreHit>>?>(null)
    var total by mutableIntStateOf(0)

    /** The search [hits] answer, or null until one has */
    var searched by mutableStateOf<List<Any>?>(null)

    /** Where the next page starts once Load more is pressed, and where the last page [hits] hold started */
    var offset by mutableIntStateOf(0)
    var loadedFrom = -1

    /** How many results Modrinth gave so far, which [hits] can be fewer than once a project showed on two pages */
    var fetched by mutableIntStateOf(0)
    var list by mutableStateOf(LazyListState())

    /** Bumped to search again after a failure */
    var retries by mutableIntStateOf(0)

    /** Why the last Load more failed, or null */
    var moreFailed by mutableStateOf<String?>(null)
}

/** Modrinth mods matching the header search, or Modrinth's own listing while it is empty */
@Composable
// the source row and its details are laid out by the parent column
@Suppress("MultipleEmitters")
private fun ModrinthSource(
    bridge: HotwireBridge,
    browse: ModrinthBrowse,
    tabs: AddTabs,
    onPick: (AddTabs) -> Unit,
    onInstall: (HotwireBridge.StoreHit) -> Unit,
    onUpdate: (HotwireBridge.StoreUpdate, HotwireBridge.StoreHit) -> Unit,
) {
    // Hotwire refuses a download from Modrinth until its warning was read
    var warning by remember(HotwireBridge.revision) { mutableStateOf(bridge.downloadsWarning()) }
    warning?.let {
        OpeningPromptCard(it) { warning = null }
        return
    }

    val query = pageSearchQuery().trim()
    val categories = remember(tabs.kind) { bridge.storeCategories(tabs.kind) }
    // what is installed decides what shows, so a change Hotwire made searches again
    val search = listOf(query, tabs.kind, tabs.category, HotwireBridge.revision)
    LaunchedEffect(search, browse.offset, browse.retries) {
        when {
            // a new search starts the list over, which runs this again; both, so a search undone before it answered offers
            // Load more again for the results still shown
            browse.searched != search && browse.offset != 0 -> {
                browse.offset = 0
                browse.loadedFrom = 0
            }
            browse.searched != search -> {
                // waits out typing so each keystroke doesn't hit Modrinth
                delay(350)
                val page = HotwireBridge.catching { bridge.searchStore(tabs.kind, query, tabs.category, 0).await() }
                browse.total = page.getOrNull()?.total ?: 0
                browse.hits = page.map { it.hits.distinctBy { hit -> hit.projectId } }
                browse.fetched = page.getOrNull()?.hits?.size ?: 0
                browse.list = LazyListState()
                browse.loadedFrom = 0
                browse.moreFailed = null
                // a failed search is tried again once the tab is back
                browse.searched = search.takeIf { page.isSuccess }
            }
            browse.offset > browse.loadedFrom -> {
                val earlier = browse.hits?.getOrNull().orEmpty()
                HotwireBridge.catching { bridge.searchStore(tabs.kind, query, tabs.category, browse.offset).await() }.fold({ page ->
                    browse.total = page.total
                    browse.hits = Result.success(HotwireBridge.appendPage(earlier, page.hits))
                    browse.fetched = browse.offset + page.hits.size
                    browse.loadedFrom = browse.offset
                    browse.moreFailed = null
                }) {
                    // the pages already shown stay, and Load more comes back to try again
                    browse.moreFailed = (it.cause ?: it).message.orEmpty()
                    browse.offset = browse.loadedFrom
                }
            }
        }
    }
    LaunchedEffect(HotwireBridge.revision) { HotwireUpdates.ensure() }

    Row(Modifier.padding(horizontal = PageGutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HotwireBridge.StoreKind.entries.forEach { kind ->
            Chip(kind.label, tabs.kind == kind, {
                if (tabs.kind != kind) {
                    // each kind has categories of its own
                    onPick(tabs.copy(kind = kind, group = null, category = ""))
                    // the rows' buttons act on this kind, so ones of another mustn't stay until the search answers
                    browse.hits = null
                    browse.searched = null
                }
            })
        }
    }
    val group = categories.firstOrNull { it.name == tabs.group } ?: categories.firstOrNull()
    Row(Modifier.padding(horizontal = PageGutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.forEach {
            val single = it.parts.singleOrNull()
            // only a group of several categories is a section, while one of none or one is a category itself
            val label = if (it.parts.size > 1) categoryLabel(it.name, section = true) else categoryLabel(single ?: it.name)
            Chip(label, group?.name == it.name, {
                onPick(tabs.copy(group = it.name, category = it.parts.firstOrNull() ?: it.name))
            })
        }
    }
    // only a group of several categories has anything to choose between
    group?.parts?.takeIf { it.size > 1 }?.let { parts ->
        Row(Modifier.padding(horizontal = PageGutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            parts.forEach { Chip(categoryLabel(it), tabs.category == it, { onPick(tabs.copy(category = it)) }) }
        }
    }

    val theme = LocalTheme.current
    val current = browse.hits
    when {
        current == null -> EmptyState(translated("oneconfig.page.hotwire.modrinth.loading", "Searching Modrinth…"), Modifier.fillMaxWidth(), state = LoadState.Loading)
        current.isFailure -> {
            val reason = current.exceptionOrNull()?.let { it.cause ?: it }
            EmptyState(
                translated("oneconfig.page.hotwire.modrinth.failed", "Couldn't reach Modrinth"),
                Modifier.fillMaxWidth(),
                state = LoadState.Error(reason?.message.orEmpty()),
                onRetry = {
                    // shows the search running again, rather than the error and its button
                    browse.hits = null
                    browse.retries++
                },
            )
        }
        else -> {
            val updates = HotwireUpdates.found?.getOrNull().orEmpty()
            val mods = tabs.kind == HotwireBridge.StoreKind.Mod
            val shown = remember(current, updates, mods) {
                current.getOrThrow().mapNotNull { hit ->
                    val update = updates.firstOrNull { it.projectId == hit.projectId }.takeIf { mods }
                    // a pack that's there stays, as its row is where it's turned on and off
                    if (mods && update == null && (hit.installed || hit.queued)) null else hit to update
                }
            }
            val loaded = browse.fetched
            // what is already installed is left out, so a search can come back with nothing to show
            if (shown.isEmpty() && loaded >= browse.total) {
                EmptyState(
                    if (mods) {
                        translated("oneconfig.page.hotwire.modrinth.none", "Nothing to add here. Mods you have or are adding at next launch are left out.")
                    } else {
                        translated("oneconfig.page.hotwire.no_match", "Nothing matches.")
                    },
                    Modifier.fillMaxWidth(),
                    icon = "search",
                )
                return
            }
            val footer: @Composable () -> Unit = {
                if (browse.searched == search && browse.offset == browse.loadedFrom && loaded < browse.total) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        browse.moreFailed?.let {
                            val failed = translated("oneconfig.page.hotwire.modrinth.more_failed", "Couldn't load more: %s", it)
                            Announce(failed)
                            Text(failed, color = theme.textColorSecondary, fontSize = 12.sp)
                        }
                        TextButton(translated("oneconfig.page.hotwire.modrinth.more", "Load more"), { browse.offset = loaded })
                    }
                }
            }
            ResultList(shown, { it.first.projectId }, footer, browse.list) { (hit, update) ->
                RowIcon(hit.iconUrl ?: hit.projectId) { hit.iconUrl?.let { HotwireBridge.iconFor(it).toString() } }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(hit.title, color = theme.textColor, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(hit.author.takeIf { it.isNotBlank() }?.let { translated("oneconfig.header.byline", "by %s", it) }, hit.description).joinToString(" · "),
                        color = theme.textColorSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(translated("oneconfig.page.hotwire.modrinth.downloads", "%s downloads", "%,d".format(Locale.getDefault(Locale.Category.FORMAT), hit.downloads)), color = theme.textColorSecondary, fontSize = 12.sp)
                // the button Hotwire's downloads warning promises beside each mod
                IconButton(
                    "external-link",
                    translated("oneconfig.page.hotwire.modrinth.open_named", "Open %s on Modrinth", hit.title),
                    // off the game thread, which a browser launcher can hold for seconds
                    { CompletableFuture.runAsync { runCatching { NetworkUtils.browseLink("https://modrinth.com/project/${hit.projectId}") } } },
                )
                if (!mods) {
                    PackButton(bridge, tabs.kind, hit)
                } else if (update != null) {
                    TextButton(
                        translated("oneconfig.page.hotwire.modrinth.update", "Update"),
                        { onUpdate(update, hit) },
                        style = ControlStyle.Primary,
                        contentDescription = translated("oneconfig.page.hotwire.modrinth.update_named", "Update %s", hit.title),
                    )
                } else {
                    TextButton(
                        translated("oneconfig.page.hotwire.modrinth.install", "Install"),
                        { onInstall(hit) },
                        style = ControlStyle.Primary,
                        contentDescription = translated("oneconfig.page.hotwire.modrinth.install_named", "Install %s", hit.title),
                    )
                }
            }
        }
    }
}

private val HotwireBridge.StoreKind.label
    get() = when (this) {
        HotwireBridge.StoreKind.Mod -> translated("oneconfig.page.hotwire.kind.mod", "Mods")
        HotwireBridge.StoreKind.ResourcePack -> translated("oneconfig.page.hotwire.kind.resource_pack", "Resource packs")
        HotwireBridge.StoreKind.Shader -> translated("oneconfig.page.hotwire.kind.shader", "Shaders")
        HotwireBridge.StoreKind.DataPack -> translated("oneconfig.page.hotwire.kind.data_pack", "Data packs")
    }

/** What can be done with a pack from the store where it is now, as Hotwire's own store offers */
@Composable
private fun PackButton(bridge: HotwireBridge, kind: HotwireBridge.StoreKind, hit: HotwireBridge.StoreHit) {
    val theme = LocalTheme.current
    var state by remember(kind, hit.projectId) { mutableStateOf<HotwireBridge.PackState?>(null) }
    val busy = hit.projectId in workingPacks
    // nothing tells the page when a download ends, another shader takes over, or Hotwire has read the folder
    LaunchedEffect(kind, hit.projectId) {
        while (true) {
            state = bridge.packState(kind, hit.projectId)
            delay(PACK_POLL_MILLIS)
        }
    }

    fun run(action: () -> CompletableFuture<HotwireBridge.Result>) {
        // a second click before the button is drawn again mustn't start it twice
        if (!workingPacks.add(hit.projectId)) return
        action().whenComplete { result, error ->
            Platform.screen().runOnUiThread {
                workingPacks -= hit.projectId
                notifyHotwireResult(
                    bridge,
                    // Hotwire names a pack it couldn't get by the id it was asked for
                    result?.let { HotwireBridge.Result(it.ok, it.message.replace(hit.projectId, hit.title), refused = it.refused) }
                        ?: HotwireBridge.Result(false, (error?.cause ?: error)?.message.orEmpty()),
                )
            }
        }
    }

    when (val now = state) {
        null -> {}
        HotwireBridge.PackState.Downloading -> Text(translated("oneconfig.page.hotwire.pack.downloading", "Downloading…"), color = theme.textColorSecondary, fontSize = 12.sp)
        HotwireBridge.PackState.NeedsWorld -> Text(translated("oneconfig.page.hotwire.pack.needs_world", "Open a world"), color = theme.textColorSecondary, fontSize = 12.sp)
        else -> {
            val label = when {
                busy -> translated("oneconfig.page.hotwire.pack.working", "Working on it…")
                now == HotwireBridge.PackState.Missing -> translated("oneconfig.page.hotwire.pack.download", "Download")
                now == HotwireBridge.PackState.Off -> translated("oneconfig.page.hotwire.pack.turn_on", "Turn on")
                else -> translated("oneconfig.page.hotwire.pack.turn_off", "Turn off")
            }
            TextButton(
                label,
                {
                    // a toggle turns over whatever the state is, so one that changed since it was shown only shows again
                    state = bridge.packState(kind, hit.projectId)
                    if (state == now) run { if (now == HotwireBridge.PackState.Missing) bridge.fetchPack(kind, hit.projectId) else bridge.togglePack(kind, hit.projectId) }
                },
                style = if (now == HotwireBridge.PackState.On) ControlStyle.Secondary else ControlStyle.Primary,
                enabled = !busy,
                contentDescription = "$label: ${hit.title}",
            )
        }
    }
}

// the packs being downloaded or turned over, which outlive their rows, as those go while scrolled away
private val workingPacks = mutableStateSetOf<String>()

private const val PACK_POLL_MILLIS = 500L

/** Updates Hotwire found on Modrinth for the installed mods, from the session's shared [HotwireUpdates] */
@Composable
private fun UpdatesSource(bridge: HotwireBridge, onUpdate: (HotwireBridge.StoreUpdate) -> Unit) {
    val theme = LocalTheme.current
    LaunchedEffect(HotwireBridge.revision) { HotwireUpdates.ensure() }

    val query = pageSearchQuery().trim()
    val current = HotwireUpdates.found?.getOrNull()
    when {
        current == null -> UnknownUpdates(Modifier.fillMaxWidth())
        current.isEmpty() -> EmptyState(translated("oneconfig.page.hotwire.updates.none", "Everything is up to date."), Modifier.fillMaxWidth(), icon = "check-circle")
        else -> {
            val matching = current.filter { query.isEmpty() || it.name.contains(query, true) || it.modId.contains(query, true) }
            if (matching.isEmpty()) {
                EmptyState(translated("oneconfig.page.hotwire.no_match", "Nothing matches."), Modifier.fillMaxWidth(), icon = "search")
                return
            }
            ResultList(matching, { it.modId }) { update ->
                RowIcon(update.modId to update.installedVersion) { modIconPath(bridge, update.modId, update.installedVersion) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(update.name, color = theme.textColor, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${update.installedVersion} → ${update.newVersion}", color = theme.textColorSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(
                    translated("oneconfig.page.hotwire.modrinth.update", "Update"),
                    { onUpdate(update) },
                    style = ControlStyle.Primary,
                    contentDescription = translated("oneconfig.page.hotwire.modrinth.update_named", "Update %s", update.name),
                )
            }
        }
    }
}

/** A scrolling column of rows styled like the Hotwire page's list view */
@Composable
private fun <T> ResultList(
    items: List<T>,
    key: (T) -> Any,
    footer: @Composable () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    row: @Composable RowScope.(T) -> Unit,
) {
    ScrollContainer(listState, Modifier.fillMaxSize(), gutter = PageGutter) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = PageGutter),
            modifier = Modifier.fillMaxSize(),
        ) {
            // keyed, so a row keeps its focus and icon when the list above it changes
            items(items, key = key) { item ->
                Card(Modifier.fillMaxWidth().height(56.dp)) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) { row(item) }
                }
            }
            item { footer() }
        }
    }
}

/** The wait for a plan, which for a Modrinth mod is Hotwire downloading it and what it needs */
@Composable
// the spinner and its cancel button are laid out by the parent column
@Suppress("MultipleEmitters")
private fun PlanLoading(bridge: HotwireBridge, tag: String, onCancel: () -> Unit) {
    val theme = LocalTheme.current
    val download = rememberDownloadWatch(bridge, tag)
    val current = download.progress
    val percent = (download.fraction * 100).toInt()
    Text(
        when {
            // a Modrinth plan asks Modrinth first, so there may not be a jar to read yet
            current == null -> translated("oneconfig.page.hotwire.switch.checking", "Checking what this changes…")
            current.paused -> translated("oneconfig.page.hotwire.add.paused", "Paused at %s%%", percent)
            else -> translated("oneconfig.page.hotwire.add.downloading", "Downloading… %s%%", percent)
        },
        color = theme.textColorSecondary,
        fontSize = 14.sp,
    )
    if (current != null) ProgressBar(download.fraction, Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (current != null) {
            val label = if (current.paused) translated("oneconfig.page.hotwire.add.resume", "Resume") else translated("oneconfig.page.hotwire.add.pause", "Pause")
            TextButton(label, { bridge.pauseDownloads(tag, !current.paused) })
        }
        TextButton(translated("oneconfig.page.hotwire.add.cancel", "Cancel"), onCancel)
    }
}

/** What Hotwire would do with the chosen jar and the choices it offers, then its progress once one is picked */
@Composable
private fun PlanCard(
    bridge: HotwireBridge,
    reading: Boolean,
    plan: HotwireBridge.JarPlan?,
    icon: String?,
    tag: String,
    started: Boolean,
    // false once an action was started, when another mustn't be
    onStart: () -> Boolean,
    onBack: () -> Unit,
) {
    val theme = LocalTheme.current
    // the outcome of the chosen action once Hotwire reports it
    var outcome by remember(plan) { mutableStateOf<HotwireBridge.Result?>(null) }
    var working by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(started, outcome) {
        working = false
        while (started && outcome == null) {
            withFrameNanos {
                val progress = bridge.progress()
                working = progress != null
                fraction = progress ?: 0f
            }
        }
    }

    AddCard {
        if (reading || plan == null) {
            PlanLoading(bridge, tag, onCancel = onBack)
            return@AddCard
        }
        // read out once the plan is known, refusals included, as the narrator reads only controls
        Announce((listOf(plan.title, plan.detail) + plan.lines).filter { it.isNotBlank() }.joinToString(" "))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (icon != null) Icon(icon, color = theme.textColor, modifier = Modifier.size(48.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(plan.title, color = theme.textColor, fontSize = 18.sp)
                if (plan.detail.isNotBlank()) Text(plan.detail, color = theme.textColorSecondary, fontSize = 13.sp)
            }
        }
        // scrolls on its own, so a plan with many lines can't push its buttons out of the card
        ScrollContainer(modifier = Modifier.weight(1f, fill = false)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                plan.lines.forEach { Text("• $it", color = theme.textColor, fontSize = 13.sp) }
            }
        }
        if (started) {
            val done = outcome
            Text(
                when {
                    done != null -> bridge.describe(done)
                    working -> translated("oneconfig.page.hotwire.add.working", "Hotwire is working on it… %s%%", (fraction * 100).toInt())
                    else -> translated("oneconfig.page.hotwire.add.waiting", "Waiting for Hotwire…")
                },
                color = theme.textColorSecondary,
                fontSize = 13.sp,
            )
            if (working) ProgressBar(fraction, Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), onBack)
            if (!started) {
                plan.actions.forEach { action ->
                    TextButton(action.label, onClick = {
                        if (!onStart()) return@TextButton
                        action.attempt().whenComplete { result, _ ->
                            Platform.screen().runOnUiThread {
                                outcome = result
                                notifyHotwireResult(bridge, result)
                                HotwireUpdates.refreshWhenDone(result.appliedNow + result.atNextStart)
                            }
                        }
                    }, style = if (action.primary) ControlStyle.Primary else ControlStyle.Secondary, contentDescription = spokenWith(action.label, listOf(plan.title) + plan.lines.takeIf { action.primary }.orEmpty()))
                }
            }
        }
    }
}
