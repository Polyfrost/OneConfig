package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.future.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.polyfrost.design.ui.a11y.A11y
import org.polyfrost.design.ui.a11y.Announce
import org.polyfrost.design.ui.components.Card
import org.polyfrost.design.ui.components.Checkbox
import org.polyfrost.design.ui.components.Chip
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.EmptyState
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.LoadState
import org.polyfrost.design.ui.components.MenuAction
import org.polyfrost.design.ui.components.MenuSeparator
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.ProgressBar
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.notifications.v1.Notification
import org.polyfrost.oneconfig.api.notifications.v1.NotificationAction
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.notifications.v1.NotificationsManager
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.components.HeaderMenu
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.originalMenuEntry
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.navigation.graph.HotwireAddRoute
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.PageGutter
import org.polyfrost.oneconfig.internal.ui.shell.pageSearchQuery
import org.polyfrost.oneconfig.internal.ui.shell.rememberPageTabEntry
import org.polyfrost.oneconfig.internal.ui.shell.rememberRestorableLazyGridState
import org.polyfrost.oneconfig.utils.v1.ClipboardHelper
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor

/** Whether mods show as full-width rows rather than tiles, kept for the session */
private var listLayout by mutableStateOf(false)

/**
 * The updates Hotwire found on Modrinth, checked once per session and again whenever an update or add made here
 * finishes or Hotwire switched mods since, so the Hotwire page and the Updates tab share one answer instead of each
 * asking Modrinth; while the player has Hotwire's own checks off, only a check they ask for runs
 */
object HotwireUpdates {
    // outlives the page, so leaving it doesn't cancel a batch that is being applied
    private val uiScope = CoroutineScope(SupervisorJob() + Executor { Platform.screen().runOnUiThread(it) }.asCoroutineDispatcher())

    /** Null until the first check has answered */
    var found by mutableStateOf<Result<List<HotwireBridge.StoreUpdate>>?>(null)
        private set

    val modIds: Set<String> get() = found?.getOrNull()?.mapTo(HashSet()) { it.modId }.orEmpty()

    /** The name of the update the running batch is on, or null when no batch is running */
    var updating by mutableStateOf<String?>(null)
        private set

    /** Whether a check is running */
    var checking by mutableStateOf(false)
        private set

    // the revision the last check saw, so one made before Hotwire switched mods is made again
    private var checkedAt: Int? = null

    // so a check that answers after a later one doesn't replace its answer
    private var checks = 0

    /** Checks on first use, and again once Hotwire changed mods since the last check */
    fun ensure() {
        if (checkedAt != HotwireBridge.revision && HotwireBridge.instance?.updateCheckOn == true) check()
    }

    /**
     * Has the grid read the mods once the change Hotwire was just given has finished, drops the updates of the [changed]
     * mods, and checks again unless Hotwire's checks are off
     */
    fun refreshWhenDone(changed: Collection<String>) {
        val bridge = HotwireBridge.instance ?: return
        bridge.awaitIdle().whenComplete { _, _ ->
            HotwireBridge.invalidate()
            // an update can run as a copy, which Hotwire names apart from the mod its offer was for
            val updated = changed + bridge.mods().filter { it.id in changed }.mapNotNull { it.copyOf }
            found = found?.map { all -> all.filterNot { it.modId in updated } }
            // one the player asked for that still runs saw the mods as they were
            if (bridge.updateCheckOn || checking) check()
        }
    }

    /** Asks Modrinth now, which is also how a player with Hotwire's checks off asks for one */
    fun check() {
        val bridge = HotwireBridge.instance ?: return
        checkedAt = HotwireBridge.revision
        val check = ++checks
        checking = true
        bridge.checkUpdates().whenComplete { updates, error ->
            if (check != checks) return@whenComplete
            checking = false
            // a failed check keeps the last list shown, and the next use tries again
            if (error != null) checkedAt = null
            if (error == null || found?.isSuccess != true) found = if (error == null) Result.success(updates) else Result.failure(error.cause ?: error)
        }
    }

    /** Forgets what was found while Hotwire's checks are off, so the player can ask again once it may no longer hold */
    fun forgetUnlessChecked() {
        if (HotwireBridge.instance?.updateCheckOn != false) return
        // a check still running saw things as they were too
        checks++
        checking = false
        found = null
    }

    /** Update plans waiting to be confirmed, each with the name of what it updates, and what to do with the mods they changed */
    class Review(val plans: List<Pair<String, Result<HotwireBridge.JarPlan>>>, val onDone: (Set<String>) -> Unit)

    var review by mutableStateOf<Review?>(null)
        private set

    /** Whether Hotwire is working out the plans for a [review] */
    var planning by mutableStateOf(false)
        private set

    private var planningJob: Job? = null

    /** The tag of the downloads the planning started */
    var planTag by mutableStateOf("")
        private set

    // the revision the review's plans were made at
    private var reviewedAt = 0

    /** Plans [updates] for a [review], since a plan can change more mods than were picked */
    fun reviewUpdates(updates: List<HotwireBridge.StoreUpdate>, onDone: (Set<String>) -> Unit) {
        val bridge = HotwireBridge.instance ?: return
        // set before planning starts, so a second click before the bar redraws plans nothing more
        if (planning || review != null) return
        planning = true
        val tag = HotwireBridge.newTag()
        planTag = tag
        reviewedAt = HotwireBridge.revision
        planningJob = uiScope.launch {
            try {
                review = Review(bridge.planUpdates(updates, tag), onDone)
            } finally {
                // a planning that was dismissed mustn't end one started since
                if (planTag == tag) planning = false
            }
        }
    }

    /** Drops a review planned before Hotwire changed mods, whose plans no longer hold */
    fun dropStaleReview() {
        if ((review != null || planning) && reviewedAt != HotwireBridge.revision) dismissReview()
    }

    fun dismissReview() {
        // planning is what downloads the jars, which nothing would use now
        if (planning) HotwireBridge.instance?.stopDownloads(planTag)
        planningJob?.cancel()
        // not left to the job, which may be cancelled before it ever runs
        planning = false
        review?.plans?.forEach { it.second.getOrNull()?.onCancel() }
        review = null
    }

