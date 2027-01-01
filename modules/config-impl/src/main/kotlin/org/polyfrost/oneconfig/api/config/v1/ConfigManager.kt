/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.jetbrains.annotations.ApiStatus
import org.jetbrains.annotations.UnmodifiableView
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend
import org.polyfrost.oneconfig.api.config.v1.collect.PropertyCollector
import org.polyfrost.oneconfig.api.config.v1.collect.impl.OneConfigCollector
import org.polyfrost.oneconfig.api.config.v1.migrate.ConfigMigrations
import org.polyfrost.oneconfig.api.config.v1.migrate.MigrationRunner
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.OneConfigKeybindAdapter
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.PolyColorAdapter
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.ArrayDeque
import java.util.Collections
import java.util.Comparator
import java.util.Locale
import java.util.Objects
import java.util.TreeSet
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import java.util.function.BiConsumer
import java.util.function.Consumer
import java.util.function.Function
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

// every NightConfig serializer writes strings
@Suppress("UNCHECKED_CAST")
public class ConfigManager private constructor(onto: Path, vararg serializers: FileSerializer<*>) {

    @JvmDefaultWithoutCompatibility
    public fun interface ProfileChangeListener {
        public fun onProfileChanged(newProfile: String)

        public fun onProfileSaving(profile: String) {
        }

        /**
         * Called on the UI thread right before the configs are rebound from `profile`, which a rename
         * also does
         *
         * Unlike [onProfileSaving] this also runs when the profile is left without being saved
         */
        public fun onProfileUnloading(profile: String) {
        }

        public fun onProfileOperationFinished() {
        }

        public fun onProfileCreated(profile: String) {
        }

        public fun onProfileRenamed(oldProfile: String, newProfile: String) {
        }

        public fun onProfileDeleted(profile: String) {
        }

        public fun onProfileSpecificControlsChanged(enabled: Boolean) {
        }
    }

    public fun interface TreeRegistrationListener {
        public fun onTreeRegistered(tree: Tree)
    }

    /**
     * Called from the [Config] base constructor, so only fields set there such as [Config.id] can be read
     */
    @ApiStatus.Internal
    public fun interface ConfigSubmissionListener {
        public fun onConfigSubmitted(config: Config)
    }

    @ApiStatus.Internal
    public interface ProfileArchiveContributor {
        public fun entryName(): String

        public fun contribute(profile: String, profileDir: Path): ByteArray?
    }

    private class ProfileExport(val profile: String, val root: Path, val trees: Map<String, Tree>, val leftOut: MutableSet<String>)

    @JvmField internal val backend: FileBackend = object : FileBackend(onto, *serializers as Array<FileSerializer<String>>) {
        override fun beforeApply(tree: Tree, stored: Tree?) {
            // the other managers' trees are shared by all profiles
            if (this@ConfigManager !== active || !isRebindingProfiles()) return
            // these were reset before they were built
            if (initializedConfigs[tree.id]?.rebuildsTree() == true) return
            // callbacks may change options that already had their default, such as those of a preset
            repeat(2) { Config.restoreMissingDefaults(tree, stored) }
        }
    }
    @Volatile private var shutdown = false

    // trees are compared by identity to spot a replaced one
    private fun tracks(tree: Tree?): Boolean = tree != null && tree.id != null && backend.exists(tree.id) && backend.get(tree.id) === tree

    private fun adopt(tree: Tree) {
        val id = tree.id ?: return
        // configs build their tree anew and HUDs are loaded from their files, so only what nothing else brings back
        if (initializedConfigs.containsKey(id) || true == tree.getMetadata<Any>(PROFILE_LOCAL_METADATA)) return
        // left alone if something registered it anew in the meantime, as registering over that would clear the tree
        if (backend.exists(id) && true != backend.get(id)?.getMetadata<Any>(Backend.UI_PLACEHOLDER_METADATA)) return
        register(tree)
        if (true == tree.getMetadata<Any>(CompatSnapshots.SNAPSHOT_METADATA)) CompatSnapshots.INSTANCE.applyOrReset(tree)
    }

    public fun trees(): @UnmodifiableView Collection<Tree> = backend.trees

    public fun load(id: String): Tree? {
        runPendingMigrations()
        return backend.load(id)
    }

    public operator fun get(id: String?): Tree? {
        runPendingMigrations()
        return backend.get(id)
    }

    public fun exists(id: String?): Boolean {
        runPendingMigrations()
        return backend.exists(id)
    }

    @ApiStatus.Internal
    @Throws(Exception::class)
    public fun getNoRegister(p: Path): Tree? {
        runPendingMigrations()
        backend.flushWrites()
        return backend.load0(p, p.fileName.toString())
    }

    public fun save(id: String?): Boolean = backend.save(id)

    public fun save(t: Tree): Boolean = backend.save(t)

    @ApiStatus.Internal
    @JvmOverloads
    public fun saveInBackground(id: String, onFinished: BiConsumer<Boolean, Exception?> = BiConsumer { _, _ -> }) {
        val tree = if (backend.exists(id)) backend.get(id) else null
        saveInBackground(tree ?: throw IllegalArgumentException("no registered tree with ID " + id), onFinished)
    }

    @ApiStatus.Internal
    @JvmOverloads
    public fun saveInBackground(t: Tree, onFinished: BiConsumer<Boolean, Exception?> = BiConsumer { _, _ -> }) {
        backend.saveInBackground(t, onFinished)
    }

    @ApiStatus.Internal
    public fun writeInBackground(id: String, data: ByteArray) {
        backend.writeInBackground(id, data)
    }

    @ApiStatus.Internal
    public fun saveAllInBackground() {
        for (tree in trees()) saveInBackground(tree)
    }

    public fun saveAll() {
        backend.saveAll()
        backend.flushWrites()
    }

    public val folder: Path
        get() = backend.folder

    private fun runPendingMigrations() {
        if (this === active && MigrationRunner.beforeLoad(folder)) reloadLoadedTrees()
    }

    private fun reloadLoadedTrees() {
        for (tree in ArrayList<Tree>(backend.trees)) {
            if (tree.id == null) continue
            try {
                backend.load(tree)
            } catch (t: Throwable) {
                LOGGER.error("Failed to reload tree {} after config migrations", tree.id, t)
            }
        }
    }

    public fun register(t: Tree): Backend.RegistrationResult = register(t, false)

    @ApiStatus.Internal
    public fun registerInBackground(t: Tree): Backend.RegistrationResult = register(t, true)

    private fun register(t: Tree, background: Boolean): Backend.RegistrationResult {
        runPendingMigrations()
        if (this === active && true != t.getMetadata<Any>(CompatSnapshots.SNAPSHOT_METADATA)) {
            Config.captureDefaults(t)
        }
        val result = if (background) backend.registerInBackground(t) else backend.register(t)
        if (this === active) {
            val registered = result.get()
            // trees the backend never writes to their own file must not claim a top-level name another mod may own
            if (registered.id != null &&
                    true != registered.getMetadata<Any>(Backend.UI_ONLY_METADATA) &&
                    registered.getMetadata<Any>("custom_save") == null) {
                rememberProfileEntry(registered.id)
            }
            notifyTreeRegistered(registered)
        }
        return result
    }

    public fun delete(id: String?): Boolean = backend.delete(id)

    @ApiStatus.Internal
    public fun deleteInBackground(id: String?): Boolean = backend.deleteInBackground(id)

    /**
     * Stops tracking a tree without deleting its file, so it can be rebound to a new owner.
     */
    @ApiStatus.Internal
    public fun unregister(id: String?): Tree? = backend.unregister(id)

    @ApiStatus.Internal
    public fun gatherAll(sub: String): Collection<Tree> {
        runPendingMigrations()
        return backend.gatherAll(sub)
    }

    public fun register(o: Any, id: String): Tree? {
        val t = collect(o, id) ?: return null
        return register(t).get()
    }

    private fun withWatcher(): ConfigManager {
        try {
            backend.addWatcher()
        } catch (e: Exception) {
            LOGGER.error("Failed to register watcher onto {}", backend.folder, e)
        }
        return this
    }

