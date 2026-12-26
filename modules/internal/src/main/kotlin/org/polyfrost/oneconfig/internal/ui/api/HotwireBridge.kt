package org.polyfrost.oneconfig.internal.ui.api

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.future.await
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ui.components.translated
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.atomic.AtomicInteger
import kotlin.Result as KotlinResult

/**
 * Hotwire's API as OneConfig's Hotwire pages use it
 *
 * Only `minecraft` compiles against Hotwire's types, so it implements the calls and sets [instance] when Hotwire is
 * installed; everything the pages work out from those calls lives here
 */
@ApiStatus.Internal
abstract class HotwireBridge {
    /**
     * A mod as Hotwire lists it, with [authors] from its metadata, whether Hotwire counts it a [library], and, for a copy
     * Hotwire runs in another mod's place, the id of that mod in [copyOf]; [blocked] says why it isn't [switchable], in
     * Hotwire's words, [nested] is a jar inside another mod's, which only goes on and off with that mod, and [crashedOff]
     * means Anti-Crash turned it off this session, so it may crash again until a restart
     */
    class ModState(
        val id: String,
        val name: String,
        val version: String,
        val authors: String?,
        val on: Boolean,
        val switchable: Boolean,
        val library: Boolean = false,
        val copyOf: String? = null,
        val blocked: String = "",
        val nested: Boolean = false,
        val crashedOff: Boolean = false,
    )

    /**
     * [needsReopen] means nothing failed but the change only finishes once the world is reopened, and [refused] that
     * Hotwire chose not to do it, so nothing went wrong that a report would help with; [faults] means it went through but
     * something failed on the way, which Hotwire wrote a report about; [appliedNow] and [atNextStart] name the mods a
     * change applied
     */
    class Result(
        val ok: Boolean,
        val message: String,
        val needsReopen: Boolean = false,
        val refused: Boolean = false,
        val faults: Boolean = false,
        val appliedNow: List<String> = emptyList(),
        val atNextStart: List<String> = emptyList(),
    )

    /** A change Hotwire planned, which downloads what it needs and changes nothing until accepted */
    interface Plan {
        val lines: List<String>
        val canApply: Boolean

        /** Whether part of it only happens at the next launch */
        val restartOnly: Boolean
        val needsReopen: Boolean
        val canWaitForNextStart: Boolean

        fun accept(): CompletableFuture<Result>

        fun acceptAtNextStart(): CompletableFuture<Result>

        fun cancel()
    }

    class Change(
        val off: List<String> = emptyList(),
        val on: List<String> = emptyList(),
        val update: List<String> = emptyList(),
        val jars: List<Path> = emptyList(),
        val add: String? = null,
        val tag: String = "",
    )

    class Download(val id: Int, val name: String, val done: Long, val total: Long, val over: Boolean, val paused: Boolean, val getting: Boolean)

    class OpeningPrompt(
        val title: String,
        val lines: List<String>,
        val acceptText: String,
        val openHotwireText: String,
        val waitSeconds: Int,
        val accept: () -> Unit,
        val acceptAndOpenHotwire: () -> Unit,
    )

    /**
     * A change Hotwire finishes when the game closes, as its Pending tasks list it, with the versions it moves between
     * where it knows them and why it didn't go through the last time the game closed, if it didn't
     */
    class PendingTask(
        val modId: String,
        val name: String,
        val kind: Kind,
        val oldVersion: String? = null,
        val newVersion: String? = null,
        val closeFailure: String = "",
    ) {
        enum class Kind {
            Update,
            OffAtStart,

            /** Added while the game ran, and copied into the mods folder for the next launch */
            Copied,

            /** Updated, with its earlier version set aside to go back to */
            Revertable,
        }
    }

    class StoreCategory(val name: String, val parts: List<String>)

    /** What Hotwire's store holds, of which only mods go through [plan] */
    enum class StoreKind { Mod, ResourcePack, Shader, DataPack }

    /** Where a pack from the store is, where [NeedsWorld] is a data pack with no world open to put it in */
    enum class PackState { Missing, Downloading, Off, On, NeedsWorld }