    /** Applies the plans in the [review] with whatever Hotwire allows them, live or at the next launch */
    fun acceptReview() {
        val accepted = review ?: return
        val bridge = HotwireBridge.instance ?: return
        review = null
        uiScope.launch {
            val said = ArrayList<String>()
            val faulted = ArrayList<String>()
            val problems = ArrayList<String>()
            val applied = HashSet<String>()
            val alone = HotwireBridge.aloneIn(accepted.plans)
            try {
                for ((name, plan) in accepted.plans) {
                    updating = name
                    val skipped = HotwireBridge.skipReason(plan, alone)
                    if (skipped != null) {
                        plan.getOrNull()?.onCancel()
                        problems += "$name: $skipped"
                        continue
                    }
                    val result = plan.getOrThrow().actions.first { it.primary }.attempt().await()
                    when {
                        result.faults -> faulted += "$name: ${bridge.describe(result)}"
                        result.ok -> said += bridge.describe(result)
                        else -> problems += "$name: ${bridge.describe(result)}"
                    }
                    applied += result.appliedNow + result.atNextStart
                }
            } finally {
                updating = null
                refreshWhenDone(applied)
            }
            val summary = said.distinct().joinToString(" ")
            accepted.onDone(applied)
            A11y.announce(listOf(summary, faulted.joinToString(" "), problems.joinToString(" ")).filter { it.isNotBlank() }.joinToString(" "))
            if (summary.isNotBlank()) Notifications.success("Hotwire", summary)
            if (faulted.isNotEmpty()) Notifications.warning("Hotwire", faulted.joinToString(" "))
            if (problems.isNotEmpty()) Notifications.error("Hotwire", problems.joinToString(" "))
        }
    }
}

/** Whether Hotwire is installed, which is the only time its page is offered */
val isHotwireInstalled: Boolean get() = ModInfo.loadedMods.any { it.id == "hotwire" }

/** Hotwire's mod info, for crediting its authors beside the page title */
fun hotwireInfo(): ModInfo? = ModInfo.loadedMods.firstOrNull { it.id == "hotwire" }

val openHotwireScreen = Runnable { HotwireBridge.instance?.openScreen() }

/** Reports what Hotwire says came of a change */
internal fun notifyHotwireResult(bridge: HotwireBridge, result: HotwireBridge.Result) {
    val message = bridge.describe(result)
    // read out too, as notifications aren't
    A11y.announce(message)
    when {
        result.faults -> Notifications.warning("Hotwire", message)
        result.ok -> Notifications.success("Hotwire", message)
        result.needsReopen -> Notifications.info("Hotwire", message)
        else -> {
            Notifications.builder("Hotwire", message).type(NotificationType.ERROR).apply {
                // it stays up so there's time to press the button, which dismisses it
                if (!result.refused) {
                    persistent()
                    action(NotificationAction(translated("oneconfig.page.hotwire.report.copy", "Copy bug report"), true) { copyHotwireReport(bridge.writeReport(message)) })
                }
            }.send()
        }
    }
}

/** A file for the clipboard, so a report pastes as an attachment */
private class FileSelection(private val file: Path) : Transferable {
    override fun getTransferDataFlavors() = arrayOf(DataFlavor.javaFileListFlavor)

    override fun isDataFlavorSupported(flavor: DataFlavor) = flavor == DataFlavor.javaFileListFlavor

    override fun getTransferData(flavor: DataFlavor): Any {
        if (!isDataFlavorSupported(flavor)) throw UnsupportedFlavorException(flavor)
        return listOf(file.toFile())
    }
}

/** Copies a bug report once Hotwire has written it */
internal fun copyHotwireReport(report: CompletableFuture<Path>) {
    report.whenComplete { file, error ->
        Platform.screen().runOnUiThread {
            if (file != null) {
                copyReportFile(file)
            } else {
                Notifications.error(
                    "Hotwire",
                    translated("oneconfig.page.hotwire.report.failed", "The bug report couldn't be written: %s", (error?.cause ?: error)?.message ?: ""),
                )
            }
        }
    }
}

/** Copies a bug report, or where it is when the clipboard can't hold a file */
internal fun copyReportFile(file: Path) {
    when {
        ClipboardHelper.setTransferable(FileSelection(file)) ->
            Notifications.success("Hotwire", translated("oneconfig.page.hotwire.report.copied", "Bug report copied. Paste it wherever you're asking for help."))
        ClipboardHelper.setString(file.toString()) ->
            Notifications.info("Hotwire", translated("oneconfig.page.hotwire.report.path_copied", "Bug report written, and its location copied."))
        else -> Notifications.info("Hotwire", translated("oneconfig.page.hotwire.report.written", "Your bug report is at %s.", file))
    }
}

/** Icon files per mod id and version, blank for none, so each jar is read once and each icon is one file wherever it shows */
private val iconPaths = ConcurrentHashMap<Pair<String, String>, String>()

/** The file holding a mod's icon, or null when its jar has none; reads the jar the first time, so not on the UI thread */
internal fun modIconPath(bridge: HotwireBridge, id: String, version: String): String? =
    iconPaths.computeIfAbsent(id to version) { runCatching { bridge.icon(id) }.getOrNull().orEmpty() }.ifEmpty { null }

@Composable
internal fun ModIcon(
    bridge: HotwireBridge,
    id: String,
    version: String,
    size: Int,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val key = id to version
    // null while the jar is read, and blank once it's known to have no icon
    val path by produceState(iconPaths[key], key) {
        value = withContext(ioDispatcher) { modIconPath(bridge, id, version).orEmpty() }
    }
    // keeps names lined up while an icon loads
    Box(Modifier.size(size.dp)) {
        path?.let { IconOrPlaceholder(it) }
    }
}

/** The icon at [path], or OneConfig's stand-in when it's blank, so a mod without one isn't left an empty space */
@Composable
internal fun IconOrPlaceholder(path: String) {
    val theme = LocalTheme.current
    if (path.isEmpty()) {
        Icon("default_mod", color = theme.textColorSecondary, modifier = Modifier.fillMaxSize())
    } else {
        Icon(path, color = theme.textColor, modifier = Modifier.fillMaxSize())
    }
}

/** What shows while the updates aren't known: a check running or failed, or one to ask for while Hotwire's checks are off */
@Composable
internal fun UnknownUpdates(modifier: Modifier = Modifier) {
    val failed = HotwireUpdates.found?.exceptionOrNull()
    when {
        HotwireUpdates.checking || (failed == null && HotwireBridge.instance?.updateCheckOn != false) ->
            EmptyState(translated("oneconfig.page.hotwire.updates.checking", "Checking for updates…"), modifier, state = LoadState.Loading)
        failed != null -> EmptyState(
            translated("oneconfig.page.hotwire.updates.failed", "Couldn't check for updates"),
            modifier,
            state = LoadState.Error(failed.message.orEmpty()),
            onRetry = HotwireUpdates::check,
        )
        else -> EmptyState(
            translated("oneconfig.page.hotwire.updates.off", "Update checks are off"),
            modifier,
            icon = "refresh",
            text = translated("oneconfig.page.hotwire.updates.off.text", "Hotwire's settings have it check only when you ask."),
            action = { TextButton(translated("oneconfig.page.hotwire.updates.check", "Check for updates"), "refresh", HotwireUpdates::check) },
        )
    }
}

