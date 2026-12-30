package org.polyfrost.oneconfig.internal.compat

import dev.moon.hotwire.api.ApiStatus
import dev.moon.hotwire.api.BrokenModSearchRun
import dev.moon.hotwire.api.ChangePlan
import dev.moon.hotwire.api.ChangeRequest
import dev.moon.hotwire.api.HotwireApi
import dev.moon.hotwire.api.Reason
import dev.moon.hotwire.api.StoreDownload
import dev.moon.hotwire.api.StorePackState
import dev.moon.hotwire.api.StoreQuery
import dev.moon.hotwire.api.SwitchResult
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.CompletableFuture
import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import dev.moon.hotwire.api.OpeningPrompt as HotwirePrompt
import dev.moon.hotwire.api.PendingTask as HotwireTask
import dev.moon.hotwire.api.StoreKind as HotwireKind
import dev.moon.hotwire.api.SwitchEntry as HotwireEntry

/** [HotwireBridge] through Hotwire's API, which names Hotwire's types, so it must only be loaded when Hotwire is installed */
class HotwireBridgeImpl(private val api: HotwireApi) : HotwireBridge() {
    // what the last search left off as it ended, so that mods the player turns off after that aren't turned back on with it
    private var leftOff = emptyList<String>()

    init {
        // every listener call comes on the game thread, which is the one the pages are composed on
        api.addListener { invalidate() }
        // each step of a search for the broken mod, which the page shows while it runs
        api.addBrokenModListener {
            val ended = api.findBrokenModSearch().filter { it.phase == BrokenModSearchRun.Phase.DONE }.orElse(null)
            leftOff = if (ended == null) emptyList() else stillOff(ended.tested)
            invalidate()
        }
        api.addPlayersListener { invalidatePlayers() }
        // Hotwire's card about its key being taken then says it opens from OneConfig too
        api.pointKeyCardsHere()
    }

    override fun mods() = api.mods.map {
        ModState(it.id(), it.name(), it.version(), it.authors().joinToString(", "), it.on(), it.switchable(), it.library(), it.copyOf(), it.blocked(), it.nestedIn() != null, it.crashedOff())
    }

    override fun icon(modId: String): String? {
        val bytes = api.findIcon(modId).orElse(null) ?: return null
        // a new file each time, as a mod updated since must not show its old icon from a path already loaded
        val file = Files.createTempFile(iconDir, "mod-icon-", iconSuffix(bytes))
        file.toFile().deleteOnExit()
        Files.write(file, bytes)
        return file.toAbsolutePath().toString()
    }

    override fun plan(change: Change): CompletableFuture<Plan> {
        // every plan of the page is one the player asked for, so it changes the profile they're on and shows as theirs in the history
        var request = ChangeRequest().off(change.off).on(change.on).update(change.update).tag(change.tag).byPlayer()
        change.jars.forEach { request = request.jar(it) }
        change.add?.let { request = request.add(it) }
        return api.planChange(request).thenApply(::PlanImpl)
    }

    override fun deleteMod(modId: String): CompletableFuture<HotwireBridge.Result> = api.deleteMod(modId).thenApply(::result)

    override fun refusal(id: String, on: Boolean) =
        (if (on) api.previewOn(listOf(id)) else api.previewOff(listOf(id))).takeUnless { it.possible() }?.message()

    private class PlanImpl(private val plan: ChangePlan) : Plan {
        override val lines: List<String> = plan.lines
        override val canApply = plan.canApply()
        override val restartOnly = plan.reason == Reason.NEEDS_RESTART
        override val needsReopen = plan.needsReopen()
        override val canWaitForNextStart = plan.canWaitForNextStart()

        override fun accept(): CompletableFuture<HotwireBridge.Result> = plan.accept().thenApply(::result)

        override fun acceptAtNextStart(): CompletableFuture<HotwireBridge.Result> = plan.acceptAtNextStart().thenApply(::result)

        override fun cancel() = plan.cancel()
    }

    // by status rather than progress, which leaves out changes made from Hotwire's own screen and its self update
    override fun progress() = api.status.takeIf { it.state() == ApiStatus.State.BUSY }?.progress()?.toFloat()