    class StoreHit(
        val projectId: String,
        val title: String,
        val author: String,
        val description: String,
        val downloads: Long,
        val iconUrl: String?,
        val installed: Boolean,
        val queued: Boolean,
    )

    class StorePage(val hits: List<StoreHit>, val total: Int)

    class StoreUpdate(val modId: String, val projectId: String, val name: String, val installedVersion: String, val newVersion: String)

    /** Every top-level mod Hotwire knows */
    abstract fun mods(): List<ModState>

    /** A file holding the mod's icon, or null when its jar has none */
    abstract fun icon(modId: String): String?

    abstract fun plan(change: Change): CompletableFuture<Plan>

    /**
     * Moves the jar of a mod that's off to the system's trash, or once the game closes while it's still in use; Hotwire
     * refuses one that others need or that has no jar of its own in the mods folder
     */
    abstract fun deleteMod(modId: String): CompletableFuture<Result>

    /** Why Hotwire wouldn't turn [id] [on] or off on its own right now, in its words, or null when it would */
    abstract fun refusal(id: String, on: Boolean): String?

    /** Why [mod] can't be picked to switch, in Hotwire's words, or null when it can */
    fun pickRefusal(mod: ModState): String? = if (mod.switchable) refusal(mod.id, !mod.on) else mod.blocked

    /** How far the running switch, add or update is, from 0 to 1, or null while Hotwire isn't busy */
    abstract fun progress(): Float?

    /** Why Hotwire can't change mods this session, or null when it can or is still starting */
    abstract fun unavailable(): String?

    /** The downloads that plans with [tag] started, including ones that ended a moment ago */
    abstract fun downloads(tag: String): List<Download>

    abstract fun pauseDownload(id: Int, paused: Boolean)

    abstract fun stopDownload(id: Int)

    /** Hotwire's warning, which it refuses this mod's changes until it has been shown; null once it was accepted */
    abstract fun openingPrompt(): OpeningPrompt?

    /** Hotwire's warning before its first download from Modrinth; null once it was accepted */
    abstract fun downloadsWarning(): OpeningPrompt?

    abstract fun openScreen()

    /** Opens the folder Hotwire saves downloads to in the system's file manager */
    abstract fun openDownloads()

    /** Modrinth's categories of [kind] as Hotwire groups them, where [StoreCategory.parts] are what a search can filter by */
    abstract fun storeCategories(kind: StoreKind): List<StoreCategory>

    abstract fun searchStore(kind: StoreKind, words: String, category: String, offset: Int): CompletableFuture<StorePage>

    abstract fun packState(kind: StoreKind, projectId: String): PackState

    /** Downloads the newest version of a pack that fits this game, which leaves it off */
    abstract fun fetchPack(kind: StoreKind, projectId: String): CompletableFuture<Result>

    /** Turns a pack over, which ends once it's really on or off: a world's data packs take a few seconds to load */
    abstract fun togglePack(kind: StoreKind, projectId: String): CompletableFuture<Result>

    /** Copies a resource pack or shader from the player's disk into the game's folder for them, which leaves it off */
    abstract fun addPack(kind: StoreKind, file: Path): CompletableFuture<Result>

    /** Saves the newest version that fits this game to Downloads */
    abstract fun saveToDownloads(idOrSlug: String): CompletableFuture<Result>

    /** Completes exceptionally with Hotwire's reason when it couldn't ask Modrinth */
    abstract fun checkUpdates(): CompletableFuture<List<StoreUpdate>>

    /** Whether the player left Hotwire's "Check for updates" on; while it is off, [checkUpdates] is only for a check the player asked for */
    abstract val updateCheckOn: Boolean

    abstract fun updateHotwire(): CompletableFuture<Result>

    /** The version of a newer Hotwire, or blank while none is known */
    abstract fun newerHotwire(): String

    /** A newer Hotwire that Modrinth marks urgent, with its [message] saying why */
    class UrgentUpdate(val version: String, val message: String)

    abstract fun urgentUpdate(): UrgentUpdate?

    /** Has Hotwire write a bug report zip, with the game log and what it did and personal details taken out */
    abstract fun writeReport(reason: String): CompletableFuture<Path>

    abstract fun pendingTasks(): List<PendingTask>