    @Synchronized
    private fun onClose() {
        if (shutdown) return
        shutdown = true
        LOGGER.info("shutdown requested; saving all configs in ./{}", backend.folder.fileName)
        backend.writeDirectly()
        saveAll()
        backend.closeWatcher()
    }

    @Synchronized
    private fun close() {
        if (shutdown) return
        shutdown = true
        backend.flushWrites()
        backend.closeWatcher()
    }

    public companion object {
        @JvmField public val PROFILES_DIR: Path = Paths.get("profiles")
        @JvmField internal val LOGGER: Logger = LogManager.getLogger("OneConfig/Config")
        private val collectors = ArrayList<PropertyCollector>(1)
        private val internal = ConfigManager(Paths.get("oneconfig"), *NightConfigSerializer.ALL)
        private val core = ConfigManager(Paths.get("config"), *NightConfigSerializer.ALL)
        private val backup = ConfigManager(Paths.get("oneconfig", "backup"), *NightConfigSerializer.ALL)
        private var active: ConfigManager? = null
        private var initialized = false
        private var isFirstRun = false
        private val pendingInitialization = ArrayDeque<Config>()
        private val initializedConfigs = LinkedHashMap<String, Config>()
        // backends a profile switch closed, kept as whatever took a tree out of one before the switch puts it back there
        private val retired = ArrayList<ConfigManager>()
        private val PROFILE_LIFECYCLE_LOCK = ReentrantLock()
        private val PROFILE_OPERATION_BUDGET_NANOS = TimeUnit.SECONDS.toNanos(30L)
        private val MINIMUM_WAIT_NANOS = TimeUnit.MILLISECONDS.toNanos(500L)
        private val PROFILE_OPERATION_DEADLINE = ThreadLocal<Long>()
        private val REBINDING_PROFILES = ThreadLocal.withInitial { false }
        @Volatile private var profileSwitchDispatcher: Consumer<Runnable> = Consumer<Runnable> { it.run() }
        @Volatile private var storedTreeResolver: Function<Tree, Tree?> = Function { null }
        private val profileListeners = CopyOnWriteArrayList<ConfigManager.ProfileChangeListener>()
        private val treeListeners = CopyOnWriteArrayList<ConfigManager.TreeRegistrationListener>()
        private val submissionListeners = CopyOnWriteArrayList<ConfigManager.ConfigSubmissionListener>()
        private val archiveContributors = CopyOnWriteArrayList<ConfigManager.ProfileArchiveContributor>()

        public const val PROFILE_LOCAL_METADATA: String = "profileLocal"

        @JvmStatic
        public fun addProfileChangeListener(listener: ProfileChangeListener) {
            profileListeners.add(listener)
        }

        @ApiStatus.Internal
        @JvmStatic
        public fun addTreeRegistrationListener(listener: TreeRegistrationListener) {
            treeListeners.add(listener)
        }

        @ApiStatus.Internal
        @JvmStatic
        public fun addConfigSubmissionListener(listener: ConfigSubmissionListener) {
            submissionListeners.add(listener)
        }

        @ApiStatus.Internal
        @JvmStatic
        public fun addProfileArchiveContributor(contributor: ProfileArchiveContributor) {
            archiveContributors.add(contributor)
        }

        @JvmStatic
        public fun removeProfileChangeListener(listener: ProfileChangeListener) {
            profileListeners.remove(listener)
        }

        @JvmStatic
        public fun profileDir(profile: String): Path {
            val normalizedProfile = normalizeProfileName(profile, true)
            return if (normalizedProfile.isEmpty()) Paths.get("config") else PROFILES_DIR.resolve(normalizedProfile)
        }

        init {
            ObjectSerializer.INSTANCE.registerTypeAdapter(PolyColorAdapter())
            ObjectSerializer.INSTANCE.registerTypeAdapter(OneConfigKeybindAdapter())
            registerCollector(OneConfigCollector())
            Runtime.getRuntime().addShutdownHook(Thread({
                val current = active
                current?.onClose()
                CompatSnapshots.INSTANCE.writeDirectly()
                internal().backend.writeDirectly()
            }, "OneConfig Config Save"))
        }

        private fun profilesProp(name: String): Property<*> =
            requireNotNull(internal().get("profiles.json")?.getProp(name)) { "profiles.json has no $name" }

        /**
         * Returns a reference to the internal config manager which is mounted onto the ./OneConfig directory
         */
        @JvmStatic
        public fun internal(): ConfigManager = internal

        /**
         * Returns a reference to config manager which contains the backup configs and is mounted onto the ./OneConfig/backup directory
         *
         * internal use only
         * used for the restore to default buttons
         */
        @ApiStatus.Internal
        @JvmStatic
        public fun backup(): ConfigManager = backup

        /**
         * Returns a reference to the active config manager which is mounted to the current active profile
         */
        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun active(): ConfigManager = synchronized(ConfigManager::class.java) { activeLocked() }

        private fun activeLocked(): ConfigManager {
            active?.let { return it }
            initProfiles()
            return checkNotNull(active) { "opening the active profile did not set a config manager" }
        }

        @ApiStatus.Internal
        @JvmStatic
        public fun initialize() {
            if (initialized) {
                LOGGER.error("Config already initialized!")
                return
            }
            initialized = true
            val t1 = System.nanoTime()
            LOGGER.info("Initializing {} configs...", pendingInitialization.size)
            while (pendingInitialization.isNotEmpty()) {
                val config = pendingInitialization.poll() ?: continue
                try {
                    config.runInitialize(true)
                } catch (t: Throwable) {
                    failedInitialization.add(config.id)
                    val half = config.tree
                    config.tree = null
                    if (half?.id != null) {
                        try {
                            half.id?.let(active()::unregister)
                        } catch (u: Throwable) {
                            LOGGER.warn("failed to unregister the half-built tree for config {}", config.id, u)
                        }
                    }
                    LOGGER.error("failed to initialize config {}, skipping it", config.id, t)
                }
            }
            LOGGER.info("Initialized configs in {}ms", (System.nanoTime() - t1) / 1_000_000.0)
        }

        private val failedInitialization = ConcurrentHashMap.newKeySet<String>()

        @JvmStatic
        // Config is Java and calls it by this name
        @JvmName("didInitializationFail")
        internal fun didInitializationFail(config: Config): Boolean = failedInitialization.contains(config.id)

        /**
         * Makes configs created from now on wait for the next [initialize] again, for mods that start after
         * the game did
         */
        @ApiStatus.Internal
        @JvmStatic
        public fun reopenInitialization() {
            initialized = false
        }

        @ApiStatus.Internal
        @JvmStatic
        public fun submitForInitialization(config: Config) {
            // never initialize synchronously here because this runs from the Config base constructor
            // before subclass field initializers have run so collect() would read uninitialized fields
            if (!initialized) {
                pendingInitialization.add(config)
            }
            for (listener in submissionListeners) {
                try {
                    listener.onConfigSubmitted(config)
                } catch (t: Throwable) {
                    LOGGER.error("config submission listener failed for {}", config.id, t)
                }
            }
        }

        @JvmStatic
        // Config is Java and calls it by this name
        @JvmName("markInitialized")
        // locks the class like the other users of it, which @Synchronized would not do in here
        internal fun markInitialized(config: Config) {
            synchronized(ConfigManager::class.java) {
                initializedConfigs[config.id] = config
            }
        }

        @ApiStatus.Internal
        @JvmStatic
        public fun setProfileSwitchDispatcher(dispatcher: Consumer<Runnable>?) {
            profileSwitchDispatcher = dispatcher ?: Consumer { it.run() }
        }

        /**
         * Sets what finds the options for a file of another profile that no registered tree has the id of
         */
        @ApiStatus.Internal
        @JvmStatic
        public fun setStoredTreeResolver(resolver: Function<Tree, Tree?>) {
            storedTreeResolver = resolver
        }

        @ApiStatus.Internal
        @JvmStatic
        public fun isRebindingProfiles(): Boolean = REBINDING_PROFILES.get()

        @JvmStatic
        // Config is Java and calls it by this name
        @JvmName("removePendingInitialization")
        internal fun removePendingInitialization(config: Config) {
            pendingInitialization.remove(config)
        }

        /**
         * Stops a config that is waiting for [initialize] from being initialized, such as one whose constructor threw
         */
        @ApiStatus.Internal
        @JvmStatic
        public fun cancelInitialization(config: Config) {
            removePendingInitialization(config)
        }

        /**
         * The configs created so far that are still waiting for [initialize]
         */
        @ApiStatus.Internal
        @JvmStatic
        public fun pendingConfigs(): List<Config> = ArrayList<Config>(pendingInitialization)

        @JvmStatic
        // Config is Java and calls it by this name
        @JvmName("isPendingInitialization")
        internal fun isPendingInitialization(config: Config): Boolean = pendingInitialization.contains(config)

        @JvmStatic
        // Config is Java and calls it by this name
        @JvmName("reportResetOptions")
        internal fun reportResetOptions(config: Config, options: List<String>) {
            val id = config.tree?.id ?: return
            val mgr = active()
            try {
                val file = mgr.folder.resolve(id)
                val backup = mgr.folder.resolve(id + ".corrupted")
                if (Files.exists(backup)) {
                    LOGGER.warn("keeping existing backup {}.corrupted of problematic config {}", id, id)
                } else if (Files.exists(file)) {
                    Files.copy(file, backup)
                    LOGGER.warn("backed up problematic config {} to {}.corrupted", id, id)
                }
            } catch (e: IOException) {
                LOGGER.error("failed to back up problematic config {}", id, e)
            }
            // persist the reset values so the incompatible entries are scrubbed from the file
            mgr.saveInBackground(id)
            LOGGER.warn("reset {} incompatible option(s) in config {}: {}", options.size, id, options)
            notifyResetOptions(config, options)
        }

        private fun notifyResetOptions(config: Config, options: List<String>) {
            try {
                val name = config.title ?: config.id
                val message = if (options.size == 1) {
                    "The option '" + options[0] + "' could not be loaded and was reset to its default. A backup was saved as " + config.tree.id + ".corrupted."
                } else {
                    options.size.toString() + " options could not be loaded and were reset to their defaults (" + options.joinToString() + "). A backup was saved as " + config.tree.id + ".corrupted."
                }
                Notifications.error(name + ": options reset", message)
            } catch (t: Throwable) {
                LOGGER.error("failed to notify about reset options for config {}", config.id, t)
            }
        }

        private val writeFailureNotified = AtomicBoolean()

        @JvmStatic
        // Config is Java and calls it by this name
        @JvmName("notifyWriteFailed")
        internal fun notifyWriteFailed(config: Config, cause: Throwable?) {
            if (cause == null) {
                LOGGER.error("config {} reported an unsuccessful save with no underlying error", config.id)
                return
            }
            if (!writeFailureNotified.compareAndSet(false, true)) return
            try {
                val name = config.title ?: config.id
                val root = cause.cause ?: cause
                val reason = root.message
                val tail = if (reason != null) {
                    " (" + reason + ")."
                } else {
                    ". This is usually a full disk or a config folder OneConfig cannot write to."
                }
                Notifications.error(name + ": could not save config",
                        "OneConfig could not save this config" + tail +
                                " Your settings still work this session but will not be kept;" +
                                " the log has the exact cause.")
            } catch (t: Throwable) {
                LOGGER.error("failed to notify about the write failure for config {}", config.id, t)
            }
        }

        private fun initProfiles() {
            addProfileChangeListener(CompatSnapshots.INSTANCE)
            // persisted key, keep its name
            val ownedProfileSubdirs = Properties.simple(
                    "ownedProfileSubdirs", "Owned Profile Entries",
                    "Top-level profile files and directories known to OneConfig.", emptyArray<String>(), Array<String>::class.java
            )
            ownedProfileSubdirs.addMetadata("hidden", true)
            val result = internal().register(
                    Tree.tree("profiles.json").put(
                            Properties.simple("activeProfile", "Active Profile", "The profile which is currently open.", ""),
                            Properties.simple("favoriteProfiles", "Favorite Profiles", "Profiles marked as favorites.", emptyArray<String>(), Array<String>::class.java),
                            Properties.simple("profileIcons", "Profile Icons", "Icon names assigned to profiles.", emptyArray<String>(), Array<String>::class.java),
                            Properties.simple("profileSpecificControls", "Profile-specific Controls", "Whether Minecraft controls are stored per profile.", true),
                            ownedProfileSubdirs
                    )
            )
            if (result.state == Backend.RegistrationResult.NEW) {
                isFirstRun = true
                LOGGER.info("Welcome to OneConfig!")
            }
            if (result.get().getProp("favoriteProfiles") == null) {
                result.get().put(Properties.simple("favoriteProfiles", "Favorite Profiles", "Profiles marked as favorites.", emptyArray<String>(), Array<String>::class.java))
                internal().save("profiles.json")
            }
            if (result.get().getProp("profileIcons") == null) {
                result.get().put(Properties.simple("profileIcons", "Profile Icons", "Icon names assigned to profiles.", emptyArray<String>(), Array<String>::class.java))
                internal().save("profiles.json")
            }
            if (result.get().getProp("profileSpecificControls") == null) {
                result.get().put(Properties.simple("profileSpecificControls", "Profile-specific Controls", "Whether Minecraft controls are stored per profile.", true))
                internal().save("profiles.json")
            }
            if (result.get().getProp("ownedProfileSubdirs") == null) {
                val property = Properties.simple(
                        "ownedProfileSubdirs", "Owned Profile Entries",
                        "Top-level profile files and directories known to OneConfig.", emptyArray<String>(), Array<String>::class.java
                )
                property.addMetadata("hidden", true)
                result.get().put(property)
                internal().save("profiles.json")
            }
            var activeProfile = result.get().getProp("activeProfile")?.getAs<String?>()
            try {
                activeProfile = normalizeProfileName(activeProfile, true)
            } catch (_: IllegalArgumentException) {
                LOGGER.warn("Active profile {} is invalid, falling back to root", activeProfile)
                activeProfile = ""
            }
            if (activeProfile.isNotEmpty() && !Files.isDirectory(profilePath(activeProfile))) {
                LOGGER.warn("Active profile {} does not exist, falling back to root", activeProfile)
                activeProfile = ""
            }
            openProfile(activeProfile, false)
        }

        @JvmStatic
        public fun openProfile(profile: String) {
            runProfileOperation { openProfile0(profile) }
        }

        private fun openProfile0(profile: String) {
            openProfile0(profile, null)
        }

        private fun openProfile0(profile: String, alreadySavedProfile: String?) {
            val normalizedProfile = normalizeProfileName(profile, true)
            val previousProfile: String
            synchronized(ConfigManager::class.java) {
                require(normalizedProfile.isEmpty() || Files.isDirectory(profilePath(normalizedProfile))) { "Profile does not exist: " + normalizedProfile }
                previousProfile = activeProfile()
            }
            // Profile listeners own state which is not part of the config backend (for example,
            // Minecraft controls). Save it while the outgoing profile is still the committed owner.
            if (previousProfile != alreadySavedProfile) saveProfileState(previousProfile)
            openProfileOnUiThread(normalizedProfile, false)
            notifyProfileChanged(normalizedProfile)
        }

        private fun openProfile(profile: String, restoreDefaults: Boolean) {
            val normalizedProfile = normalizeProfileName(profile, true)
            require(normalizedProfile.isEmpty() || Files.isDirectory(profilePath(normalizedProfile))) { "Profile does not exist: " + normalizedProfile }
            val externalTrees = ArrayList<Tree>()
            val closing = active
            if (closing != null) {
                val outgoing = activeProfile()
                for (listener in profileListeners) {
                    try {
                        listener.onProfileUnloading(outgoing)
                    } catch (t: Throwable) {
                        LOGGER.error("Profile unload listener failed", t)
                    }
                }
                for (t in closing.trees()) {
                    val id = t.id
                    if (id == null || initializedConfigs.containsKey(id)) continue
                    if (true == t.getMetadata<Any>(PROFILE_LOCAL_METADATA)) continue
                    externalTrees.add(t)
                }
                closing.close()
                // emptied so that a tree put back later stands out, see rebindDetached()
                for (t in ArrayList<Tree>(closing.trees())) {
                    t.id?.let(closing::unregister)
                }
                retired.add(closing)
            }
            profilesProp("activeProfile").setAs(normalizedProfile)
            internal().saveInBackground("profiles.json")
            val serializers = core.backend.serializers.toTypedArray()
            val opened = if (normalizedProfile.isEmpty()) {
                LOGGER.info("opened config manager onto root (no profile)")
                ConfigManager(Paths.get("config"), *serializers).withWatcher()
            } else {
                LOGGER.info("opening profile {}", normalizedProfile)
                ConfigManager(PROFILES_DIR.resolve(normalizedProfile), *serializers).withWatcher()
            }
            active = opened
            MigrationRunner.profileOpened(opened.folder)
            val wasRebinding: Boolean = REBINDING_PROFILES.get()
            REBINDING_PROFILES.set(true)
            try {
                rebindInitializedConfigs(restoreDefaults)
                for (t in externalTrees) {
                    try {
                        // the others are reset when they are loaded
                        if (restoreDefaults &&
                                t.getMetadata<Any>("custom_save") != null &&
                                true != t.getMetadata<Any>(CompatSnapshots.SNAPSHOT_METADATA) &&
                                true != t.getMetadata<Any>(Backend.UI_ONLY_METADATA)) {
                            Config.restoreCapturedDefaults(t)
                        }
                        opened.register(t)
                    } catch (ex: Throwable) {
                        LOGGER.error("Failed to rebind external tree {} onto profile {}", t.id, normalizedProfile, ex)
                    }
                }
            } finally {
                if (wasRebinding) REBINDING_PROFILES.set(true)
                else REBINDING_PROFILES.remove()
            }
        }

        /**
         * Binds what is registered but not on the active profile to it: configs whose tree is not in the active backend,
         * and trees put back into a backend that a profile switch has closed. Hotwire returns a mod's objects to where it
         * took them from when the mod went off, which is no longer where they belong if the profile changed since.
         *
         * Each is loaded from the active profile, or reset to its defaults when the profile has nothing stored for it
         */
        @ApiStatus.Internal
        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun rebindDetached() {
            synchronized(ConfigManager::class.java) {
                val mgr = activeLocked()
                val wasRebinding: Boolean = REBINDING_PROFILES.get()
                REBINDING_PROFILES.set(true)
                try {
                    for (config in ArrayList<Config>(initializedConfigs.values)) {
                        // one whose setup failed has no tree, and one that builds its tree only once would merge it into
                        // itself by registering it again, which clears it
                        val id = config.tree?.id
                    if (id == null || mgr.tracks(config.tree)) continue
                        try {
                            // its file goes by the tree's spelling of the id
                            config.rebindToActiveProfile(!Files.exists(mgr.folder.resolve(id)))
                        } catch (t: Throwable) {
                            LOGGER.error("Failed to rebind config {} onto the active profile", config.id, t)
                        }
                    }
                    for (closed in retired) {
                        for (tree in ArrayList<Tree>(closed.trees())) {
                            tree.id?.let(closed::unregister)
                            try {
                                mgr.adopt(tree)
                            } catch (t: Throwable) {
                                LOGGER.error("Failed to rebind tree {} onto the active profile", tree.id, t)
                            }
                        }
                    }
                } finally {
                    if (wasRebinding) REBINDING_PROFILES.set(true)
                    else REBINDING_PROFILES.remove()
                }
            }
        }

        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun activeProfile(): String {
            synchronized(ConfigManager::class.java) {
                activeLocked()
                return profilesProp("activeProfile").getAs<String?>() ?: ""
            }
        }

        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun profiles(): List<String> {
            synchronized(ConfigManager::class.java) {
                activeLocked()
                val out = ArrayList<String>()
                out.add("")
                try {
                    Files.createDirectories(PROFILES_DIR)
                    importDroppedProfiles()
                    Files.list(PROFILES_DIR).use { stream ->
                        stream.filter(Files::isDirectory)
                                .map { path -> path.fileName.toString() }
                                // names that don't survive normalization would make every operation act on a different profile
                                .filter { fileName -> !fileName.startsWith(".") && fileName == fileName.trim { it <= ' ' } }
                                .sorted(String.CASE_INSENSITIVE_ORDER)
                                .forEach(out::add)
                    }
                } catch (e: IOException) {
                    LOGGER.error("Failed to list profiles", e)
                }
                return Collections.unmodifiableList(out)
            }
        }

        @Throws(IOException::class)
        private fun importDroppedProfiles() {
            val archives = ArrayList<Path>()
            Files.list(PROFILES_DIR).use { stream ->
                stream.filter { path -> Files.isRegularFile(path) && path.fileName.toString().lowercase(Locale.ROOT).endsWith(".zip") }
                        .forEach(archives::add)
            }
            for (archive in archives) importDroppedProfile(archive)
        }

        private fun importDroppedProfile(archive: Path) {
            val fileName = archive.fileName.toString()
            val name: String
            val target: Path
            try {
                name = normalizeNewProfileName(fileName.substring(0, fileName.length - ".zip".length))
                target = profilePath(name)
            } catch (_: IllegalArgumentException) {
                LOGGER.warn("Ignoring profile archive with an invalid name: {}", fileName)
                return
            }
            if (Files.exists(target)) {
                LOGGER.warn("Not importing {}: a profile named {} already exists", fileName, name)
                return
            }
            var staging: Path? = null
            try {
                staging = Files.createTempDirectory(PROFILES_DIR, ".oneconfig-import-")
                unzip(archive, staging)
                Files.move(unwrapArchiveFolder(staging, name), target)
                Files.deleteIfExists(archive)
                LOGGER.info("Imported profile {} from {}", name, fileName)
            }  catch (e: IOException) {
                LOGGER.error("Failed to import profile archive: " + fileName, e)
            } catch (e: RuntimeException) {
                LOGGER.error("Failed to import profile archive: " + fileName, e)
            } finally {
                if (staging != null) {
                    try {
                        deleteDirectory(staging)
                    } catch (e: IOException) {
                        LOGGER.warn("Failed to clean up after importing {}", fileName, e)
                    }
                }
            }
        }

        @Throws(IOException::class)
        private fun unzip(archive: Path, destination: Path) {
            val root = destination.toAbsolutePath().normalize()
            ZipFile(archive.toFile()).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.name.startsWith("__MACOSX/")) continue
                    val out = root.resolve(entry.name).normalize()
                    if (!out.startsWith(root)) throw IOException("Archive entry escapes the profile: " + entry.name)
                    if (entry.isDirectory) {
                        Files.createDirectories(out)
                        continue
                    }
                    Files.createDirectories(out.parent)
                    zip.getInputStream(entry).use { `in` ->
                        Files.copy(`in`, out, StandardCopyOption.REPLACE_EXISTING)
                    }
                }
            }
        }

        @Throws(IOException::class)
        private fun unwrapArchiveFolder(staging: Path, name: String): Path {
            val children = ArrayList<Path>()
            Files.list(staging).use { stream ->
                stream.forEach(children::add)
            }
            if (children.size != 1) return staging
            val only = children[0]
            return if (Files.isDirectory(only) && only.fileName.toString() == name) only else staging
        }

        @JvmStatic
        public fun createProfile(profile: String) {
            runProfileOperation { createProfile0(profile) }
        }

        private fun createProfile0(profile: String) {
            val name = normalizeNewProfileName(profile)
            val path = profilePath(name)
            val previousProfile: String
            synchronized(ConfigManager::class.java) {
                require(!Files.exists(path)) { "Profile already exists: " + name }
                previousProfile = activeProfile()
            }
            saveProfileState(previousProfile)
            try {
                Files.createDirectories(PROFILES_DIR)
                Files.createDirectory(path)
            } catch (e: FileAlreadyExistsException) {
                throw IllegalArgumentException("Profile already exists: " + name, e)
            } catch (e: IOException) {
                throw IllegalStateException("Failed to create profile: " + name, e)
            }
            try {
                openProfileOnUiThread(name, true)
            } catch (failure: Throwable) {
                try {
                    if (activeProfile() != previousProfile) openProfileOnUiThread(previousProfile, false)
                } catch (restoreFailure: Throwable) {
                    failure.addSuppressed(restoreFailure)
                }
                try {
                    deleteDirectory(path)
                } catch (cleanupFailure: IOException) {
                    failure.addSuppressed(cleanupFailure)
                }
                throw failure
            }
            notifyProfileCreated(name)
            synchronized(ConfigManager::class.java) {
                activeLocked().saveAll()
            }
            notifyProfileChanged(name)
        }

        @JvmStatic
        public fun cloneProfile(profile: String, newProfile: String) {
            runProfileOperation { cloneProfile0(profile, newProfile) }
        }

        private fun cloneProfile0(profile: String, newProfile: String) {
            val normalizedProfile = normalizeProfileName(profile, true)
            val name = normalizeNewProfileName(newProfile)
            val source = profileDir(normalizedProfile)
            val target = profilePath(name)
            val ownedEntries: Set<String>
            val currentProfile: String
            synchronized(ConfigManager::class.java) {
                require(normalizedProfile.isEmpty() || Files.isDirectory(source)) { "Profile does not exist: " + normalizedProfile }
                require(!Files.exists(target)) { "Profile already exists: " + name }
                ownedEntries = if (normalizedProfile.isEmpty()) ownedProfileEntries() else Collections.emptySet()
                currentProfile = activeProfile()
            }
            saveProfileState(normalizedProfile)
            if (normalizedProfile != currentProfile) saveProfileState(currentProfile)
            try {
                Files.createDirectories(PROFILES_DIR)
                Files.createDirectory(target)
            } catch (e: FileAlreadyExistsException) {
                throw IllegalArgumentException("Profile already exists: " + name, e)
            } catch (e: IOException) {
                throw IllegalStateException("Failed to create cloned profile: " + name, e)
            }
            try {
                if (normalizedProfile.isEmpty()) {
                    copyProfileFiles(source, target, ownedEntries)
                } else {
                    copyDirectory(source, target)
                }
            } catch (e: IOException) {
                try {
                    deleteDirectory(target)
                } catch (cleanupError: IOException) {
                    e.addSuppressed(cleanupError)
                }
                throw IllegalStateException("Failed to clone profile: " + normalizedProfile, e)
            }
            val icon = profileIcon(normalizedProfile)
            if (icon != DEFAULT_PROFILE_ICON) setProfileIcon(name, icon)
            openProfile0(name, currentProfile)
        }

        // the Default profile is the shared config folder, so only these top-level entries are OneConfig's
        private fun ownedProfileEntries(): Set<String> {
            activeLocked()
            val entries = HashSet<String>()
            // HUD files belong to OneConfig even when their providing mod is not present in this run,
            // so they must not disappear from a clone or export of the Default profile.
            entries.add("huds")
            entries.addAll(CompatSnapshotStore.FILE_NAMES)
            // without these, migrations would run again on values they already changed
            entries.addAll(STATE_FILES)
            val property = internal().get("profiles.json")?.getProp("ownedProfileSubdirs")
            if (property != null) addOwnedProfileEntries(entries, property.get())
            return entries
        }

        private fun rememberProfileEntry(id: String?) {
            val entry = profileEntry(id) ?: return
            synchronized(ConfigManager::class.java) {
                val property = internal().get("profiles.json")?.getProp("ownedProfileSubdirs") ?: return
                val entries = HashSet<String>()
                addOwnedProfileEntries(entries, property.get())
                if (!entries.add(entry)) return
                val sorted = ArrayList<String>(entries)
                sorted.sortWith(String.CASE_INSENSITIVE_ORDER)
                property.setAs(sorted.toTypedArray())
                internal().saveInBackground("profiles.json")
            }
        }

        private fun addOwnedProfileEntries(out: MutableSet<String>, value: Any?) {
            if (value is Array<*>) {
                for (entry in value) addOwnedProfileEntry(out, entry)
            } else if (value is Iterable<*>) {
                for (entry in value) addOwnedProfileEntry(out, entry)
            } else {
                addOwnedProfileEntry(out, value)
            }
        }

        private fun addOwnedProfileEntry(out: MutableSet<String>, value: Any?) {
            if (value == null) return
            val entry = value.toString()
            if (isSafeProfileEntry(entry)) out.add(entry)
        }

        private fun profileEntry(id: String?): String? {
            if (id == null) return null
            val slash = id.indexOf('/')
            val backslash = id.indexOf('\\')
            val separator = if (slash < 0) backslash else if (backslash < 0) slash else Math.min(slash, backslash)
            if (separator == 0) return null
            val entry = if (separator < 0) id else id.substring(0, separator)
            return if (isSafeProfileEntry(entry)) entry else null
        }

        private fun isSafeProfileEntry(entry: String): Boolean = entry.isNotEmpty() &&
                entry != "." &&
                entry != ".." &&
                entry.indexOf('/') < 0 &&
                entry.indexOf('\\') < 0

        @Throws(IOException::class)
        private fun copyProfileFiles(source: Path, target: Path, ownedEntries: Set<String>) {
            if (!Files.exists(source)) return
            Files.createDirectories(target)
            Files.newDirectoryStream(source).use { stream ->
                for (entry in stream) {
                    val name = entry.fileName.toString()
                    if (!ownedEntries.contains(name)) continue
                    if (Files.isDirectory(entry)) {
                        copyDirectory(entry, target.resolve(name))
                    } else if (Files.isRegularFile(entry)) {
                        copyFileSafely(entry, target.resolve(name))
                    }
                }
            }
        }

        @Throws(IOException::class)
        private fun copyFileSafely(from: Path, to: Path) {
            Files.createDirectories(to.parent)
            try {
                Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING)
            } catch (ignored: NoSuchFileException) {
                if (Files.exists(from)) throw ignored
            }
        }

        @JvmStatic
        public fun renameProfile(profile: String, newProfile: String) {
            runProfileOperation { renameProfile0(profile, newProfile) }
        }

        private fun renameProfile0(profile: String, newProfile: String) {
            val normalizedProfile = normalizeProfileName(profile, false)
            val normalizedNewProfile = normalizeNewProfileName(newProfile)
            if (normalizedProfile == normalizedNewProfile) return
            val oldPath = profilePath(normalizedProfile)
            val newPath = profilePath(normalizedNewProfile)
            synchronized(ConfigManager::class.java) {
                require(Files.isDirectory(oldPath)) { "Profile does not exist: " + normalizedProfile }
                require(!isTaken(newPath, oldPath)) { "Profile already exists: " + normalizedNewProfile }
            }
            saveProfileState(normalizedProfile)
            val activeProfile = activeProfile() == normalizedProfile
            val from = normalizedProfile
            val to = normalizedNewProfile
            runLockedOnUiThread({ moveProfile(from, to, oldPath, newPath, activeProfile) }, "the profile rename")
            notifyProfileRenamed(normalizedProfile, normalizedNewProfile)
            if (activeProfile) notifyProfileChanged(normalizedNewProfile)
        }

        private fun moveProfile(profile: String, newProfile: String, oldPath: Path, newPath: Path, activeProfile: Boolean) {
            require(Files.isDirectory(oldPath)) { "Profile does not exist: " + profile }
            require(!isTaken(newPath, oldPath)) { "Profile already exists: " + newProfile }
            val favorite = isFavoriteProfile(profile)
            val icon = profileIcon(profile)
            if (activeProfile) activeLocked().saveAll()
            try {
                if (Files.exists(newPath)) {
                    // moving directly is a no-op for a case-only rename on a case-insensitive filesystem
                    val staging = oldPath.resolveSibling(".oneconfig-rename-" + newProfile)
                    Files.move(oldPath, staging)
                    try {
                        Files.move(staging, newPath)
                    } catch (e: IOException) {
                        try {
                            Files.move(staging, oldPath)
                        } catch (rollbackFailure: IOException) {
                            e.addSuppressed(rollbackFailure)
                        }
                        throw e
                    }
                } else {
                    Files.move(oldPath, newPath)
                }
            } catch (e: IOException) {
                throw IllegalStateException("Failed to rename profile: " + profile, e)
            }
            if (favorite) {
                setFavoriteProfile(profile, false)
                setFavoriteProfile(newProfile, true)
            }
            setProfileIcon(profile, null)
            if (icon != DEFAULT_PROFILE_ICON) {
                setProfileIcon(newProfile, icon)
            }
            if (activeProfile) {
                openProfile(newProfile, false)
            }
        }

        // a case-only rename on a case-insensitive filesystem finds the profile itself at the new path
        private fun isTaken(newPath: Path, oldPath: Path): Boolean {
            try {
                return Files.exists(newPath) && !Files.isSameFile(newPath, oldPath)
            } catch (_: IOException) {
                return true
            }
        }

        @JvmStatic
        public fun deleteProfile(profile: String) {
            runProfileOperation { deleteProfile0(profile) }
        }

        private fun deleteProfile0(profile: String) {
            val normalizedProfile = normalizeProfileName(profile, false)
            synchronized(ConfigManager::class.java) {
                require(Files.isDirectory(profilePath(normalizedProfile))) { "Profile does not exist: " + normalizedProfile }
            }
            val switchedToRoot = activeProfile() == normalizedProfile
            if (switchedToRoot) openProfileOnUiThread("", false)
            var failure: IllegalStateException? = null
            synchronized(ConfigManager::class.java) {
                try {
                    deleteDirectory(profilePath(normalizedProfile))
                    setProfileIcon(normalizedProfile, null)
                    setFavoriteProfile(normalizedProfile, false)
                } catch (e: IOException) {
                    failure = IllegalStateException("Failed to delete profile: " + normalizedProfile, e)
                }
            }
            if (failure != null) {
                if (switchedToRoot) notifyProfileChanged("")
                throw failure
            }
            notifyProfileDeleted(normalizedProfile)
            if (switchedToRoot) notifyProfileChanged("")
        }

        /**
         * Saves the profile as a zip file
         *
         * Values marked as secure are left out, and so is everything that no registered config declares, as it may be
         * secure too. The player is told about configs that are left out completely
         */
        @JvmStatic
        public fun exportProfile(profile: String, destination: Path) {
            runProfileOperation { exportProfile0(profile, destination) }
        }

        private fun exportProfile0(profile: String, destination: Path) {
            val normalizedProfile = normalizeProfileName(profile, true)
            Objects.requireNonNull(destination, "destination")
            val source = profileDir(normalizedProfile).toAbsolutePath().normalize()
            val target = destination.toAbsolutePath().normalize()
            requireNotNull(target.parent) { "Export destination must be a file path" }
            val ownedEntries: Set<String>
            synchronized(ConfigManager::class.java) {
                require(normalizedProfile.isEmpty() || Files.isDirectory(source)) { "Profile does not exist: " + normalizedProfile }
                require(!target.startsWith(source)) { "Export destination cannot be inside the profile" }
                ownedEntries = if (normalizedProfile.isEmpty()) ownedProfileEntries() else Collections.emptySet()
            }
            saveProfileState(normalizedProfile)
            val leftOut = TreeSet<String>()
            val export = ProfileExport(normalizedProfile, source, liveTrees(), leftOut)
            var temporary: Path? = null
            try {
                val parent = target.parent
                Files.createDirectories(parent)
                val realSource = source.toRealPath()
                val realParent = parent.toRealPath()
                require(!realParent.startsWith(realSource)) { "Export destination cannot be inside the profile" }
                // zips there are auto-imported and deleted by profiles()
                require(!Files.isDirectory(PROFILES_DIR) || realParent != PROFILES_DIR.toRealPath()) { "Export destination cannot be the profiles folder" }
                temporary = Files.createTempFile(parent, "oneconfig-profile-", ".zip.tmp")
                ZipOutputStream(Files.newOutputStream(temporary)).use { zip ->
                    if (normalizedProfile.isEmpty()) {
                        if (Files.exists(source)) {
                            Files.newDirectoryStream(source).use { stream ->
                                for (entry in stream) {
                                    if (!ownedEntries.contains(entry.fileName.toString())) continue
                                    if (Files.isDirectory(entry)) {
                                        zipDirectory(entry, zip, export)
                                    } else if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                                        zipFile(entry, zip, export)
                                    }
                                }
                            }
                        }
                    } else {
                        zipDirectory(source, zip, export)
                    }
                    writeArchiveContributions(normalizedProfile, source, zip)
                }
                try {
                    Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
                }
                temporary = null
            } catch (e: IOException) {
                try {
                    if (temporary != null) Files.deleteIfExists(temporary)
                } catch (cleanupError: IOException) {
                    e.addSuppressed(cleanupError)
                }
                throw IllegalStateException("Failed to export profile: " + normalizedProfile, e)
            }
            if (leftOut.isNotEmpty()) notifyLeftOut(leftOut)
        }

        @Throws(IOException::class)
        private fun writeArchiveContributions(profile: String, source: Path, zip: ZipOutputStream) {
            for (contributor in archiveContributors) {
                val name = contributor.entryName()
                val existing = source.resolve(name)
                var data: ByteArray?
                try {
                    data = contributor.contribute(profile, source)
                } catch (e: RuntimeException) {
                    LOGGER.warn("Failed to add {} to the export of profile {}", name, profile, e)
                    data = null
                }
                if (data == null && Files.isRegularFile(existing, LinkOption.NOFOLLOW_LINKS)) data = Files.readAllBytes(existing)
                if (data == null) continue
                zip.putNextEntry(ZipEntry(name))
                zip.write(data)
                zip.closeEntry()
            }
        }

        @Throws(IOException::class)
        private fun zipDirectory(directory: Path, zip: ZipOutputStream, export: ProfileExport) {
            if (!Files.exists(directory)) return
            Files.walk(directory).use { stream ->
                val iterator = stream.iterator()
                while (iterator.hasNext()) {
                    val entry = iterator.next()
                    if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) zipFile(entry, zip, export)
                }
            }
        }

        @Throws(IOException::class)
        private fun zipFile(file: Path, zip: ZipOutputStream, export: ProfileExport) {
            if (CORRUPTED_BACKUP.containsMatchIn(file.fileName.toString())) return
            val name = export.root.relativize(file).toString().replace('\\', '/')
            // it has the values of every compat config and is only read from the Default profile's own folder
            if (name == CompatSnapshotStore.BASELINE_FILE_NAME) return
            for (contributor in archiveContributors) {
                if (name == contributor.entryName()) return
            }
            val data = when (name) {
                CompatSnapshotStore.FILE_NAME -> CompatSnapshots.INSTANCE.export(export.profile, export.leftOut)
                in CompatSnapshotStore.FILE_NAMES, in STATE_FILES -> Files.readAllBytes(file)
                else -> withoutSecureValues(file, export.trees[name], name.startsWith("huds/"))
            }
            if (data == null) {
                export.leftOut.add(name)
                return
            }
            zip.putNextEntry(ZipEntry(name))
            zip.write(data)
            zip.closeEntry()
        }

        private fun liveTrees(): Map<String, Tree> {
            val out = HashMap<String, Tree>()
            for (tree in active().trees()) {
                val id = tree.id ?: continue
                out[Paths.get(id).normalize().toString().replace('\\', '/')] = tree
            }
            return out
        }

        // null if nobody can tell which of its values are secure
        @Throws(IOException::class)
        private fun withoutSecureValues(file: Path, registered: Tree?, hud: Boolean): ByteArray? {
            val serializer = serializerFor(file) ?: return null
            val src = String(Files.readAllBytes(file), StandardCharsets.UTF_8)
            if (src.isBlank()) return ByteArray(0)
            val saved = try {
                serializer.deserialize(src)
            } catch (_: Exception) {
                return null
            }
            val live = (registered ?: storedTreeResolver.apply(saved))?.takeIf(::declaresOptions) ?: return null
            // old versions stored where a HUD is in these, which are still read but not declared
            val position = if (hud) {
                listOf("x", "y").filter { live.getProp(it)?.isStoredOnly != false }.mapNotNull(saved::getProp).filter { it.get() is Number }
            } else emptyList()
            stripSecure(live, saved)
            position.forEach(saved::put)
            // never the file's own text, as that can have comments
            return serializer.serialize(saved).toByteArray(StandardCharsets.UTF_8)
        }

        private fun notifyLeftOut(files: Collection<String>) {
            LOGGER.warn("Left out of the profile export, as no loaded mod declares their options: {}", files)
            try {
                val names = files.map { it.substringAfterLast('/').substringBeforeLast('.').replace(HUD_NUMBER, "") }.distinct()
                val more = names.size - MAX_LEFT_OUT_NAMES
                Notifications.warning("Some settings were not exported",
                        "Their mods aren't loaded, so OneConfig can't tell if they contain passwords: " +
                                names.take(MAX_LEFT_OUT_NAMES).joinToString() + if (more > 0) " and $more more" else "")
            } catch (t: Throwable) {
                LOGGER.error("failed to notify about configs left out of an export", t)
            }
        }

        private fun serializerFor(file: Path): FileSerializer<String>? {
            val name = file.fileName.toString()
            val dot = name.lastIndexOf('.')
            val extension = if (dot == -1) ".yml" else name.substring(dot)
            for (serializer in active().backend.serializers) {
                if (serializer.getExtensions().asList().contains(extension)) return serializer
            }
            return null
        }

        private fun saveProfileState(profile: String) {
            synchronized(ConfigManager::class.java) {
                if (activeProfile() == profile) activeLocked().saveAll()
            }
            for (listener in profileListeners) {
                try {
                    listener.onProfileSaving(profile)
                } catch (t: Throwable) {
                    throw IllegalStateException("Failed to save profile state: " + profile, t)
                }
            }
        }

        private fun notifyProfileDeleted(profile: String) {
            for (listener in profileListeners) {
                try {
                    listener.onProfileDeleted(profile)
                } catch (t: Throwable) {
                    LOGGER.error("Profile delete listener failed", t)
                }
            }
        }

        private fun notifyProfileCreated(profile: String) {
            for (listener in profileListeners) {
                try {
                    listener.onProfileCreated(profile)
                } catch (t: Throwable) {
                    LOGGER.error("Profile create listener failed", t)
                }
            }
        }

        private fun notifyProfileChanged(profile: String) {
            for (listener in profileListeners) {
                try {
                    listener.onProfileChanged(profile)
                } catch (t: Throwable) {
                    LOGGER.error("Profile change listener failed", t)
                }
            }
        }

        private fun notifyProfileRenamed(oldProfile: String, newProfile: String) {
            for (listener in profileListeners) {
                try {
                    listener.onProfileRenamed(oldProfile, newProfile)
                } catch (t: Throwable) {
                    LOGGER.error("Profile rename listener failed", t)
                }
            }
        }

        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun favoriteProfiles(): List<String> {
            synchronized(ConfigManager::class.java) {
                activeLocked()
                val favorites = profilesProp("favoriteProfiles").get()
                    ?: return Collections.emptyList()
                val out = ArrayList<String>()
                if (favorites is Array<*>) {
                    for (favorite in favorites) {
                        addFavoriteProfile(out, favorite)
                    }
                } else if (favorites is Iterable<*>) {
                    for (favorite in favorites) {
                        addFavoriteProfile(out, favorite)
                    }
                } else {
                    addFavoriteProfile(out, favorites)
                }
                return Collections.unmodifiableList(out)
            }
        }

        private fun addFavoriteProfile(out: MutableList<String>, favorite: Any?) {
            if (favorite != null) {
                try {
                    val normalized = normalizeProfileName(favorite.toString(), true)
                    if ((normalized.isEmpty() || Files.isDirectory(profilePath(normalized))) && !out.contains(normalized)) {
                        out.add(normalized)
                    }
                } catch (e: IllegalArgumentException) {
                    LOGGER.debug("Skipping invalid favorite profile {}", favorite, e)
                }
            }
        }

        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun isFavoriteProfile(profile: String): Boolean {
            synchronized(ConfigManager::class.java) {
                val normalizedProfile = normalizeProfileName(profile, true)
                return favoriteProfiles().contains(normalizedProfile)
            }
        }

        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun setFavoriteProfile(profile: String, favorite: Boolean) {
            synchronized(ConfigManager::class.java) {
                val normalizedProfile = normalizeProfileName(profile, true)
                require(!(favorite && normalizedProfile.isNotEmpty() && !Files.isDirectory(profilePath(normalizedProfile)))) { "Profile does not exist: " + normalizedProfile }
                val favorites = ArrayList<String>(favoriteProfiles())
                if (favorite) {
                    if (!favorites.contains(normalizedProfile)) favorites.add(normalizedProfile)
                } else {
                    favorites.remove(normalizedProfile)
                }
                favorites.sortWith(String.CASE_INSENSITIVE_ORDER)
                profilesProp("favoriteProfiles").setAs(favorites.toTypedArray())
                internal().saveInBackground("profiles.json")
            }
        }

        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun profileIcons(): Map<String, String> {
            synchronized(ConfigManager::class.java) {
                activeLocked()
                val icons = profilesProp("profileIcons").get()
                val out = LinkedHashMap<String, String>()
                if (icons is Array<*>) {
                    for (icon in icons) {
                        addProfileIcon(out, icon)
                    }
                } else if (icons is Iterable<*>) {
                    for (icon in icons) {
                        addProfileIcon(out, icon)
                    }
                } else {
                    addProfileIcon(out, icons)
                }
                return Collections.unmodifiableMap(out)
            }
        }

        private fun addProfileIcon(out: MutableMap<String, String>, entry: Any?) {
            if (entry == null) return
            val value = entry.toString()
            val separator = value.indexOf('=')
            if (separator <= 0 || separator == value.length - 1) return
            try {
                val profile = normalizeProfileName(value.substring(0, separator), false)
                val icon = normalizeProfileIcon(value.substring(separator + 1))
                if (Files.isDirectory(profilePath(profile))) {
                    out[profile] = icon
                }
            } catch (e: IllegalArgumentException) {
                LOGGER.debug("Skipping invalid profile icon entry {}", value, e)
            }
        }

        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun profileIcon(profile: String): String {
            synchronized(ConfigManager::class.java) {
                val normalizedProfile = normalizeProfileName(profile, true)
                if (normalizedProfile.isEmpty()) return DEFAULT_PROFILE_ICON
                return profileIcons().getOrDefault(normalizedProfile, DEFAULT_PROFILE_ICON)
            }
        }

        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun setProfileIcon(profile: String, icon: String?) {
            synchronized(ConfigManager::class.java) {
                val normalizedProfile = normalizeProfileName(profile, true)
                if (normalizedProfile.isEmpty()) return
                val normalizedIcon = normalizeProfileIcon(icon)
                require(normalizedIcon == DEFAULT_PROFILE_ICON || Files.isDirectory(profilePath(normalizedProfile))) { "Profile does not exist: " + normalizedProfile }
                val icons = LinkedHashMap<String, String>(profileIcons())
                if (normalizedIcon == DEFAULT_PROFILE_ICON) {
                    icons.remove(normalizedProfile)
                } else {
                    icons[normalizedProfile] = normalizedIcon
                }
                val entries = ArrayList<String>()
                icons.entries.stream()
                        .sorted(java.util.Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                        .forEach { entry -> entries.add(entry.key + "=" + entry.value) }
                profilesProp("profileIcons").setAs(entries.toTypedArray())
                internal().saveInBackground("profiles.json")
            }
        }

        @JvmStatic
        // locks the class like the other users of it, which @Synchronized would not do in here
        public fun profileSpecificControls(): Boolean {
            synchronized(ConfigManager::class.java) {
                activeLocked()
                val value = profilesProp("profileSpecificControls").get()
                return value != false
            }
        }

        @JvmStatic
        public fun setProfileSpecificControls(enabled: Boolean) {
            runProfileOperation { setProfileSpecificControls0(enabled) }
        }

        private fun setProfileSpecificControls0(enabled: Boolean) {
            val previous: Boolean
            synchronized(ConfigManager::class.java) {
                activeLocked()
                val property = profilesProp("profileSpecificControls")
                if (property.get() == enabled) return
                previous = property.get() != false
                property.setAs(enabled)
                if (!internal().save("profiles.json")) {
                    property.setAs(previous)
                    val failure = IllegalStateException(
                            "Failed to persist profile-specific controls preference"
                    )
                    if (!internal().save("profiles.json")) {
                        failure.addSuppressed(IllegalStateException(
                                "Failed to restore profile-specific controls preference after save failure"
                        ))
                    }
                    throw failure
                }
            }
            val attempted = ArrayList<ConfigManager.ProfileChangeListener>()
            for (listener in profileListeners) {
                attempted.add(listener)
                try {
                    listener.onProfileSpecificControlsChanged(enabled)
                } catch (t: Throwable) {
                    synchronized(ConfigManager::class.java) {
                        profilesProp("profileSpecificControls").setAs(previous)
                        if (!internal().save("profiles.json")) {
                            t.addSuppressed(IllegalStateException(
                                    "Failed to persist the rolled-back profile-specific controls preference"
                            ))
                        }
                    }
                    Collections.reverse(attempted)
                    for (notified in attempted) {
                        try {
                            notified.onProfileSpecificControlsChanged(previous)
                        } catch (rollbackFailure: Throwable) {
                            t.addSuppressed(rollbackFailure)
                        }
                    }
                    throw IllegalStateException("Failed to change profile-specific controls", t)
                }
            }
        }

        private fun runProfileOperation(operation: Runnable) {
            check(!PROFILE_LIFECYCLE_LOCK.isHeldByCurrentThread && PROFILE_LIFECYCLE_LOCK.tryLock()) { "Another profile operation is already in progress" }
            PROFILE_OPERATION_DEADLINE.set(System.nanoTime() + PROFILE_OPERATION_BUDGET_NANOS)
            try {
                CompatSnapshots.INSTANCE.flushWaiting()
                operation.run()
            } finally {
                PROFILE_OPERATION_DEADLINE.remove()
                PROFILE_LIFECYCLE_LOCK.unlock()
                for (listener in profileListeners) {
                    try {
                        listener.onProfileOperationFinished()
                    } catch (t: Throwable) {
                        LOGGER.error("Profile operation listener failed", t)
                    }
                }
            }
        }

        private fun waitBudgetNanos(fallbackNanos: Long): Long {
            val deadline = PROFILE_OPERATION_DEADLINE.get() ?: return fallbackNanos
            return Math.max(MINIMUM_WAIT_NANOS, deadline - System.nanoTime())
        }

        @ApiStatus.Internal
        @JvmStatic
        public fun dispatchAndWait(dispatcher: Consumer<Runnable>, action: Runnable, fallbackNanos: Long, what: String) {
            val complete = CompletableFuture<Void?>()
            try {
                dispatcher.accept {
                    try {
                        action.run()
                        complete.complete(null)
                    } catch (t: Throwable) {
                        complete.completeExceptionally(t)
                    }
                }
            } catch (t: Throwable) {
                complete.completeExceptionally(t)
            }
            try {
                complete.get(waitBudgetNanos(fallbackNanos), TimeUnit.NANOSECONDS)
            } catch (e: TimeoutException) {
                throw IllegalStateException("Timed out waiting for " + what, e)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IllegalStateException("Interrupted waiting for " + what, e)
            } catch (e: ExecutionException) {
                val cause = e.cause
                throw if (cause is RuntimeException || cause is Error) cause else IllegalStateException("$what failed", cause ?: e)
            }
        }

        private fun openProfileOnUiThread(profile: String, restoreDefaults: Boolean) {
            runLockedOnUiThread({ openProfile(profile, restoreDefaults) }, "the profile switch")
        }

        private fun runLockedOnUiThread(action: Runnable, what: String) {
            dispatchAndWait(profileSwitchDispatcher, {
                synchronized(ConfigManager::class.java) {
                    action.run()
                }
            }, PROFILE_OPERATION_BUDGET_NANOS, what)
        }

        private const val DEFAULT_PROFILE_ICON = "profiles"
        private const val MAX_LEFT_OUT_NAMES = 5
        private val CORRUPTED_BACKUP = Regex("\\.corrupt(ed)?(\\.\\d+)?$")
        // HUD files start with a random number
        private val HUD_NUMBER = Regex("^\\d+-")
        // written without a tree, and only hold versions and the ids of mods and HUDs
        private val STATE_FILES = setOf(
                ConfigMigrations.STORE_FILE, "disabled-mods",
                // VanillaHUD resets its HUDs without these, and older versions have them outside the folder
                "huds/vanillahud-state/vanillahud-migration", "huds/vanillahud-state/vanillahud-customized",
                "vanillahud-migration", "vanillahud-customized"
        )

        private fun rebindInitializedConfigs(restoreDefaults: Boolean) {
            if (initializedConfigs.isEmpty()) return
            val configs = ArrayList<Config>(initializedConfigs.values)
            for (config in configs) {
                try {
                    config.rebindToActiveProfile(restoreDefaults)
                } catch (ex: Throwable) {
                    LOGGER.error("Failed to rebind config {} onto active profile", config.id, ex)
                }
            }
        }

        private fun normalizeNewProfileName(profile: String): String {
            val normalized = normalizeProfileName(profile, false)
            require(normalized.indexOf('$') < 0) { "Profile names cannot contain '\$'" }
            // Windows silently drops trailing dots, so the stored name would no longer match its folder
            require(!normalized.endsWith(".")) { "Profile names cannot end with '.'" }
            return normalized
        }

        private fun normalizeProfileName(profile: String?, allowRoot: Boolean): String {
            val normalized = if (profile == null) "" else profile.trim { it <= ' ' }
            if (normalized.isEmpty()) {
                if (allowRoot) return ""
                throw IllegalArgumentException("Profile name cannot be empty")
            }
            require(normalized != "." && normalized != ".." && !normalized.contains("/") && !normalized.contains("\\")) { "Invalid profile name: " + profile }
            profilePath(normalized)
            return normalized
        }

        private fun normalizeProfileIcon(icon: String?): String {
            val normalized = if (icon == null) "" else icon.trim { it <= ' ' }
            if (normalized.isEmpty()) return DEFAULT_PROFILE_ICON
            require(normalized.indexOf('=') < 0) { "Invalid profile icon: " + icon }
            return normalized
        }

        private fun profilePath(profile: String): Path {
            val root = PROFILES_DIR.toAbsolutePath().normalize()
            val path = root.resolve(profile).normalize()
            require(path.startsWith(root) && path != root) { "Invalid profile name: " + profile }
            return path
        }

        @Throws(IOException::class)
        private fun copyDirectory(source: Path, target: Path) {
            if (!Files.exists(source)) return
            Files.walk(source).use { stream ->
                val iterator = stream.iterator()
                while (iterator.hasNext()) {
                    val from = iterator.next()
                    val to = target.resolve(source.relativize(from).toString())
                    if (Files.isDirectory(from)) {
                        Files.createDirectories(to)
                    } else if (Files.isRegularFile(from)) {
                        Files.createDirectories(to.parent)
                        try {
                            Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING)
                        } catch (ignored: NoSuchFileException) {
                            if (Files.exists(from)) throw ignored
                            // the active config folder can change underneath profile creation via file watchers
                        }
                    }
                }
            }
        }

        @Throws(IOException::class)
        private fun deleteDirectory(path: Path) {
            if (!Files.exists(path)) return
            Files.walk(path).use { stream ->
                val iterator = stream.sorted(Comparator.reverseOrder()).iterator()
                while (iterator.hasNext()) {
                    Files.deleteIfExists(iterator.next())
                }
            }
        }

        @JvmStatic
        public fun isFirstRun(): Boolean = isFirstRun

        /**
         * Returns a reference to the core config manager which is mounted onto the ./config directory
         *
         * internal use only
         */
        @ApiStatus.Internal
        @JvmStatic
        public fun core(): ConfigManager = core

        @ApiStatus.Internal
        @JvmStatic
        public fun collect(o: Any, id: String): Tree? {
            if (o is Tree) return o
            for (collector in collectors) {
                val t = collector.collect(o)
                if (t != null) {
                    t.setID(id)
                    return t
                }
            }
            LOGGER.error("No registered collector for object {}", o.javaClass.name)
            return null
        }

        /**
         * Register a collector that can be used to collect trees from objects
         *
         * These are shared between all config managers
         */
        @JvmStatic
        public fun registerCollector(collector: PropertyCollector) {
            collectors.add(collector)
        }

        private fun notifyTreeRegistered(tree: Tree?) {
            if (tree == null || tree.id == null || treeListeners.isEmpty()) return
            for (listener in treeListeners) {
                try {
                    listener.onTreeRegistered(tree)
                } catch (t: Throwable) {
                    LOGGER.error("Tree registration listener failed for {}", tree.id, t)
                }
            }
        }
    }
}