    override fun unavailable() = api.status.takeIf { it.state() == ApiStatus.State.UNAVAILABLE }?.message()

    override fun downloads(tag: String) = api.storeDownloads.filter { it.tag() == tag }.map {
        Download(it.id(), it.name(), it.done(), it.total(), it.over(), it.state() == StoreDownload.State.PAUSED, it.state() == StoreDownload.State.GETTING)
    }

    override fun pauseDownload(id: Int, paused: Boolean) {
        if (paused) api.pauseDownload(id) else api.resumeDownload(id)
    }

    override fun stopDownload(id: Int) {
        api.stopDownload(id)
    }

    override fun openingPrompt() = api.findOpeningPrompt()?.let(::prompt)

    override fun downloadsWarning() = api.findDownloadsWarning()?.let(::prompt)

    private fun prompt(prompt: HotwirePrompt) = OpeningPrompt(
        prompt.title,
        prompt.lines,
        prompt.acceptText,
        prompt.openHotwireText,
        prompt.waitSeconds,
        {
            prompt.accept()
            invalidate()
        },
        {
            prompt.acceptAndOpenHotwire()
            invalidate()
        },
    )

    override fun openScreen() = api.openScreen()

    override fun openDownloads() = api.openDownloads()

    override fun storeCategories(kind: StoreKind) = api.getStoreCategories(kind.hotwire).map { StoreCategory(it.name(), it.parts()) }

    override fun searchStore(kind: StoreKind, words: String, category: String, offset: Int): CompletableFuture<StorePage> =
        api.searchStore(StoreQuery.of(words).withKind(kind.hotwire).withCategory(category).withOffset(offset)).thenApply { page ->
            StorePage(
                page.mods().map {
                    StoreHit(it.id(), it.name(), it.author(), it.description(), it.downloads(), it.iconUrl().ifBlank { null }, it.installed(), it.queued())
                },
                page.total(),
            )
        }

    override fun packState(kind: StoreKind, projectId: String) = when (api.findPackState(kind.hotwire, projectId)) {
        StorePackState.DOWNLOADING -> PackState.Downloading

        StorePackState.OFF -> PackState.Off

        StorePackState.ON -> PackState.On

        StorePackState.NEEDS_WORLD -> PackState.NeedsWorld

        // including a state from a newer Hotwire, which a download leaves to Hotwire to sort out
        else -> PackState.Missing
    }

    override fun fetchPack(kind: StoreKind, projectId: String): CompletableFuture<HotwireBridge.Result> = api.fetchPack(kind.hotwire, projectId).thenApply(::result)

    override fun togglePack(kind: StoreKind, projectId: String): CompletableFuture<HotwireBridge.Result> = api.togglePack(kind.hotwire, projectId).thenApply(::result)

    override fun addPack(kind: StoreKind, file: Path): CompletableFuture<HotwireBridge.Result> = api.addPack(kind.hotwire, file).thenApply(::result)

    override fun saveToDownloads(idOrSlug: String): CompletableFuture<HotwireBridge.Result> = api.saveToDownloads(StoreQuery.of(""), idOrSlug).thenApply(::result)

    override fun checkUpdates(): CompletableFuture<List<StoreUpdate>> = api.checkUpdates().thenApply { found ->
        // without an answer from Modrinth there may still be updates, so this mustn't read as none
        check(found.failure().isBlank()) { found.failure() }
        found.updates().map { StoreUpdate(it.id(), it.projectId(), it.name(), it.installedVersion(), it.newVersion()) }
    }

    override val updateCheckOn get() = api.isUpdateCheckOn

    override fun updateHotwire(): CompletableFuture<HotwireBridge.Result> = api.updateHotwire().thenApply(::result)

    override fun newerHotwire(): String = api.findNewerHotwire()

    override fun urgentUpdate() = api.findUrgentHotwire()?.let { UrgentUpdate(it.version(), it.message()) }

    override fun writeReport(reason: String): CompletableFuture<Path> = api.writeReport(reason)