    /** Undoes the pending task of [kind] of [modId], other than a [PendingTask.Kind.Revertable] one, or returns false when Hotwire couldn't */
    abstract fun cancelPendingTask(modId: String, kind: PendingTask.Kind): Boolean

    /** Puts back the version a [PendingTask.Kind.Revertable] task set aside when the game closes, or returns false when Hotwire couldn't */
    abstract fun revertPendingTask(modId: String): Boolean

    /** Deletes the versions set aside for [modId] for good, or every mod's when it's blank */
    abstract fun cleanUpEarlierVersions(modId: String): Boolean

    /**
     * One of Hotwire's profiles, which are its own and apart from OneConfig's: the mods it keeps on, the servers whose
     * join switches to it, whether resource [packs] and the [shader] come back with it, and whether it's the one Hotwire
     * switched to last, whose packs and shader are the ones on now
     */
    class Profile(val name: String, val modsOn: List<String>, val servers: List<String>, val packs: Boolean, val shader: Boolean, val active: Boolean)

    abstract fun profiles(): List<Profile>

    /** The profile whose mods match the ones on now, or null when none does */
    abstract fun currentProfile(): String?

    abstract fun planProfile(name: String): CompletableFuture<Plan>

    // these answer blank once done, or why not in Hotwire's words

    /** Saves the mods on now as the profile [name], replacing one of that name */
    abstract fun saveProfile(name: String): CompletableFuture<String>

    abstract fun renameProfile(from: String, to: String): CompletableFuture<String>

    abstract fun deleteProfile(name: String): CompletableFuture<String>

    /** Has joining [address], with `*` for any part of it, or "singleplayer" for the player's own worlds, switch to the profile [name] */
    abstract fun addProfileServer(name: String, address: String): CompletableFuture<String>

    abstract fun removeProfileServer(name: String, address: String): CompletableFuture<String>

    /** Has the profile [name] keep [modId] [on] or not, which switches nothing until the player switches to it */
    abstract fun setProfileMod(name: String, modId: String, on: Boolean): CompletableFuture<String>

    abstract fun setProfileLooks(name: String, packs: Boolean, shader: Boolean): CompletableFuture<String>

    /** The address of the server the game is on, or null when it isn't on one */
    abstract val serverAddress: String?

    /** A group of Hotwire's settings, with a [note] under its [title] */
    class SettingGroup(val title: String, val note: String, val settings: List<Setting>)

    /** One of Hotwire's settings, whose [choices] each pair a name with what picking it does */
    class Setting(val id: String, val name: String, val choices: List<Pair<String, String>>, val chosen: Int)

    /** Hotwire's Settings page, without its developer settings */
    abstract fun settings(): List<SettingGroup>

    /** Picks choice [choice] of the setting [id], which Hotwire applies a moment later, or returns false when it couldn't */
    abstract fun chooseSetting(id: String, choice: Int): Boolean

    /** Marks Hotwire's tour, first choices, and key card as seen, for once OneConfig has shown the player their like */
    abstract fun skipOnboarding()

    /** Whether the player already made Hotwire's first choices, there or here */
    abstract val firstChoicesMade: Boolean

    /** What a search for the broken mod would turn off and on, the mods it leaves out with why, and the rounds it takes at most */
    class BrokenModPlan(val tested: List<String>, val skipped: List<Pair<String, String>>, val rounds: Int)

    /** Hotwire's search for the broken mod as it stood when read, which the page reads again whenever it moves */
    interface BrokenModSearch {
        enum class Phase { Switching, Asking, Restoring, Done }

        val phase: Phase

        /** Whether its rounds still go on, where an answer only counts for the mods Hotwire turned off */
        val underWay get() = phase != Phase.Done

        /** Whether it waits to be allowed to save and reopen the world, as some mods only switch around that */
        val needsReopen: Boolean
        val round: Int
        val rounds: Int

        /** While [Phase.Asking]: why these mods are off, then the question */
        val question: List<String>

        /** Once [Phase.Done]: Hotwire's end, title first */
        val endLines: List<String>

        /** Once [Phase.Done]: the mods it found, which are off until they're turned on */
        val named: List<String>

        /** Once [Phase.Done]: the mods it left off that still are, which are [named] and those that went along */
        val off: List<String>