@Composable
internal fun HotwireUnavailable(text: String = translated("oneconfig.page.hotwire.unavailable", "Hotwire is not available.")) {
    Box(Modifier.fillMaxSize().padding(horizontal = PageGutter), contentAlignment = Alignment.Center) {
        EmptyState(text, icon = "lightning-01")
    }
}

/** Why mods can't be changed while Hotwire searches for the broken one */
internal fun searchRunning() = translated("oneconfig.page.hotwire.find.running", "Finish or stop the search for the broken mod first.")

private const val UPDATES_FILTER = "updates"
private const val LIBRARIES_FILTER = "libraries"

/** Every mod Hotwire can switch, in a denser grid than the mods page, where picked mods are turned on or off live */
@Composable
fun Hotwire() {
    val bridge = HotwireBridge.instance ?: return HotwireUnavailable()

    // read again once Hotwire changed anything, as it may have been accepted in Hotwire's own screen
    var prompt by remember(HotwireBridge.revision) { mutableStateOf(bridge.openingPrompt()) }
    prompt?.let {
        OpeningPromptCard(it) { prompt = null }
        return
    }

    val revision = HotwireBridge.revision
    val states = remember(revision) { bridge.mods() }
    if (states.isEmpty()) return HotwireUnavailable(bridge.unavailable() ?: translated("oneconfig.page.hotwire.switch.starting", "Hotwire is still starting, so mods can't be switched yet."))
    LaunchedEffect(revision) {
        HotwireUpdates.ensure()
        HotwireUpdates.dropStaleReview()
    }
    // a plan only holds for now, so it doesn't wait for the page to be opened again
    DisposableEffect(Unit) { onDispose { HotwireUpdates.dismissReview() } }
    val availableUpdates = HotwireUpdates.modIds
    val navigation = LocalShell.current.navigation
    val entryId = rememberPageTabEntry()
    val filters = navigation.pageTab(entryId).orEmpty().split(' ').toSet()
    fun toggleFilter(filter: String) =
        navigation.selectPageTab(entryId, (if (filter in filters) filters - filter else filters + filter).joinToString(" "))
    val onlyUpdates = UPDATES_FILTER in filters
    // hidden unless asked for, as Hotwire's own list does, since they're only there for other mods
    val showLibraries = LIBRARIES_FILTER in filters
    val query = pageSearchQuery().trim()
    val mods = remember(states, query, onlyUpdates, showLibraries, availableUpdates) {
        states
            // a jar inside another mod's has no switch of its own, as Hotwire's own list shows it only under that mod
            .filter { !it.nested && (showLibraries || !it.library) }
            .filter { (query.isEmpty() || it.name.contains(query, true) || it.id.contains(query, true)) && (!onlyUpdates || it.id in availableUpdates) }
            .sortedBy { it.name.lowercase() }
    }
    val selected = remember { mutableStateSetOf<String>() }
    // a mod Hotwire no longer lists or can no longer switch, like one an update replaced with a copy, has no tile to unpick it by
    LaunchedEffect(states) { selected.retainAll(states.filter { it.switchable }.mapTo(HashSet()) { it.id }) }
    var dialog by remember { mutableStateOf<HotwireDialog?>(null) }
    // the mod to delete once that's confirmed
    var deleting by remember { mutableStateOf<HotwireBridge.ModState?>(null) }
    var touring by remember { mutableStateOf(!OneConfigConfig.hotwireTourSeen) }
    // a profile switch or a match with another player, which goes ahead once confirmed
    var review by remember { mutableStateOf<PlanReview?>(null) }
    val pending = remember(revision) { bridge.pendingTasks() }
    val search = remember(revision) { bridge.brokenModSearch() }
    // nothing else is switched until the search ends, nor are settings changed that putting its mods back goes by
    val searching = search?.underWay == true
    LaunchedEffect(searching) { if (searching) selected.clear() }
    val cutOff = remember(revision) { if (search == null) bridge.cutOffSearch() else emptyList() }
    // one that left nothing off is over, but until it's forgotten Hotwire takes the next switch of its mods for part of it
    LaunchedEffect(revision) { if (search == null && cutOff.isEmpty() && revision == HotwireBridge.revision) bridge.forgetCutOffSearch() }
    // read again as the dialog closes, as saving one there switches nothing
    val currentProfile = remember(revision, dialog) { bridge.currentProfile() }

    // bumped to drop the plan asked for last, so one that answers late can't take another's place
    var planRequest by remember { mutableIntStateOf(0) }
    var plannedAt by remember { mutableIntStateOf(revision) }

    fun dropPlan() {
        planRequest++
        review?.plan?.cancel()
        review = null
    }
    // a plan only holds for the mods there were when it was made
    LaunchedEffect(revision) { if (revision != plannedAt) dropPlan() }
    // one still on its way mustn't come up over a dialog opened or updates planned since
    LaunchedEffect(dialog, deleting, HotwireUpdates.planning) { if (dialog != null || deleting != null || HotwireUpdates.planning) dropPlan() }
    DisposableEffect(Unit) { onDispose { dropPlan() } }

    // runs [onDone] once the plan went through, and without [always] only asks when Hotwire refuses or has to reopen the world
    fun plan(title: String, planned: CompletableFuture<HotwireBridge.Plan>, always: Boolean = true, onDone: () -> Unit = {}) {
        dialog = null
        dropPlan()
        HotwireUpdates.dismissReview()
        plannedAt = HotwireBridge.revision
        val request = planRequest
        planned.whenComplete { plan, error ->
            Platform.screen().runOnUiThread {
                when {
                    request != planRequest -> plan?.cancel()
                    plan == null -> notifyHotwireResult(bridge, HotwireBridge.Result(false, (error?.cause ?: error)?.message.orEmpty(), refused = true))
                    always || !plan.canApply || plan.needsReopen -> review = PlanReview(title, plan, onDone)
                    else -> applyPlan(bridge, plan, onDone)
                }
            }
        }
    }

    // planned rather than left to the search, which forgets its mods before it turns them on, also when that's refused
    fun turnBackOn(mods: List<String>, forget: () -> Unit) =
        plan(translated("oneconfig.page.hotwire.find.cut_off.turn_on", "Turn them back on"), bridge.plan(HotwireBridge.Change(on = mods)), always = false, onDone = forget)

    // Hotwire's warning before its first download, and the match that waits for it, as one that adds mods is refused until then
    var warning by remember { mutableStateOf<Pair<HotwireBridge.OpeningPrompt, () -> Unit>?>(null) }

    fun match(player: HotwireBridge.OtherPlayer, adds: Boolean) {
        val go = { plan(translated("oneconfig.page.hotwire.players.match", "Match %s's mods", player.name), bridge.planMatchPlayer(player.id)) }
        val unread = if (adds) bridge.downloadsWarning() else null
        if (unread == null) return go()
        dialog = null
        warning = unread to go
    }

    // until it's queued, when Pending tasks has it instead
    val urgent = remember(revision) { bridge.urgentUpdate() }
        ?.takeUnless { pending.any { task -> task.modId == "hotwire" && task.kind == HotwireBridge.PendingTask.Kind.Update } }
    val gridState = rememberRestorableLazyGridState("hotwire")
    val theme = LocalTheme.current
    warning?.let { (unread, go) ->
        // planning the match downloads its mods, which someone who went to Hotwire's own screen didn't ask for
        OpeningPromptCard(unread, onOpenHotwire = { warning = null }) {
            warning = null
            go()
        }
        return
    }
    HeaderMenu {
        listOf(
            MenuAction(translated("oneconfig.page.hotwire.find.title", "Find the broken mod"), { dialog = HotwireDialog.BrokenMod }, icon = "search", enabled = search == null && cutOff.isEmpty()),
            MenuAction(translated("oneconfig.page.hotwire.history.title", "History"), { dialog = HotwireDialog.History }, icon = "undo"),
            MenuAction(translated("oneconfig.page.hotwire.players.title", "Players in this world"), { dialog = HotwireDialog.Players }, icon = "group", enabled = !searching),
            MenuAction(translated("oneconfig.page.hotwire.settings.title", "Hotwire settings"), { dialog = HotwireDialog.Settings }, icon = "settings", enabled = !searching),
            MenuSeparator,
            // a page's own entries replace the one the header adds
            originalMenuEntry(openHotwireScreen),
        )
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            urgent?.let { UrgentBanner(bridge, it) }
            search?.let { BrokenModBanner(bridge, it) { turnBackOn(it.off, it::end) } }
            if (cutOff.isNotEmpty()) CutOffBanner(bridge, cutOff) { turnBackOn(cutOff, bridge::forgetCutOffSearch) }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = PageGutter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip(translated("oneconfig.page.hotwire.filter.updates", "Has update"), onlyUpdates, { toggleFilter(UPDATES_FILTER) }, icon = "refresh")
                Chip(translated("oneconfig.page.hotwire.filter.libraries", "Libraries"), showLibraries, { toggleFilter(LIBRARIES_FILTER) }, icon = "layers")
                Spacer(Modifier.weight(1f))
                if (pending.isNotEmpty() || dialog == HotwireDialog.Pending) {
                    TextButton(translated("oneconfig.page.hotwire.pending.button", "Pending (%s)", pending.size), "list", { dialog = HotwireDialog.Pending })
                }
                // named after the one on now, as Hotwire's own screen does
                TextButton(currentProfile ?: translated("oneconfig.page.hotwire.profiles.button", "Profiles"), "profiles", { dialog = HotwireDialog.Profiles }, Modifier.widthIn(max = 200.dp), enabled = !searching)
                TextButton(translated("oneconfig.page.hotwire.report.title", "Bug report"), "alert-circle", { dialog = HotwireDialog.Report })
                IconSegments(
                    listOf(
                        IconSegment(false, "grid", translated("oneconfig.page.hotwire.layout.grid", "Grid")),
                        IconSegment(true, "list", translated("oneconfig.page.hotwire.layout.list", "List")),
                    ),
                    listLayout,
                ) { listLayout = it }
            }
            // Hotwire's off and a mod card's switch look alike but do different things
            Text(
                translated(
                    "oneconfig.page.hotwire.hint",
                    "Mods turned off here are unloaded for every profile. The switch on a mod's card only pauses it for the current profile.",
                ),
                Modifier.padding(horizontal = PageGutter),
                theme.textColorSecondary,
                fontSize = 12.sp,
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (mods.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(horizontal = PageGutter), contentAlignment = Alignment.Center) {
                        // with only updates shown, an empty grid can also mean the updates aren't known yet
                        if (!onlyUpdates || HotwireUpdates.found?.isSuccess == true) {
                            EmptyState(translated("oneconfig.page.hotwire.no_match", "Nothing matches."), icon = "search")
                        } else {
                            UnknownUpdates()
                        }
                    }
                } else {
                    // only when there are tiles, as an empty grid would still take the clicks meant for the state above
                    ClearOfSwitchBar {
                        ScrollContainer(gridState, Modifier.fillMaxSize(), gutter = PageGutter) {
                            LazyVerticalGrid(
                                state = gridState,
                                columns = if (listLayout) GridCells.Fixed(1) else GridCells.Adaptive(140.dp),
                                verticalArrangement = Arrangement.spacedBy(if (listLayout) 8.dp else 19.dp),
                                horizontalArrangement = Arrangement.spacedBy(19.dp),
                                // the last row can still scroll clear of the bar drawn over the grid
                                contentPadding = PaddingValues(start = PageGutter, end = PageGutter, bottom = SwitchBarHeight + 38.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(mods, key = { it.id }) { mod ->
                                    // a copy runs in the place of the mod whose jar it is
                                    val delete = { deleting = mod }.takeIf { !mod.on && mod.copyOf == null && !searching }
                                    HotwireTile(bridge, mod, mod.id in availableUpdates, listLayout, mod.id in selected, delete) {
                                        val refusal = when {
                                            searching -> searchRunning()
                                            mod.id in selected -> null
                                            else -> bridge.pickRefusal(mod)
                                        }
                                        when {
                                            refusal != null -> notifyCantPick(refusal)
                                            !selected.pick(mod.id, MaxSwitchedMods) -> notifyCantPick(
                                                translated(
                                                    "oneconfig.page.hotwire.switch.pick_limit",
                                                    "You can pick up to %s mods at once. Switch these first, then pick more.",
                                                    MaxSwitchedMods,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    // a fixed height the switch bar fills, so the button stays centred on it and doesn't move when it appears
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = PageGutter, end = PageGutter, bottom = 19.dp).height(SwitchBarHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                ) {
                    val picked = states.filter { it.id in selected }
                    if (picked.isNotEmpty()) SwitchBar(bridge, picked, onDeselect = { selected.removeAll(it) }, onSwitch = ::dropPlan, modifier = Modifier.weight(1f))
                    TextButton(translated("oneconfig.page.hotwire.add_mods", "Add mods"), "plus", { navigation.navigate(HotwireAddRoute) }, style = ControlStyle.Primary, enabled = !searching)
                }
            }
        }
        // one that was planned while another dialog is open waits for it, as a setting changed there can drop it
        if (dialog == null && deleting == null) HotwireUpdates.review?.let { UpdateReviewDialog(it) }
        val close = { dialog = null }
        when (dialog) {
            HotwireDialog.Report -> ReportDialog(bridge, close)
            HotwireDialog.Pending -> PendingDialog(bridge, pending, close)
            HotwireDialog.Profiles -> ProfilesDialog(bridge, { plan(translated("oneconfig.page.hotwire.profiles.switch_to", "Switch to '%s'", it), bridge.planProfile(it)) }, close)
            HotwireDialog.BrokenMod -> BrokenModDialog(bridge, close)
            HotwireDialog.History -> HistoryDialog(bridge, close)
            HotwireDialog.Players -> PlayersDialog(bridge, ::match, close)
            HotwireDialog.Settings -> HotwireSettingsDialog(bridge, close)
            null -> {}
        }
        review?.let { PlanDialog(bridge, it) { review = null } }
        deleting?.let { DeleteDialog(bridge, it) { deleting = null } }
        if (touring && !searching) {
            HotwireTour(bridge) {
                OneConfigConfig.markHotwireTourSeen()
                touring = false
            }
        }
    }
}

private val SwitchBarHeight = 56.dp

/** The dialogs the Hotwire page opens over its mods, one at a time */
private enum class HotwireDialog { Report, Pending, Profiles, BrokenMod, History, Players, Settings }

/** A plan Hotwire made for [title], and what follows once it went through */
private class PlanReview(val title: String, val plan: HotwireBridge.Plan, val onDone: () -> Unit)

/** Has Hotwire go ahead with [plan], and says how it went */
private fun applyPlan(bridge: HotwireBridge, plan: HotwireBridge.Plan, onDone: () -> Unit) {
    plan.accept().whenComplete { result, error ->
        Platform.screen().runOnUiThread {
            notifyHotwireResult(bridge, result ?: HotwireBridge.Result(false, (error?.cause ?: error)?.message.orEmpty()))
            if (result?.ok == true) onDone()
            // a profile with the same mods or adds for the next launch switch nothing, which nothing else tells of
            HotwireBridge.invalidateWhenIdle()
        }
    }
}

/** A plan that goes ahead once confirmed, saving and reopening the world around it when it has to */
@Composable
private fun PlanDialog(bridge: HotwireBridge, review: PlanReview, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    val plan = review.plan
    val back = {
        plan.cancel()
        onDismiss()
    }
    // a profile that only matches the mods on now can have nothing to change besides being the one that's on
    val lines = plan.lines.ifEmpty { listOf(translated("oneconfig.page.hotwire.plan.no_mods", "Your mods stay as they are.")) }
    // a second click before the dialog goes mustn't apply it again
    var accepted by remember(plan) { mutableStateOf(false) }
    ModalDialog(
        onDismiss = back,
        title = { DialogTitle(review.title) },
        buttons = {
            TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), back)
            if (plan.canApply) {
                val confirm = when {
                    !plan.needsReopen -> translated("oneconfig.page.hotwire.plan.apply", "Apply")
                    bridge.onServer -> translated("oneconfig.page.hotwire.plan.leave", "Leave and apply")
                    else -> translated("oneconfig.page.hotwire.plan.reopen", "Save and apply")
                }
                TextButton(
                    confirm,
                    {
                        if (!accepted) {
                            accepted = true
                            onDismiss()
                            applyPlan(bridge, plan, review.onDone)
                        }
                    },
                    style = ControlStyle.Primary,
                    contentDescription = spokenWith(confirm, lines),
                )
            }
        },
    ) {
        // read out when it opens, as the narrator reads only controls
        Announce(lines.joinToString(" "))
        lines.forEach { Text(it, color = theme.textColor, fontSize = 13.sp) }
    }
}

/** Confirms deleting [mod], in the words of Hotwire's own screen */
@Composable
private fun DeleteDialog(bridge: HotwireBridge, mod: HotwireBridge.ModState, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    val text = translated("oneconfig.page.hotwire.delete.text", "Its jar goes to your Recycle Bin or Trash, so you can get it back if you change your mind.")
    // a second click before the dialog goes mustn't ask again
    var accepted by remember(mod) { mutableStateOf(false) }
    ModalDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(translated("oneconfig.page.hotwire.delete.title", "Delete %s?", mod.name)) },
        buttons = {
            TextButton(translated("oneconfig.page.hotwire.add.cancel", "Cancel"), onDismiss)
            val delete = translated("oneconfig.page.hotwire.delete.confirm", "Delete")
            TextButton(delete, {
                if (!accepted) {
                    accepted = true
                    onDismiss()
                    bridge.deleteMod(mod.id).whenComplete { result, error ->
                        Platform.screen().runOnUiThread {
                            notifyHotwireResult(bridge, result ?: HotwireBridge.Result(false, (error?.cause ?: error)?.message.orEmpty()))
                            // a delete is no switch, so nothing else tells of it, and updates found for the mod are gone with it
                            if (result?.ok == true) HotwireUpdates.refreshWhenDone(listOf(mod.id))
                        }
                    }
                }
            }, style = ControlStyle.Danger, contentDescription = spokenWith(delete, listOf(mod.name, text)))
        },
    ) {
        // read out when it opens, as the narrator reads only controls
        Announce(text)
        Text(text, color = theme.textColor, fontSize = 13.sp)
    }
}

/** Hotwire's urgent update, which its own screen opens for, offered where the player is already looking */
@Composable
private fun UrgentBanner(bridge: HotwireBridge, urgent: HotwireBridge.UrgentUpdate) {
    val theme = LocalTheme.current
    var updating by remember { mutableStateOf(false) }
    // the update takes the newest version, which can be later than the urgent one
    val newest = bridge.newerHotwire().ifBlank { urgent.version }
    val title = translated("oneconfig.page.hotwire.urgent.title", "Hotwire needs an urgent update")
    val text = listOf(
        urgent.message,
        translated("oneconfig.page.hotwire.urgent.next_start", "Update puts Hotwire %s in your mods folder when the game closes.", newest),
    ).filter { it.isNotBlank() }.joinToString(" ")
    Card(Modifier.fillMaxWidth().padding(horizontal = PageGutter), contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon("warning", color = theme.textColor, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = theme.textColor, fontSize = 14.sp)
                Text(text, color = theme.textColorSecondary, fontSize = 12.sp)
            }
            val update = translated("oneconfig.page.hotwire.urgent.update", "Update")
            TextButton(update, {
                updating = true
                bridge.updateHotwire().whenComplete { result, error ->
                    Platform.screen().runOnUiThread {
                        updating = false
                        notifyHotwireResult(bridge, result ?: HotwireBridge.Result(false, (error?.cause ?: error)?.message.orEmpty()))
                        // what it queued shows in Pending tasks, which the page reads again
                        HotwireBridge.invalidate()
                    }
                }
            }, style = ControlStyle.Primary, enabled = !updating, contentDescription = spokenWith(update, listOf(title, text)))
        }
    }
}