    override fun pendingTasks() = api.pendingTasks.mapNotNull {
        val kind = when (it.kind()) {
            HotwireTask.Kind.UPDATE -> PendingTask.Kind.Update

            HotwireTask.Kind.OFF_AT_START -> PendingTask.Kind.OffAtStart

            HotwireTask.Kind.COPIED -> PendingTask.Kind.Copied

            HotwireTask.Kind.REVERTABLE -> PendingTask.Kind.Revertable

            // a kind from a newer Hotwire has no words here yet, and its own Pending tasks still list it
            else -> return@mapNotNull null
        }
        PendingTask(it.modId(), it.name(), kind, it.oldVersion(), it.newVersion(), it.closeFailure())
    }

    override fun cancelPendingTask(modId: String, kind: PendingTask.Kind) = api.cancelPendingTask(
        modId,
        when (kind) {
            PendingTask.Kind.Update -> HotwireTask.Kind.UPDATE
            PendingTask.Kind.OffAtStart -> HotwireTask.Kind.OFF_AT_START
            PendingTask.Kind.Copied -> HotwireTask.Kind.COPIED
            PendingTask.Kind.Revertable -> HotwireTask.Kind.REVERTABLE
        },
    )

    override fun revertPendingTask(modId: String) = api.revertPendingTask(modId)

    override fun cleanUpEarlierVersions(modId: String) = api.cleanUpEarlierVersions(modId)

    override fun profiles() = api.profiles.map { Profile(it.name(), it.modsOn(), it.servers(), it.packs(), it.shader(), it.active()) }

    override fun currentProfile(): String? = api.findCurrentProfile()

    override fun planProfile(name: String): CompletableFuture<Plan> = api.planProfile(name).thenApply(::PlanImpl)

    override fun saveProfile(name: String): CompletableFuture<String> = api.saveProfile(name)

    override fun renameProfile(from: String, to: String): CompletableFuture<String> = api.renameProfile(from, to)

    override fun deleteProfile(name: String): CompletableFuture<String> = api.deleteProfile(name)

    override fun addProfileServer(name: String, address: String): CompletableFuture<String> = api.addProfileServer(name, address)

    override fun removeProfileServer(name: String, address: String): CompletableFuture<String> = api.removeProfileServer(name, address)

    override fun setProfileMod(name: String, modId: String, on: Boolean): CompletableFuture<String> = api.setProfileMod(name, modId, on)

    override fun setProfileLooks(name: String, packs: Boolean, shader: Boolean): CompletableFuture<String> = api.setProfileLooks(name, packs, shader)

    override val serverAddress: String? get() = Minecraft.getInstance().currentServer?.ip

    override fun settings(): List<SettingGroup> {
        val greyedOut = askHotwireInternals(emptySet()) { greyedOutSettings() }
        return api.settings.map { group ->
            SettingGroup(
                group.title(),
                group.note(),
                group.settings().filterNot { it.id() in greyedOut }.map { Setting(it.id(), it.name(), it.choices().map { c -> c.name() to c.explains() }, it.chosen()) },
            )
        }.filter { it.settings.isNotEmpty() }
    }

    override fun chooseSetting(id: String, choice: Int) = api.chooseSetting(id, choice)

    override fun skipOnboarding() = api.skipOnboarding()

    override val firstChoicesMade get() = api.isOnboardingSeen

    override fun planBrokenModSearch(keepOn: Collection<String>): CompletableFuture<BrokenModPlan> = api.planBrokenModSearch(keepOn).thenApply { plan ->
        BrokenModPlan(plan.tested(), plan.skipped().map { it.modId() to it.why() }, plan.rounds())
    }

    override fun startBrokenModSearch(keepOn: Collection<String>): CompletableFuture<String> = api.startBrokenModSearch(keepOn)

    override fun brokenModSearch(): BrokenModSearch? = api.findBrokenModSearch().map { SearchImpl(it, stillOff(leftOff)) }.orElse(null)

    private fun stillOff(ids: List<String>): List<String> {
        if (ids.isEmpty()) return ids
        val off = api.mods.filterNot { it.on() }.mapTo(HashSet()) { it.id() }
        return ids.filter { it in off }
    }