        fun answer(stillBroken: Boolean)

        /** Lets it reopen the world now and whenever it has to until it ends */
        fun allowReopen()

        /** While [Phase.Restoring]: ends it without reopening the world, which leaves the rest off as a [cutOffSearch] */
        fun leaveClosed()

        /** Returns false while Hotwire is still switching for it, when it can't stop */
        fun stop(): Boolean

        /** Has Hotwire write a bug report zip with how it ended, for the author of what it found */
        fun writeReport(reason: String): CompletableFuture<Path>

        /** Ends a finished search, leaving [named] as they are */
        fun end()
    }

    /** What a search would test while [keepOn] stays on, along with this mod and what it needs */
    abstract fun planBrokenModSearch(keepOn: Collection<String>): CompletableFuture<BrokenModPlan>

    /** Starts the search, answering blank once it runs, or why not */
    abstract fun startBrokenModSearch(keepOn: Collection<String>): CompletableFuture<String>

    /** The search running or just finished, the same one Hotwire's own screen shows, or null */
    abstract fun brokenModSearch(): BrokenModSearch?

    /** The mods a search left off when the game closed in the middle of it */
    abstract fun cutOffSearch(): List<String>

    /** Forgets what [cutOffSearch] left, leaving its mods as they are */
    abstract fun forgetCutOffSearch()

    /** A mod Hotwire switched, when, and who had it switched; [by] names the mod or profile that did */
    class SwitchEntry(val modId: String, val off: Boolean, val atMillis: Long, val cause: Cause, val by: String) {
        enum class Cause { Player, Mod, Profile, AntiCrash, Update }
    }

    /** The switches Hotwire remembers, newest first */
    abstract fun history(): List<SwitchEntry>

    /** Someone else in this world, and the mods they share, if they do */
    class OtherPlayer(val id: UUID, val name: String, val sharing: Boolean, val mods: List<Mod>) {
        /** [project] is its Modrinth project, blank when it isn't on Modrinth */
        class Mod(val id: String, val on: Boolean, val version: String, val project: String)
    }

    /** Those in this world now, which [playersRevision] tells of changes to */
    abstract fun players(): List<OtherPlayer>

    /** Whether others in a world see which mods this player has */
    abstract val sharingMods: Boolean

    /** Returns false when Hotwire couldn't change [sharingMods] */
    abstract fun shareMods(share: Boolean): Boolean

    /** Plans matching the mods of the player [id], adding, switching, and updating what differs */
    abstract fun planMatchPlayer(id: UUID): CompletableFuture<Plan>

    /** The mods on now that need [modId], which go off along with it */
    abstract fun dependents(modId: String): List<String>

    /**
     * Hotwire's Switch Cache, which works out mods' switches ahead of time: [done] of [of] mods, in bytes where it says so,
     * and [folderBytes] with what ordinary switches saved, all of which may take up [limitBytes] over every game version
     */
    class SwitchCache(
        val done: Int,
        val of: Int,
        val running: Boolean,
        val savedBytes: Long,
        val estimatedBytes: Long,
        val folderBytes: Long,
        val limitBytes: Long,
        val outdated: Boolean,
    )

    /** Null when Hotwire has no Switch Cache this session */
    abstract fun switchCache(): SwitchCache?

    /** Fills the cache in the background, or pauses it when [go] is false */
    abstract fun fillSwitchCache(go: Boolean): Boolean

    abstract fun clearSwitchCache(): Boolean

    /** Returns false when Hotwire couldn't set it, which takes from 16 MB to 1 GB */
    abstract fun setSwitchCacheLimit(bytes: Long): Boolean

    /** Completes once nothing is switching, adding or updating */
    abstract fun awaitIdle(): CompletableFuture<*>

    /** Whether the game is on someone else's server, where a switch that needs a reopen leaves it instead */
    abstract val onServer: Boolean

    /** Runs the action from a click, where a failure inside Hotwire comes back as a failed result, not a throw */
    class JarAction(val label: String, val primary: Boolean, private val run: () -> CompletableFuture<Result>) {
        fun attempt(): CompletableFuture<Result> = runCatching(run).getOrElse { CompletableFuture.completedFuture(failure(it)) }.exceptionally(::failure)
    }