/** [content] whose tiles scroll clear of the bar drawn over the grid when they take focus, where they'd be focused unseen */
// the only way to inset what focus scrolls into view, which Compose still marks experimental
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClearOfSwitchBar(content: @Composable () -> Unit) {
    val covered = with(LocalDensity.current) { (SwitchBarHeight + 19.dp).toPx() }
    val spec = remember(covered) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) =
                super.calculateScrollDistance(offset, size, (containerSize - covered).coerceAtLeast(0f))
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec, content = content)
}

/** Everything the planned updates would change, which needs confirming as it can go beyond the mods that were picked */
@Composable
private fun UpdateReviewDialog(review: HotwireUpdates.Review) {
    val theme = LocalTheme.current
    ModalDialog(
        onDismiss = HotwireUpdates::dismissReview,
        title = { DialogTitle(translated("oneconfig.page.hotwire.updates.review", "Review these updates")) },
        buttons = {
            TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), HotwireUpdates::dismissReview)
            val going = review.plans.filter { (_, plan) -> HotwireBridge.skipReason(plan, HotwireBridge.aloneIn(review.plans)) == null }
            if (going.isNotEmpty()) {
                // one that reopens the world says so on its button, as the plan's own does
                val label = going.singleOrNull()?.second?.getOrNull()?.takeIf { it.reopens }?.actions?.first { it.primary }?.label
                    ?: translated("oneconfig.page.hotwire.modrinth.update", "Update")
                TextButton(
                    label,
                    HotwireUpdates::acceptReview,
                    style = ControlStyle.Primary,
                    // the narrator reads only controls, so the one that confirms carries what it confirms
                    contentDescription = spokenWith(
                        label,
                        going.flatMap { (name, plan) -> listOf(name) + plan.getOrNull()?.lines.orEmpty() },
                    ),
                )
            }
        },
    ) {
        val shown = review.plans.map { (name, plan) ->
            val lines = plan.getOrNull()?.lines.orEmpty()
            // a refusal comes as the plan's own lines, so only a reason of another kind is added to them
            val reason = HotwireBridge.skipReason(plan, HotwireBridge.aloneIn(review.plans))?.takeIf { it != lines.joinToString(" ") }
            name to lines + listOfNotNull(reason)
        }
        // the narrator reads only controls, so what the review says, refusals included, is read out when it opens
        Announce(shown.flatMap { (name, lines) -> listOf(name) + lines }.joinToString(" "))
        shown.forEach { (name, lines) ->
            Text(name, color = theme.textColorSecondary, fontSize = 13.sp)
            lines.forEach { Text("• $it", color = theme.textColor, fontSize = 13.sp) }
        }
    }
}