    // read whole when made, so a page composed from it sees one step of the search throughout
    private class SearchImpl(private val run: BrokenModSearchRun, override val off: List<String>) : BrokenModSearch {
        override val phase = when (run.phase) {
            BrokenModSearchRun.Phase.SWITCHING -> BrokenModSearch.Phase.Switching

            BrokenModSearchRun.Phase.ASKING -> BrokenModSearch.Phase.Asking

            BrokenModSearchRun.Phase.RESTORING -> BrokenModSearch.Phase.Restoring

            // including a phase from a newer Hotwire, which its own end lines still describe
            else -> BrokenModSearch.Phase.Done
        }
        override val round: Int = run.round
        override val rounds: Int = run.rounds
        override val question: List<String> = run.question
        override val endLines: List<String> = run.endLines
        override val named: List<String> = run.named
        override val needsReopen = run.needsWorldReopen()

        override fun answer(stillBroken: Boolean) {
            run.answer(stillBroken)
        }

        override fun allowReopen() {
            run.allowWorldReopen()
        }

        override fun leaveClosed() = run.leaveWorldClosed()

        override fun stop() = run.stop()

        override fun writeReport(reason: String): CompletableFuture<Path> = run.writeReport(reason)

        override fun end() = run.leaveOff()
    }

    override fun cutOffSearch(): List<String> = api.findCutOffSearch()

    override fun forgetCutOffSearch() = api.leaveCutOffOff()

    override fun history() = api.history.mapNotNull {
        val cause = when (it.cause()) {
            HotwireEntry.Cause.PLAYER -> SwitchEntry.Cause.Player

            HotwireEntry.Cause.MOD -> SwitchEntry.Cause.Mod

            HotwireEntry.Cause.PROFILE -> SwitchEntry.Cause.Profile

            HotwireEntry.Cause.ANTI_CRASH -> SwitchEntry.Cause.AntiCrash

            HotwireEntry.Cause.UPDATE -> SwitchEntry.Cause.Update

            // a cause from a newer Hotwire has no words here yet
            else -> return@mapNotNull null
        }
        SwitchEntry(it.modId(), it.off(), it.atMillis(), cause, it.by())
    }

    override fun players() = api.players.map { player ->
        OtherPlayer(player.id(), player.name(), player.sharing(), player.mods().map { OtherPlayer.Mod(it.id(), it.on(), it.version(), it.project()) })
    }

    override val sharingMods get() = api.isSharingMods

    override fun shareMods(share: Boolean) = api.setSharingMods(share)

    override fun planMatchPlayer(id: UUID): CompletableFuture<Plan> = api.planMatchPlayer(id).thenApply(::PlanImpl)

    override fun dependents(modId: String): List<String> = api.findDependents(modId)

    override fun switchCache(): SwitchCache? = api.switchCache.map {
        SwitchCache(it.done(), it.of(), it.running(), it.savedBytes(), it.estimatedBytes(), it.folderBytes(), it.limitBytes(), it.outdated())
    }.orElse(null)

    override fun fillSwitchCache(go: Boolean) = api.fillSwitchCache(go)

    override fun clearSwitchCache() = api.clearSwitchCache()

    override fun setSwitchCacheLimit(bytes: Long) = api.setSwitchCacheLimit(bytes)

    override fun awaitIdle(): CompletableFuture<*> = api.awaitIdle()

    override val onServer get() = !Minecraft.getInstance().isLocalServer

    private companion object {
        val StoreKind.hotwire
            get() = when (this) {
                StoreKind.Mod -> HotwireKind.MOD
                StoreKind.ResourcePack -> HotwireKind.RESOURCE_PACK
                StoreKind.Shader -> HotwireKind.SHADER
                StoreKind.DataPack -> HotwireKind.DATA_PACK
            }

        fun result(result: SwitchResult) = Result(
            result.isDone,
            result.message(),
            needsReopen = result.kind() == SwitchResult.Kind.NEEDS_REOPEN,
            refused = result.kind() == SwitchResult.Kind.REFUSED,
            faults = result.reason() == Reason.FAULTS,
            appliedNow = result.appliedNow(),
            atNextStart = result.atNextStart(),
        )
    }
}