    /** What Hotwire would do with a mod and the choices it offers, as its own add and update panels show */
    class JarPlan(
        val title: String,
        val detail: String,
        val lines: List<String>,
        val actions: List<JarAction>,
        val onCancel: () -> Unit = {},
        val reopens: Boolean = false,
    )

    /** What adding [hit] would do, including what Hotwire adds along with it, downloading under [tag] */
    fun storePlan(hit: StoreHit, tag: String): CompletableFuture<JarPlan> = plan(Change(add = hit.projectId, tag = tag)).thenApply { plan ->
        // offered even when Hotwire refuses the add, so the mod can still be added by hand
        val save = JarAction(translated("oneconfig.page.hotwire.add.save", "Save to Downloads"), false) {
            // by id, which stays the same if the project's slug changes
            saveToDownloads(hit.projectId)
        }
        plan.toJarPlan("add", hit.title, extra = listOf(save))
    }

    /** What Hotwire would do with [jar], adding it or updating the mod it already is */
    fun planFor(jar: Path): CompletableFuture<JarPlan> =
        plan(Change(jars = listOf(jar))).thenApply { it.toJarPlan("change", jar.fileName.toString()) }

    /** What applying [updates] together would do, with what they newly need, downloading under [tag] */
    fun planUpdate(updates: List<StoreUpdate>, tag: String): CompletableFuture<JarPlan> {
        val only = updates.singleOrNull()
        val detail = only?.let { "${it.installedVersion} → ${it.newVersion}" }.orEmpty()
        if (only != null && isSelf(only)) {
            return CompletableFuture.completedFuture(
                JarPlan(
                    only.name,
                    detail,
                    listOf(translated("oneconfig.page.hotwire.update.self", "Hotwire can't update itself while the game runs, so it updates at the next launch.")),
                    listOf(JarAction(translated("oneconfig.page.hotwire.update.next_start", "Update at next launch"), true, ::updateHotwire)),
                ),
            )
        }
        return plan(Change(update = updates.map { it.modId }, tag = tag)).thenApply { it.toJarPlan("update", updates.joinToString(", ") { u -> u.name }, detail) }
    }

    /**
     * Plans [updates] for review as one plan, so what one brings along isn't offered again; Hotwire updates itself
     * apart, since it can't go in a plan
     *
     * Hotwire refuses a whole plan for one mod it can't update, so a refused batch is planned again one mod at a time,
     * which fetches the jars again, so the others can still go
     */
    suspend fun planUpdates(updates: List<StoreUpdate>, tag: String): List<Pair<String, KotlinResult<JarPlan>>> {
        suspend fun plan(group: List<StoreUpdate>) = group.joinToString(", ") { it.name } to catching { planUpdate(group, tag).await() }
        val (self, mods) = updates.partition(::isSelf)
        val together = mods.takeIf { it.isNotEmpty() }?.let { plan(it) }
        if (together != null && mods.size > 1 && together.second.isSuccess && skipReason(together.second, alone = self.isEmpty()) != null) {
            together.second.getOrThrow().onCancel()
            return self.map { plan(listOf(it)) } + mods.map { plan(listOf(it)) }
        }
        return self.map { plan(listOf(it)) } + listOfNotNull(together)
    }

    // names the mods a change applied now and at the next launch, or is blank when it applied none
    private fun applied(now: List<String>, nextLaunch: List<String>): String {
        if (now.isEmpty() && nextLaunch.isEmpty()) return ""
        val names = mods().associate { it.id to it.name }
        fun named(ids: List<String>) = ids.distinct().joinToString(", ") { names[it] ?: it }
        return listOfNotNull(
            now.takeIf { it.isNotEmpty() }?.let { translated("oneconfig.page.hotwire.applied.now", "Applied now: %s.", named(it)) },
            nextLaunch.takeIf { it.isNotEmpty() }?.let { translated("oneconfig.page.hotwire.applied.next_start", "Applies at next launch: %s.", named(it)) },
        ).joinToString(" ")
    }