/** A control's [label] followed by the [details] it acts on, for the narrator */
internal fun spokenWith(label: String, details: List<String>): String = (listOf("$label:") + details.filter { it.isNotBlank() }).joinToString(" ")

/** Hotwire's warning, which it requires be shown before it takes requests, with its reading delay */
@Composable
internal fun OpeningPromptCard(prompt: HotwireBridge.OpeningPrompt, onOpenHotwire: (() -> Unit)? = null, onDone: () -> Unit) {
    val theme = LocalTheme.current
    var wait by remember { mutableIntStateOf(prompt.waitSeconds) }
    LaunchedEffect(Unit) {
        while (wait > 0) {
            delay(1000)
            wait--
        }
    }
    // read out when it shows, as the narrator reads only controls, which wait out the delay
    Announce((listOf(prompt.title) + prompt.lines).joinToString(" "))
    Box(Modifier.fillMaxSize().padding(horizontal = PageGutter), contentAlignment = Alignment.Center) {
        Card(Modifier.widthIn(max = 560.dp), contentPadding = PaddingValues(24.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(prompt.title, color = theme.textColor, fontSize = 18.sp, textAlign = TextAlign.Center)
                prompt.lines.forEach { Text(it, color = theme.textColor, fontSize = 13.sp, textAlign = TextAlign.Center) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        if (wait > 0) "${prompt.acceptText} ($wait)" else prompt.acceptText,
                        {
                            prompt.accept()
                            onDone()
                        },
                        style = ControlStyle.Primary,
                        enabled = wait == 0,
                        // the narrator reads only controls, so the warning is read with the button that accepts it
                        contentDescription = spokenWith(prompt.acceptText, listOf(prompt.title) + prompt.lines),
                    )
                    TextButton(
                        prompt.openHotwireText,
                        {
                            prompt.acceptAndOpenHotwire()
                            (onOpenHotwire ?: onDone)()
                        },
                        enabled = wait == 0,
                        contentDescription = spokenWith(prompt.openHotwireText, listOf(prompt.title) + prompt.lines),
                    )
                }
            }
        }
    }
}

/** How far the downloads of a plan are, or null [progress] while none is; [fraction] is what a bar should show */
internal class DownloadWatch {
    var progress by mutableStateOf<HotwireBridge.DownloadProgress?>(null)
    var fraction by mutableFloatStateOf(0f)
}

/** Follows the downloads of [tag] for as long as [active] */
@Composable
internal fun rememberDownloadWatch(bridge: HotwireBridge, tag: String, active: Boolean = true): DownloadWatch {
    val watch = remember { DownloadWatch() }
    LaunchedEffect(active, tag) {
        watch.progress = null
        watch.fraction = 0f
        while (active) {
            val latest = bridge.downloadProgress(tag)
            watch.fraction = latest?.shownAfter(watch.progress, watch.fraction) ?: 0f
            watch.progress = latest
            delay(DOWNLOAD_POLL_MILLIS)
        }
    }
    return watch
}

internal const val DOWNLOAD_POLL_MILLIS = 100L

/**
 * The picked mods and what switching them does, with the button that does it, as Hotwire's own screen offers; [onSwitch]
 * runs as it's pressed, before anything is confirmed
 */
@Composable
private fun SwitchBar(bridge: HotwireBridge, picked: List<HotwireBridge.ModState>, onDeselect: (Set<String>) -> Unit, onSwitch: () -> Unit, modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    val turnOff = remember(picked) { picked.filter { it.on }.map { it.id } }
    val turnOn = remember(picked) { picked.filterNot { it.on }.map { it.id } }
    val mixed = turnOff.isNotEmpty() && turnOn.isNotEmpty()
    // a plan rather than a switch, as only a plan says what goes along and can save and reopen the world around it;
    // remembered with what it was made for, so one for another selection or from before Hotwire changed mods is never offered
    val planState = remember(turnOff, turnOn, HotwireBridge.revision) { mutableStateOf<Result<HotwireBridge.Plan>?>(null) }
    LaunchedEffect(planState) {
        planState.value = HotwireBridge.catching { bridge.plan(HotwireBridge.Change(off = turnOff, on = turnOn)).await() }
    }
    val planned = planState.value
    val plan = planned?.getOrNull()
    val pickedIds = picked.mapTo(HashSet()) { it.id }
    // the mods on that need the ones going off, which go off along with them, counted as Hotwire's own bar does
    val alongWith = remember(turnOff, HotwireBridge.revision) { turnOff.flatMap(bridge::dependents).toSet() - turnOff.toSet() }
    // turned off by Anti-Crash this session, so they may crash again until a restart, which is confirmed first
    val crashed = remember(picked) { picked.filter { !it.on && it.crashedOff } }
    var confirmingCrashed by remember(turnOff, turnOn) { mutableStateOf(false) }
    val updates = HotwireUpdates.found?.getOrNull().orEmpty().filter { it.modId in pickedIds }
    val updating = HotwireUpdates.updating
    var switching by remember { mutableStateOf(false) }
    // a switch that reopens the world, waiting to be confirmed as Hotwire's own screen does
    var reopenPlan by remember(turnOff, turnOn) { mutableStateOf<HotwireBridge.Plan?>(null) }
    val planning = HotwireUpdates.planning
    val running = switching || updating != null || planning
    var fraction by remember { mutableFloatStateOf(0f) }
    // also what isn't OneConfig's, as a change made elsewhere can end without telling anyone
    var busy by remember { mutableStateOf(false) }
    // on a timer rather than every frame, so an idle bar doesn't keep the page redrawing
    LaunchedEffect(Unit) {
        while (true) {
            val progress = bridge.progress()
            fraction = progress ?: 0f
            busy = progress != null
            delay(DOWNLOAD_POLL_MILLIS)
        }
    }
    // planning is what downloads the jars, so that's what there is to show until a plan is ready
    val download = rememberDownloadWatch(bridge, HotwireUpdates.planTag, planning)

    val label = when {
        mixed -> translated("oneconfig.page.hotwire.switch.mixed", "Switch %s", picked.size)
        turnOff.isNotEmpty() -> translated("oneconfig.page.hotwire.switch.off", "Turn off %s", turnOff.size)
        else -> translated("oneconfig.page.hotwire.switch.on", "Turn on %s", turnOn.size)
    }
    val message = when {
        updating != null -> translated("oneconfig.page.hotwire.updates.running", "Updating %s…", updating)
        // named, since Hotwire fetches one jar at a time and the bar starts over for each
        planning -> download.progress?.let { translated("oneconfig.page.hotwire.updates.downloading", "Downloading %s… %s%%", it.name, (download.fraction * 100).toInt()) }
            ?: translated("oneconfig.page.hotwire.switch.checking", "Checking what this changes…")
        running -> translated("oneconfig.page.hotwire.switch.running", "Switching… %s%%", (fraction * 100).toInt())
        planned == null -> translated("oneconfig.page.hotwire.switch.checking", "Checking what this changes…")
        else -> planned.fold({ it.lines.joinToString(" ") }) { (it.cause ?: it).message.orEmpty() }
    }
    // read out once the plan is known, refusals included, as the narrator reads only controls
    Announce(planned?.fold({ it.lines.joinToString(" ") }) { (it.cause ?: it).message.orEmpty() })
    val canSwitch = !running && plan?.canApply == true && !busy

    fun start(plan: HotwireBridge.Plan) {
        // a second click before the bar redraws mustn't switch again
        if (switching) return
        switching = true
        // mods picked while this runs stay picked
        val started = pickedIds.toSet()
        val change = HotwireBridge.Change(off = turnOff, on = turnOn)
        plan.accept().whenComplete { result, error ->
            Platform.screen().runOnUiThread {
                switching = false
                if (result?.needsReopen == true && !plan.needsReopen) {
                    // only the attempt found it needs the world reopened, where Hotwire's own screen offers that, and a plan
                    // made now offers it too unless Hotwire didn't keep what it found
                    bridge.plan(change).whenComplete { again, _ ->
                        Platform.screen().runOnUiThread { if (again?.needsReopen == true) reopenPlan = again else notifyHotwireResult(bridge, result) }
                    }
                } else {
                    notifyHotwireResult(bridge, result ?: HotwireBridge.Result(false, (error?.cause ?: error)?.message ?: ""))
                }
                // a change that failed partway leaves picked only what it didn't switch
                if (result?.ok == true) onDeselect(started) else result?.let { onDeselect(it.appliedNow.toSet()) }
            }
        }
    }

    // boxed with the dialog, whose anchor would otherwise take a gap from the row the bar sits in
    Box(modifier) {
        Row(
            modifier = Modifier
                // opaque, since the card background would let the tiles underneath show through the text
                .background(theme.popupBackground, theme.modCardShape)
                .fillMaxSize()
                // it sits over the grid, so a click on the bar mustn't pick the tile underneath
                .pointerInput(Unit) {}
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (alongWith.isEmpty()) {
                        translated("oneconfig.page.hotwire.switch.selected", "%s selected", picked.size)
                    } else {
                        translated("oneconfig.page.hotwire.switch.selected_with", "%s selected +%s that need them", picked.size, alongWith.size)
                    },
                    color = theme.textColor,
                    fontSize = 14.sp,
                )
                if (message.isNotBlank()) {
                    // the whole of a long plan shows on hovering it
                    TooltipBox(message) {
                        // focusable, so the whole plan can be read from a keyboard or controller too, and read out on focus, as a
                        // refused plan has no button that carries it
                        Text(
                            message,
                            Modifier.onFocusChanged { if (it.isFocused && A11y.keyboardMode) A11y.say(message, true) }.focusable(),
                            theme.textColorSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (running) ProgressBar(if (planning) download.fraction else fraction, Modifier.fillMaxWidth())
            }
            TextButton(translated("oneconfig.page.hotwire.switch.clear", "Clear"), {
                // the bar goes with the selection, so nothing would show the plan still coming
                if (planning) HotwireUpdates.dismissReview()
                onDeselect(pickedIds)
            })
            if (!running && updates.isNotEmpty()) {
                TextButton(translated("oneconfig.page.hotwire.updates.bar", "Update %s", updates.size), { HotwireUpdates.reviewUpdates(updates, onDeselect) })
            }
            // the narrator reads only controls, so the button carries the plan it switches by
            if (canSwitch) {
                TextButton(label, {
                    onSwitch()
                    when {
                        crashed.isNotEmpty() -> confirmingCrashed = true
                        plan.needsReopen -> reopenPlan = plan
                        else -> start(plan)
                    }
                }, style = ControlStyle.Primary, contentDescription = spokenWith(label, listOf(message)))
            }
        }
        reopenPlan?.let { if (!running) ReopenDialog(it, picked.size, bridge.onServer, onConfirm = { start(it) }, onDismiss = { reopenPlan = null }) }
        if (confirmingCrashed && plan != null && !running) {
            CrashedDialog(crashed, label, onDismiss = { confirmingCrashed = false }) { if (plan.needsReopen) reopenPlan = plan else start(plan) }
        }
    }
}

/** Confirms turning on mods Anti-Crash turned off this session, in the words of Hotwire's own screen */
@Composable
private fun CrashedDialog(crashed: List<HotwireBridge.ModState>, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val theme = LocalTheme.current
    val lines = crashed.map {
        translated(
            "oneconfig.page.hotwire.switch.crashed",
            "%s was turned off this session because it crashed. Part of it may still be stuck from that crash, so it can crash again until you restart the game.",
            it.name,
        )
    } + translated("oneconfig.page.hotwire.switch.crashed.ask", "Turn it on anyway?")
    ModalDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(translated("oneconfig.page.hotwire.switch.crashed.title", "Turned off after a crash")) },
        buttons = {
            TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), onDismiss)
            TextButton(
                confirm,
                {
                    onDismiss()
                    onConfirm()
                },
                style = ControlStyle.Primary,
                contentDescription = spokenWith(confirm, lines),
            )
        },
    ) {
        // read out when it opens, as the narrator reads only controls
        Announce(lines.joinToString(" "))
        lines.forEach { Text(it, color = theme.textColor, fontSize = 13.sp) }
    }
}