    /** What came of a change, naming what went through before one that didn't finish, which Hotwire's message for it doesn't */
    fun describe(result: Result): String {
        val applied = applied(result.appliedNow, result.atNextStart)
        return when {
            result.ok -> result.message.ifBlank { translated("oneconfig.page.hotwire.result.done", "Done.") }
            result.needsReopen -> listOf(applied, result.message.ifBlank { translated("oneconfig.page.hotwire.result.reopen", "Reopen your world to finish this.") }).filter { it.isNotBlank() }.joinToString(" ")
            else -> listOf(applied, result.message.ifBlank { translated("oneconfig.page.hotwire.result.failed", "That didn't work.") }).filter { it.isNotBlank() }.joinToString(" ")
        }
    }

    /** How far the running downloads of [tag] are together, or null while none is running */
    fun downloadProgress(tag: String): DownloadProgress? = downloadProgress(downloads(tag))

    fun pauseDownloads(tag: String, paused: Boolean) = downloads(tag).filterNot { it.over }.forEach { pauseDownload(it.id, paused) }

    fun stopDownloads(tag: String) = downloads(tag).filterNot { it.over }.forEach { stopDownload(it.id) }

    /** [fraction] goes from 0 to 1, [paused] says every running download is paused, and [name] is the one being fetched */
    class DownloadProgress(val fraction: Float, val paused: Boolean, val name: String, private val ids: Set<Int>) {
        /** What a bar showing [shown] for [before] moves to: a finished jar leaving must not pull it back, but a new jar starts it over */
        fun shownAfter(before: DownloadProgress?, shown: Float): Float =
            if (before != null && before.ids.containsAll(ids)) maxOf(fraction, shown) else fraction
    }