/** Confirms a switch that saves and reopens the world, or [leaves] the server, around it, in the words of Hotwire's own screen */
@Composable
private fun ReopenDialog(plan: HotwireBridge.Plan, count: Int, leaves: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    val confirm = if (leaves) {
        translated("oneconfig.page.hotwire.switch.leave", "Leave and switch %s", count)
    } else {
        translated("oneconfig.page.hotwire.switch.reopen", "Save and switch %s", count)
    }
    val title = if (leaves) {
        translated("oneconfig.page.hotwire.switch.leave.title", "Leave the server to finish this")
    } else {
        translated("oneconfig.page.hotwire.switch.reopen.title", "Reopen your world to finish this")
    }
    ModalDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(title) },
        buttons = {
            TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), onDismiss)
            TextButton(
                confirm,
                {
                    onDismiss()
                    onConfirm()
                },
                style = ControlStyle.Primary,
                contentDescription = spokenWith(confirm, plan.lines),
            )
        },
    ) {
        // read out when it opens, as the narrator reads only controls
        Announce(plan.lines.joinToString(" "))
        plan.lines.forEach { Text(it, color = theme.textColor, fontSize = 13.sp) }
    }
}

// as many as Hotwire's own screen lets be picked
internal const val MaxSwitchedMods = 5

/** Picks [id], or unpicks it when it was picked, and returns false instead when picking it would go past [most] */
internal fun MutableSet<String>.pick(id: String, most: Int): Boolean = remove(id) || (size < most && add(id))

private var pickToast: Pair<String, Notification>? = null

/** Says why a pick was refused, keeping the toast up rather than stacking another that says the same */
private fun notifyCantPick(message: String) {
    // read out too, as notifications aren't
    A11y.announce(message)
    pickToast?.let { (shown, toast) -> if (shown == message && NotificationsManager.contains(toast)) return }
    pickToast = message to Notifications.info("Hotwire", message)
}

@Composable
private fun HotwireTile(
    bridge: HotwireBridge,
    mod: HotwireBridge.ModState,
    hasUpdate: Boolean,
    list: Boolean,
    selected: Boolean,
    // null for a mod that can't be deleted now
    onDelete: (() -> Unit)?,
    onSelect: () -> Unit,
) {
    val theme = LocalTheme.current
    // the icon of a mod Hotwire turned off is greyed out, while its name stays readable, and it stays selectable so it can
    // be turned back on
    val iconAlpha = if (mod.on) 1f else 0.4f
    val nameColor = if (mod.on && mod.switchable) theme.textColor else theme.textColorSecondary
    // what the dimming, the lock and the update dot show is read out too
    val label = listOfNotNull(
        mod.name,
        translated("oneconfig.page.hotwire.tile.off", "turned off").takeUnless { mod.on },
        translated("oneconfig.page.hotwire.tile.crashed", "turned off after a crash").takeIf { mod.crashedOff },
        mod.blocked.takeUnless { mod.switchable },
        translated("oneconfig.page.hotwire.update_available", "Update available").takeIf { hasUpdate },
    ).joinToString(", ")
    // where a picked mod has its checkbox, one Hotwire won't switch has a lock saying why
    val mark: @Composable () -> Unit = {
        if (mod.switchable) {
            Checkbox(selected, { onSelect() }, label = mod.name)
        } else {
            TooltipBox(mod.blocked) { Icon("lock", color = theme.textColorSecondary, modifier = Modifier.size(16.dp)) }
        }
    }
    val delete: @Composable () -> Unit = {
        onDelete?.let {
            IconButton("trash", translated("oneconfig.page.hotwire.tile.delete", "Delete %s", mod.name), it, size = ControlSize.Compact, danger = true)
        }
    }
    // the whole tile, as focus on its checkbox alone would only bring the checkbox clear of the switch bar
    val wholeTile = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    Card(
        Modifier.fillMaxWidth().height(if (list) 56.dp else 124.dp)
            .bringIntoViewRequester(wholeTile)
            .onFocusChanged { if (it.hasFocus) scope.launch { wholeTile.bringIntoView() } },
        onClick = onSelect,
        label = label,
        selected = selected,
    ) {
        if (list) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                mark()
                Box(Modifier.alpha(iconAlpha)) { ModIcon(bridge, mod.id, mod.version, 36) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(mod.name, color = nameColor, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    mod.authors?.takeIf { it.isNotBlank() }?.let {
                        Text(translated("oneconfig.header.byline", "by %s", it), color = theme.textColorSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (hasUpdate) Text(translated("oneconfig.page.hotwire.update_available", "Update available"), color = Accent, fontSize = 12.sp, maxLines = 1)
                if (mod.version.isNotBlank()) Text(mod.version, color = theme.textColorSecondary, fontSize = 12.sp, maxLines = 1)
                delete()
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.alpha(iconAlpha)) { ModIcon(bridge, mod.id, mod.version, 56) }
                Text(mod.name, Modifier.fillMaxWidth(), nameColor, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { mark() }
            // beside the icon, as a long name takes up the whole width under it
            Box(Modifier.align(Alignment.CenterEnd).padding(4.dp)) { delete() }
            if (hasUpdate) {
                Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                    TooltipBox(translated("oneconfig.page.hotwire.update_available", "Update available")) {
                        Box(Modifier.size(8.dp).background(Accent, theme.circleShape))
                    }
                }
            }
        }
    }
}