    companion object {
        /** Set by `minecraft` once Hotwire is installed */
        @JvmStatic
        var instance: HotwireBridge? = null

        /** Bumped by [invalidate], which runs whenever Hotwire finishes switching, starting, or updating mods, whoever asked */
        var revision by mutableIntStateOf(0)
            private set

        fun invalidate() {
            revision++
        }

        /** Bumped whenever a player joins, leaves, or changes the mods they share, which changes none of this game's own */
        var playersRevision by mutableIntStateOf(0)
            private set

        fun invalidatePlayers() {
            playersRevision++
        }

        /** [invalidate] once Hotwire is idle, so a change it is still recording shows whole */
        @JvmStatic
        fun invalidateWhenIdle() {
            instance?.awaitIdle()?.whenComplete { _, _ -> invalidate() } ?: invalidate()
        }

        private val tags = AtomicInteger()

        /** A tag for the downloads of one plan, so pausing or stopping them leaves everyone else's alone */
        fun newTag(): String = "oneconfig-${tags.incrementAndGet()}"

        fun isSelf(update: StoreUpdate) = update.modId == "hotwire"

        /** Whether only one of [plans] can go, which may then be one that reopens the world, for [skipReason] */
        fun aloneIn(plans: List<Pair<String, KotlinResult<JarPlan>>>): Boolean = plans.count { skipReason(it.second, alone = true) == null } == 1

        /** Why a planned update won't be applied with the others, or null when it will, as one that reopens the world can [alone] */
        fun skipReason(plan: KotlinResult<JarPlan>, alone: Boolean = false): String? = when {
            // the refusal can come after lines saying what would have gone fine, so all of them are the reason
            plan.getOrNull()?.actions?.any { it.primary } != true ->
                (plan.exceptionOrNull()?.let { it.cause ?: it }?.message ?: plan.getOrNull()?.lines?.joinToString(" ")).orEmpty()
            plan.getOrNull()?.reopens == true && !alone -> translated("oneconfig.page.hotwire.updates.reopen", "It has to save and reopen your world, so update it on its own.")
            else -> null
        }

        /** [earlier] results followed by [page]'s, where a project Modrinth moved to the next page between the two shows once */
        fun appendPage(earlier: List<StoreHit>, page: List<StoreHit>): List<StoreHit> = (earlier + page).distinctBy { it.projectId }

        fun downloadProgress(downloads: List<Download>): DownloadProgress? {
            val running = downloads.filterNot { it.over }.ifEmpty { return null }
            return DownloadProgress(
                (running.sumOf { it.done }.toFloat() / running.sumOf { it.total }.coerceAtLeast(1)).coerceAtMost(1f),
                running.all { it.paused },
                (running.firstOrNull { it.getting } ?: running.first()).name,
                running.mapTo(HashSet()) { it.id },
            )
        }

        /** [runCatching] for a wait, where a cancelled wait ends the coroutine rather than coming back as a failure */
        internal inline fun <T> catching(block: () -> T): KotlinResult<T> = try {
            KotlinResult.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            KotlinResult.failure(e)
        }

        private fun failure(error: Throwable): Result {
            val reason = error.cause ?: error
            return Result(false, reason.message ?: reason.toString())
        }

        /**
         * The choices a change plan offers, labelled from the [kind] of change: "add", "update" or "change", followed
         * by [extra] ones that are offered even when Hotwire refuses
         *
         * The main one does what each line says, live where it can and at the next launch where it can't, so a plan
         * that needs a restart for part of it isn't labelled as all live or all waiting
         */
        fun Plan.toJarPlan(kind: String, title: String, detail: String = "", extra: List<JarAction> = emptyList()): JarPlan {
            var acted = false
            fun action(label: String, primary: Boolean, run: () -> CompletableFuture<Result>) = JarAction(label, primary) {
                acted = true
                run()
            }
            val now = action(
                when {
                    needsReopen -> translated("oneconfig.page.hotwire.$kind.reopen", "Save and apply")
                    restartOnly -> translated("oneconfig.page.hotwire.$kind.as_planned", "Apply")
                    else -> translated("oneconfig.page.hotwire.$kind.now", "Apply now")
                },
                true,
                ::accept,
            )
            val later = action(translated("oneconfig.page.hotwire.$kind.next_start", "Apply at next launch"), false, ::acceptAtNextStart)
            val actions = when {
                !canApply -> emptyList()
                canWaitForNextStart -> listOf(now, later)
                else -> listOf(now)
            }
            // an extra action leaves this plan behind, so it lets go of what the plan downloaded
            val others = extra.map { other ->
                action(other.label, other.primary) {
                    cancel()
                    other.attempt()
                }
            }
            return JarPlan(title, detail, lines, actions + others, onCancel = { if (!acted) cancel() }, reopens = needsReopen)
        }

        /** Where icons are written for the pages to show, a folder only this process can use, so no one can plant a file or link there */
        val iconDir: Path by lazy {
            Files.createTempDirectory("oneconfig-hotwire").also { it.toFile().deleteOnExit() }
        }

        /** Downloads a Modrinth icon once per session; blocks on the network */
        fun iconFor(url: String): Path {
            // named by the url so a remote path can never pick where the file lands
            val ext = url.substringAfterLast('.').lowercase().takeIf { it.length in 3..4 && it.all(Char::isLetter) } ?: "png"
            val file = iconDir.resolve("${Integer.toHexString(url.hashCode())}-${url.length}.$ext")
            if (!Files.exists(file)) {
                val uri = URI(url)
                require(uri.scheme == "https") { "Icons only load over https." }
                check(OneConfigConfig.networkAllowed()) { "Network requests are disabled." }
                val connection = uri.toURL().openConnection().apply {
                    connectTimeout = ICON_TIMEOUT_MS
                    readTimeout = ICON_TIMEOUT_MS
                }
                val bytes = connection.getInputStream().use { it.readNBytes(MAX_ICON_BYTES) }
                // moved into place whole, so an icon fetched twice at once is never read half-written
                val temp = Files.createTempFile(iconDir, file.fileName.toString(), ".tmp")
                try {
                    Files.write(temp, bytes)
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                    file.toFile().deleteOnExit()
                } finally {
                    Files.deleteIfExists(temp)
                }
            }
            return file
        }

        /** The file suffix for an icon's [bytes], as a jar's icon can be an SVG though Fabric asks for a PNG */
        fun iconSuffix(bytes: ByteArray) =
            if (String(bytes, 0, minOf(bytes.size, 64), Charsets.UTF_8).trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith('<')) ".svg" else ".png"

        private const val MAX_ICON_BYTES = 8 * 1024 * 1024

        private const val ICON_TIMEOUT_MS = 10_000
    }
}
