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

package org.polyfrost.oneconfig.api.config.v1;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;
import org.polyfrost.oneconfig.api.config.v1.backend.Backend;
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend;
import org.polyfrost.oneconfig.api.config.v1.collect.PropertyCollector;
import org.polyfrost.oneconfig.api.config.v1.collect.impl.OneConfigCollector;
import org.polyfrost.oneconfig.api.config.v1.migrate.MigrationRunner;
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer;
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.OneConfigKeybindAdapter;
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.PolyColorAdapter;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer;
import org.polyfrost.oneconfig.api.notifications.v1.Notifications;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.polyfrost.oneconfig.api.config.v1.Tree.tree;

public final class ConfigManager {
    public static final Path PROFILES_DIR = Paths.get("profiles");
    static final Logger LOGGER = LogManager.getLogger("OneConfig/Config");
    private static final List<PropertyCollector> collectors = new ArrayList<>(1);
    private static final ConfigManager internal = new ConfigManager(Paths.get("oneconfig"), NightConfigSerializer.ALL);
    private static final ConfigManager core = new ConfigManager(Paths.get("config"), NightConfigSerializer.ALL);
    private static final ConfigManager backup = new ConfigManager(Paths.get("oneconfig", "backup"), NightConfigSerializer.ALL);
    private static ConfigManager active;
    private static boolean initialized = false;
    private static boolean isFirstRun = false;
    private static final Queue<Config> pendingInitialization = new ArrayDeque<>();
    private static final Map<String, Config> initializedConfigs = new LinkedHashMap<>();
    // backends a profile switch closed, kept as whatever took a tree out of one before the switch puts it back there
    private static final List<ConfigManager> retired = new ArrayList<>();
    private static final ReentrantLock PROFILE_LIFECYCLE_LOCK = new ReentrantLock();
    private static final long PROFILE_OPERATION_BUDGET_NANOS = TimeUnit.SECONDS.toNanos(30L);
    private static final long MINIMUM_WAIT_NANOS = TimeUnit.MILLISECONDS.toNanos(500L);
    private static final ThreadLocal<Long> PROFILE_OPERATION_DEADLINE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> REBINDING_PROFILES = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static volatile Consumer<Runnable> profileSwitchDispatcher = Runnable::run;
    private static final CopyOnWriteArrayList<ProfileChangeListener> profileListeners = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<TreeRegistrationListener> treeListeners = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<ConfigSubmissionListener> submissionListeners = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<ProfileArchiveContributor> archiveContributors = new CopyOnWriteArrayList<>();

    public static final String PROFILE_LOCAL_METADATA = "profileLocal";

    public interface ProfileChangeListener {
        void onProfileChanged(String newProfile);

        default void onProfileSaving(String profile) {
        }

        /**
         * Called on the UI thread right before the configs are rebound from {@code profile}, which a rename
         * also does
         * <br>
         * Unlike {@link #onProfileSaving} this also runs when the profile is left without being saved
         */
        default void onProfileUnloading(String profile) {
        }

        default void onProfileOperationFinished() {
        }

        default void onProfileCreated(String profile) {
        }

        default void onProfileRenamed(String oldProfile, String newProfile) {
        }

        default void onProfileDeleted(String profile) {
        }

        default void onProfileSpecificControlsChanged(boolean enabled) {
        }
    }

    public interface TreeRegistrationListener {
        void onTreeRegistered(@NotNull Tree tree);
    }

    /**
     * Called from the {@link Config} base constructor, so only fields set there such as {@link Config#id} can be read
     */
    @ApiStatus.Internal
    public interface ConfigSubmissionListener {
        void onConfigSubmitted(@NotNull Config config);
    }

    @ApiStatus.Internal
    public interface ProfileArchiveContributor {
        @NotNull
        String entryName();

        @Nullable
        byte[] contribute(@NotNull String profile, @NotNull Path profileDir);
    }

    public static void addProfileChangeListener(ProfileChangeListener listener) {
        profileListeners.add(listener);
    }

    @ApiStatus.Internal
    public static void addTreeRegistrationListener(TreeRegistrationListener listener) {
        treeListeners.add(listener);
    }

    @ApiStatus.Internal
    public static void addConfigSubmissionListener(ConfigSubmissionListener listener) {
        submissionListeners.add(listener);
    }

    @ApiStatus.Internal
    public static void addProfileArchiveContributor(ProfileArchiveContributor contributor) {
        archiveContributors.add(contributor);
    }

    public static void removeProfileChangeListener(ProfileChangeListener listener) {
        profileListeners.remove(listener);
    }

    public static Path profileDir(String profile) {
        profile = normalizeProfileName(profile, true);
        return profile.isEmpty() ? Paths.get("config") : PROFILES_DIR.resolve(profile);
    }

    static {
        ObjectSerializer.INSTANCE.registerTypeAdapter(new PolyColorAdapter());
        ObjectSerializer.INSTANCE.registerTypeAdapter(new OneConfigKeybindAdapter());
        registerCollector(new OneConfigCollector());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            ConfigManager current = active;
            if (current != null) current.onClose();
        }, "OneConfig Config Save"));
    }

    final FileBackend backend;
    private volatile boolean shutdown = false;

    // every NightConfig serializer writes strings
    @SuppressWarnings("unchecked")
    private ConfigManager(Path onto, FileSerializer<?>... serializers) {
        backend = new FileBackend(onto, (FileSerializer<String>[]) serializers);
    }

    /**
     * Returns a reference to the internal config manager which is mounted onto the ./OneConfig directory
     */
    public static ConfigManager internal() {
        return internal;
    }

    /**
     * Returns a reference to config manager which contains the backup configs and is mounted onto the ./OneConfig/backup directory
     * <br>
     * <b>internal use only</b>
     * <br>used for the restore to default buttons
     */
    @ApiStatus.Internal
    public static ConfigManager backup() {
        return backup;
    }

    /**
     * Returns a reference to the active config manager which is mounted to the current active profile
     */
    public static synchronized ConfigManager active() {
        return activeLocked();
    }

    private static ConfigManager activeLocked() {
        if (active != null) return active;
        initProfiles();
        return active;
    }

    @ApiStatus.Internal
    public static void initialize() {
        if (initialized) {
            LOGGER.error("Config already initialized!");
            return;
        }
        initialized = true;
        long t1 = System.nanoTime();
        LOGGER.info("Initializing {} configs...", pendingInitialization.size());
        while (!pendingInitialization.isEmpty()) {
            Config config = pendingInitialization.poll();
            if (config == null) continue;
            try {
                config.runInitialize(true);
            } catch (Throwable t) {
                failedInitialization.add(config.id);
                Tree half = config.tree;
                config.tree = null;
                if (half != null && half.getID() != null) {
                    try {
                        active().unregister(half.getID());
                    } catch (Throwable u) {
                        LOGGER.warn("failed to unregister the half-built tree for config {}", config.id, u);
                    }
                }
                LOGGER.error("failed to initialize config {}, skipping it", config.id, t);
            }
        }
        LOGGER.info("Initialized configs in {}ms", (System.nanoTime() - t1) / 1_000_000.0);
    }

    private static final Set<String> failedInitialization = ConcurrentHashMap.newKeySet();

    static boolean didInitializationFail(Config config) {
        return failedInitialization.contains(config.id);
    }

    /**
     * Makes configs created from now on wait for the next {@link #initialize()} again, for mods that start after
     * the game did
     */
    @ApiStatus.Internal
    public static void reopenInitialization() {
        initialized = false;
    }

    @ApiStatus.Internal
    public static void submitForInitialization(Config config) {
        // never initialize synchronously here because this runs from the Config base constructor
        // before subclass field initializers have run so collect() would read uninitialized fields
        if (!initialized) {
            pendingInitialization.add(config);
        }
        for (ConfigSubmissionListener listener : submissionListeners) {
            try {
                listener.onConfigSubmitted(config);
            } catch (Throwable t) {
                LOGGER.error("config submission listener failed for {}", config.id, t);
            }
        }
    }

    static synchronized void markInitialized(Config config) {
        initializedConfigs.put(config.id, config);
    }

    @ApiStatus.Internal
    public static void setProfileSwitchDispatcher(Consumer<Runnable> dispatcher) {
        profileSwitchDispatcher = dispatcher == null ? Runnable::run : dispatcher;
    }

    @ApiStatus.Internal
    public static boolean isRebindingProfiles() {
        return REBINDING_PROFILES.get();
    }

    static void removePendingInitialization(Config config) {
        pendingInitialization.remove(config);
    }

    /**
     * Stops a config that is waiting for {@link #initialize()} from being initialized, such as one whose constructor threw
     */
    @ApiStatus.Internal
    public static void cancelInitialization(Config config) {
        removePendingInitialization(config);
    }

    /**
     * The configs created so far that are still waiting for {@link #initialize()}
     */
    @ApiStatus.Internal
    public static List<Config> pendingConfigs() {
        return new ArrayList<>(pendingInitialization);
    }

    static boolean isPendingInitialization(Config config) {
        return pendingInitialization.contains(config);
    }

    static void reportResetOptions(Config config, List<String> options) {
        Tree tree = config.getTree();
        if (tree == null || tree.getID() == null) return;
        String id = tree.getID();
        ConfigManager mgr = active();
        try {
            Path file = mgr.getFolder().resolve(id);
            Path backup = mgr.getFolder().resolve(id + ".corrupted");
            if (Files.exists(backup)) {
                LOGGER.warn("keeping existing backup {}.corrupted of problematic config {}", id, id);
            } else if (Files.exists(file)) {
                Files.copy(file, backup);
                LOGGER.warn("backed up problematic config {} to {}.corrupted", id, id);
            }
        } catch (IOException e) {
            LOGGER.error("failed to back up problematic config {}", id, e);
        }
        // persist the reset values so the incompatible entries are scrubbed from the file
        mgr.save(id);
        LOGGER.warn("reset {} incompatible option(s) in config {}: {}", options.size(), id, options);
        notifyResetOptions(config, options);
    }

    private static void notifyResetOptions(Config config, List<String> options) {
        try {
            String name = config.title != null ? config.title : config.id;
            String message = options.size() == 1
                    ? "The option '" + options.get(0) + "' could not be loaded and was reset to its default. A backup was saved as " + config.getTree().getID() + ".corrupted."
                    : options.size() + " options could not be loaded and were reset to their defaults (" + String.join(", ", options) + "). A backup was saved as " + config.getTree().getID() + ".corrupted.";
            Notifications.error(name + ": options reset", message);
        } catch (Throwable t) {
            LOGGER.error("failed to notify about reset options for config {}", config.id, t);
        }
    }

    private static final AtomicBoolean writeFailureNotified = new AtomicBoolean();

    static void notifyWriteFailed(Config config, @Nullable Throwable cause) {
        if (cause == null) {
            LOGGER.error("config {} reported an unsuccessful save with no underlying error", config.id);
            return;
        }
        if (!writeFailureNotified.compareAndSet(false, true)) return;
        try {
            String name = config.title != null ? config.title : config.id;
            Throwable root = cause.getCause() != null ? cause.getCause() : cause;
            String reason = root.getMessage();
            String tail = reason != null
                    ? " (" + reason + ")."
                    : ". This is usually a full disk or a config folder OneConfig cannot write to.";
            Notifications.error(name + ": could not save config",
                    "OneConfig could not save this config" + tail
                            + " Your settings still work this session but will not be kept;"
                            + " the log has the exact cause.");
        } catch (Throwable t) {
            LOGGER.error("failed to notify about the write failure for config {}", config.id, t);
        }
    }

    private static void initProfiles() {
        addProfileChangeListener(CompatSnapshots.INSTANCE);
        // persisted key, keep its name
        Property<String[]> ownedProfileSubdirs = Properties.simple(
                "ownedProfileSubdirs", "Owned Profile Entries",
                "Top-level profile files and directories known to OneConfig.", new String[0], String[].class
        );
        ownedProfileSubdirs.addMetadata("hidden", true);
        Backend.RegistrationResult result = internal().register(
                tree("profiles.json").put(
                        Properties.simple("activeProfile", "Active Profile", "The profile which is currently open.", ""),
                        Properties.simple("favoriteProfiles", "Favorite Profiles", "Profiles marked as favorites.", new String[0], String[].class),
                        Properties.simple("profileIcons", "Profile Icons", "Icon names assigned to profiles.", new String[0], String[].class),
                        Properties.simple("profileSpecificControls", "Profile-specific Controls", "Whether Minecraft controls are stored per profile.", true),
                        ownedProfileSubdirs
                )
        );
        if (result.state == Backend.RegistrationResult.NEW) {
            isFirstRun = true;
            LOGGER.info("Welcome to OneConfig!");
        }
        if (result.get().getProp("favoriteProfiles") == null) {
            result.get().put(Properties.simple("favoriteProfiles", "Favorite Profiles", "Profiles marked as favorites.", new String[0], String[].class));
            internal().save("profiles.json");
        }
        if (result.get().getProp("profileIcons") == null) {
            result.get().put(Properties.simple("profileIcons", "Profile Icons", "Icon names assigned to profiles.", new String[0], String[].class));
            internal().save("profiles.json");
        }
        if (result.get().getProp("profileSpecificControls") == null) {
            result.get().put(Properties.simple("profileSpecificControls", "Profile-specific Controls", "Whether Minecraft controls are stored per profile.", true));
            internal().save("profiles.json");
        }
        if (result.get().getProp("ownedProfileSubdirs") == null) {
            Property<String[]> property = Properties.simple(
                    "ownedProfileSubdirs", "Owned Profile Entries",
                    "Top-level profile files and directories known to OneConfig.", new String[0], String[].class
            );
            property.addMetadata("hidden", true);
            result.get().put(property);
            internal().save("profiles.json");
        }
        String activeProfile = result.get().getProp("activeProfile").getAs();
        try {
            activeProfile = normalizeProfileName(activeProfile, true);
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Active profile {} is invalid, falling back to root", activeProfile);
            activeProfile = "";
        }
        if (activeProfile != null && !activeProfile.isEmpty() && !Files.isDirectory(profilePath(activeProfile))) {
            LOGGER.warn("Active profile {} does not exist, falling back to root", activeProfile);
            activeProfile = "";
        }
        openProfile(activeProfile, false);
    }

    public static void openProfile(String profile) {
        runProfileOperation(() -> openProfile0(profile));
    }

    private static void openProfile0(String profile) {
        openProfile0(profile, null);
    }

    private static void openProfile0(String profile, @Nullable String alreadySavedProfile) {
        profile = normalizeProfileName(profile, true);
        String previousProfile;
        synchronized (ConfigManager.class) {
            if (!profile.isEmpty() && !Files.isDirectory(profilePath(profile))) {
                throw new IllegalArgumentException("Profile does not exist: " + profile);
            }
            previousProfile = activeProfile();
        }
        // Profile listeners own state which is not part of the config backend (for example,
        // Minecraft controls). Save it while the outgoing profile is still the committed owner.
        if (!previousProfile.equals(alreadySavedProfile)) saveProfileState(previousProfile);
        openProfileOnUiThread(profile, false);
        notifyProfileChanged(profile);
    }

    private static void openProfile(String profile, boolean restoreDefaults) {
        profile = normalizeProfileName(profile, true);
        if (!profile.isEmpty() && !Files.isDirectory(profilePath(profile))) {
            throw new IllegalArgumentException("Profile does not exist: " + profile);
        }
        List<Tree> externalTrees = new ArrayList<>();
        if (active != null) {
            String outgoing = activeProfile();
            for (ProfileChangeListener listener : profileListeners) {
                try {
                    listener.onProfileUnloading(outgoing);
                } catch (Throwable t) {
                    LOGGER.error("Profile unload listener failed", t);
                }
            }
            for (Tree t : active.trees()) {
                String id = t.getID();
                if (id == null || initializedConfigs.containsKey(id)) continue;
                if (Boolean.TRUE.equals(t.getMetadata(PROFILE_LOCAL_METADATA))) continue;
                externalTrees.add(t);
            }
            active.close();
            // emptied so that a tree put back later stands out, see rebindDetached()
            for (Tree t : new ArrayList<>(active.trees())) {
                if (t.getID() != null) active.unregister(t.getID());
            }
            retired.add(active);
        }
        internal().get("profiles.json").getProp("activeProfile").setAs(profile);
        internal().save("profiles.json");
        @SuppressWarnings({"rawtypes", "unchecked"}) // arrays of a generic type can't be created any other way
        FileSerializer<String>[] serializers = core.backend.getSerializers().toArray(new FileSerializer[0]);
        if (profile.isEmpty()) {
            LOGGER.info("opened config manager onto root (no profile)");
            active = new ConfigManager(Paths.get("config"), serializers).withWatcher();
        } else {
            LOGGER.info("opening profile {}", profile);
            active = new ConfigManager(PROFILES_DIR.resolve(profile), serializers).withWatcher();
        }
        MigrationRunner.profileOpened(active.getFolder());
        boolean wasRebinding = REBINDING_PROFILES.get();
        REBINDING_PROFILES.set(Boolean.TRUE);
        try {
            rebindInitializedConfigs(restoreDefaults);
            for (Tree t : externalTrees) {
                try {
                    if (restoreDefaults
                            && !Boolean.TRUE.equals(t.getMetadata(CompatSnapshots.SNAPSHOT_METADATA))
                            && !Boolean.TRUE.equals(t.getMetadata(Backend.UI_ONLY_METADATA))) {
                        Config.restoreCapturedDefaults(t);
                    }
                    active.register(t);
                } catch (Throwable ex) {
                    LOGGER.error("Failed to rebind external tree {} onto profile {}", t.getID(), profile, ex);
                }
            }
        } finally {
            if (wasRebinding) REBINDING_PROFILES.set(Boolean.TRUE);
            else REBINDING_PROFILES.remove();
        }
    }

    /**
     * Binds what is registered but not on the active profile to it: configs whose tree is not in the active backend,
     * and trees put back into a backend that a profile switch has closed. Hotwire returns a mod's objects to where it
     * took them from when the mod went off, which is no longer where they belong if the profile changed since.
     * <br>
     * Each is loaded from the active profile, or reset to its defaults when the profile has nothing stored for it
     */
    @ApiStatus.Internal
    public static synchronized void rebindDetached() {
        ConfigManager mgr = activeLocked();
        boolean wasRebinding = REBINDING_PROFILES.get();
        REBINDING_PROFILES.set(Boolean.TRUE);
        try {
            for (Config config : new ArrayList<>(initializedConfigs.values())) {
                // one whose setup failed has no tree, and one that builds its tree only once would merge it into
                // itself by registering it again, which clears it
                if (config.tree == null || mgr.tracks(config.tree)) continue;
                try {
                    // its file goes by the tree's spelling of the id
                    config.rebindToActiveProfile(!Files.exists(mgr.getFolder().resolve(config.tree.getID())));
                } catch (Throwable t) {
                    LOGGER.error("Failed to rebind config {} onto the active profile", config.id, t);
                }
            }
            for (ConfigManager closed : retired) {
                for (Tree tree : new ArrayList<>(closed.trees())) {
                    closed.unregister(tree.getID());
                    try {
                        mgr.adopt(tree);
                    } catch (Throwable t) {
                        LOGGER.error("Failed to rebind tree {} onto the active profile", tree.getID(), t);
                    }
                }
            }
        } finally {
            if (wasRebinding) REBINDING_PROFILES.set(Boolean.TRUE);
            else REBINDING_PROFILES.remove();
        }
    }

    // trees are compared by identity to spot a replaced one
    @SuppressWarnings("ReferenceEquality")
    private boolean tracks(@Nullable Tree tree) {
        return tree != null && tree.getID() != null && backend.exists(tree.getID()) && backend.get(tree.getID()) == tree;
    }

    private void adopt(Tree tree) {
        String id = tree.getID();
        // configs build their tree anew and HUDs are loaded from their files, so only what nothing else brings back
        if (initializedConfigs.containsKey(id) || Boolean.TRUE.equals(tree.getMetadata(PROFILE_LOCAL_METADATA))) return;
        // left alone if something registered it anew in the meantime, as registering over that would clear the tree
        if (backend.exists(id) && !Boolean.TRUE.equals(backend.get(id).getMetadata(Backend.UI_PLACEHOLDER_METADATA))) return;
        boolean snapshot = Boolean.TRUE.equals(tree.getMetadata(CompatSnapshots.SNAPSHOT_METADATA));
        // one that its mod saves itself has no file on any profile, so a missing one says nothing about it
        boolean stored = !snapshot && !Boolean.TRUE.equals(tree.getMetadata(Backend.UI_ONLY_METADATA)) && tree.getMetadata("custom_save") == null;
        if (stored && !Files.exists(getFolder().resolve(id))) Config.restoreCapturedDefaults(tree);
        register(tree);
        if (snapshot) CompatSnapshots.INSTANCE.applyOrReset(tree);
    }

    public static synchronized String activeProfile() {
        activeLocked();
        String profile = internal().get("profiles.json").getProp("activeProfile").getAs();
        return profile == null ? "" : profile;
    }

    public static synchronized List<String> profiles() {
        activeLocked();
        ArrayList<String> out = new ArrayList<>();
        out.add("");
        try {
            Files.createDirectories(PROFILES_DIR);
            importDroppedProfiles();
            try (Stream<Path> stream = Files.list(PROFILES_DIR)) {
                stream.filter(Files::isDirectory)
                        .map(path -> path.getFileName().toString())
                        // names that don't survive normalization would make every operation act on a different profile
                        .filter(fileName -> !fileName.startsWith(".") && fileName.equals(fileName.trim()))
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .forEach(out::add);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to list profiles", e);
        }
        return Collections.unmodifiableList(out);
    }

    private static void importDroppedProfiles() throws IOException {
        List<Path> archives = new ArrayList<>();
        try (Stream<Path> stream = Files.list(PROFILES_DIR)) {
            stream.filter(path -> Files.isRegularFile(path) && path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip"))
                    .forEach(archives::add);
        }
        for (Path archive : archives) importDroppedProfile(archive);
    }

    private static void importDroppedProfile(Path archive) {
        String fileName = archive.getFileName().toString();
        String name;
        Path target;
        try {
            name = normalizeNewProfileName(fileName.substring(0, fileName.length() - ".zip".length()));
            target = profilePath(name);
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Ignoring profile archive with an invalid name: {}", fileName);
            return;
        }
        if (Files.exists(target)) {
            LOGGER.warn("Not importing {}: a profile named {} already exists", fileName, name);
            return;
        }
        Path staging = null;
        try {
            staging = Files.createTempDirectory(PROFILES_DIR, ".oneconfig-import-");
            unzip(archive, staging);
            Files.move(unwrapArchiveFolder(staging, name), target);
            Files.deleteIfExists(archive);
            LOGGER.info("Imported profile {} from {}", name, fileName);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to import profile archive: " + fileName, e);
        } finally {
            if (staging != null) {
                try {
                    deleteDirectory(staging);
                } catch (IOException e) {
                    LOGGER.warn("Failed to clean up after importing {}", fileName, e);
                }
            }
        }
    }

    private static void unzip(Path archive, Path destination) throws IOException {
        Path root = destination.toAbsolutePath().normalize();
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.getName().startsWith("__MACOSX/")) continue;
                Path out = root.resolve(entry.getName()).normalize();
                if (!out.startsWith(root)) throw new IOException("Archive entry escapes the profile: " + entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                    continue;
                }
                Files.createDirectories(out.getParent());
                try (InputStream in = zip.getInputStream(entry)) {
                    Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static Path unwrapArchiveFolder(Path staging, String name) throws IOException {
        List<Path> children = new ArrayList<>();
        try (Stream<Path> stream = Files.list(staging)) {
            stream.forEach(children::add);
        }
        if (children.size() != 1) return staging;
        Path only = children.get(0);
        return Files.isDirectory(only) && only.getFileName().toString().equals(name) ? only : staging;
    }

    public static void createProfile(String profile) {
        runProfileOperation(() -> createProfile0(profile));
    }

    private static void createProfile0(String profile) {
        String name = normalizeNewProfileName(profile);
        Path path = profilePath(name);
        String previousProfile;
        synchronized (ConfigManager.class) {
            if (Files.exists(path)) throw new IllegalArgumentException("Profile already exists: " + name);
            previousProfile = activeProfile();
        }
        saveProfileState(previousProfile);
        try {
            Files.createDirectories(PROFILES_DIR);
            Files.createDirectory(path);
        } catch (FileAlreadyExistsException e) {
            throw new IllegalArgumentException("Profile already exists: " + name, e);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to create profile: " + name, e);
        }
        try {
            openProfileOnUiThread(name, true);
        } catch (Throwable failure) {
            try {
                if (!activeProfile().equals(previousProfile)) openProfileOnUiThread(previousProfile, false);
            } catch (Throwable restoreFailure) {
                failure.addSuppressed(restoreFailure);
            }
            try {
                deleteDirectory(path);
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
        notifyProfileCreated(name);
        synchronized (ConfigManager.class) {
            activeLocked().saveAll();
        }
        notifyProfileChanged(name);
    }

    public static void cloneProfile(String profile, String newProfile) {
        runProfileOperation(() -> cloneProfile0(profile, newProfile));
    }

    private static void cloneProfile0(String profile, String newProfile) {
        profile = normalizeProfileName(profile, true);
        String name = normalizeNewProfileName(newProfile);
        Path source = profileDir(profile);
        Path target = profilePath(name);
        Set<String> ownedEntries;
        String currentProfile;
        synchronized (ConfigManager.class) {
            if (!profile.isEmpty() && !Files.isDirectory(source)) {
                throw new IllegalArgumentException("Profile does not exist: " + profile);
            }
            if (Files.exists(target)) throw new IllegalArgumentException("Profile already exists: " + name);
            ownedEntries = profile.isEmpty() ? ownedProfileEntries() : Collections.emptySet();
            currentProfile = activeProfile();
        }
        saveProfileState(profile);
        if (!profile.equals(currentProfile)) saveProfileState(currentProfile);
        try {
            Files.createDirectories(PROFILES_DIR);
            Files.createDirectory(target);
        } catch (FileAlreadyExistsException e) {
            throw new IllegalArgumentException("Profile already exists: " + name, e);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to create cloned profile: " + name, e);
        }
        try {
            if (profile.isEmpty()) {
                copyProfileFiles(source, target, ownedEntries);
            } else {
                copyDirectory(source, target);
            }
        } catch (IOException e) {
            try {
                deleteDirectory(target);
            } catch (IOException cleanupError) {
                e.addSuppressed(cleanupError);
            }
            throw new IllegalStateException("Failed to clone profile: " + profile, e);
        }
        String icon = profileIcon(profile);
        if (!icon.equals(defaultProfileIcon())) setProfileIcon(name, icon);
        openProfile0(name, currentProfile);
    }

    // the Default profile is the shared config folder, so only these top-level entries are OneConfig's
    private static Set<String> ownedProfileEntries() {
        activeLocked();
        Set<String> entries = new HashSet<>();
        // HUD files belong to OneConfig even when their providing mod is not present in this run,
        // so they must not disappear from a clone or export of the Default profile.
        entries.add("huds");
        entries.addAll(CompatSnapshotStore.FILE_NAMES);
        Property<?> property = internal().get("profiles.json").getProp("ownedProfileSubdirs");
        if (property != null) addOwnedProfileEntries(entries, property.get());
        return entries;
    }

    private static void rememberProfileEntry(@Nullable String id) {
        String entry = profileEntry(id);
        if (entry == null) return;
        synchronized (ConfigManager.class) {
            Property<?> property = internal().get("profiles.json").getProp("ownedProfileSubdirs");
            if (property == null) return;
            Set<String> entries = new HashSet<>();
            addOwnedProfileEntries(entries, property.get());
            if (!entries.add(entry)) return;
            ArrayList<String> sorted = new ArrayList<>(entries);
            sorted.sort(String.CASE_INSENSITIVE_ORDER);
            property.setAs(sorted.toArray(new String[0]));
            internal().save("profiles.json");
        }
    }

    private static void addOwnedProfileEntries(Set<String> out, @Nullable Object value) {
        if (value instanceof Object[] array) {
            for (Object entry : array) addOwnedProfileEntry(out, entry);
        } else if (value instanceof Iterable<?> iterable) {
            for (Object entry : iterable) addOwnedProfileEntry(out, entry);
        } else {
            addOwnedProfileEntry(out, value);
        }
    }

    private static void addOwnedProfileEntry(Set<String> out, @Nullable Object value) {
        if (value == null) return;
        String entry = value.toString();
        if (isSafeProfileEntry(entry)) out.add(entry);
    }

    private static @Nullable String profileEntry(@Nullable String id) {
        if (id == null) return null;
        int slash = id.indexOf('/');
        int backslash = id.indexOf('\\');
        int separator = slash < 0 ? backslash : backslash < 0 ? slash : Math.min(slash, backslash);
        if (separator == 0) return null;
        String entry = separator < 0 ? id : id.substring(0, separator);
        return isSafeProfileEntry(entry) ? entry : null;
    }

    private static boolean isSafeProfileEntry(String entry) {
        return !entry.isEmpty()
                && !entry.equals(".")
                && !entry.equals("..")
                && entry.indexOf('/') < 0
                && entry.indexOf('\\') < 0;
    }

    private static void copyProfileFiles(Path source, Path target, Set<String> ownedEntries) throws IOException {
        if (!Files.exists(source)) return;
        Files.createDirectories(target);
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(source)) {
            for (Path entry : stream) {
                String name = entry.getFileName().toString();
                if (!ownedEntries.contains(name)) continue;
                if (Files.isDirectory(entry)) {
                    copyDirectory(entry, target.resolve(name));
                } else if (Files.isRegularFile(entry)) {
                    copyFileSafely(entry, target.resolve(name));
                }
            }
        }
    }

    private static void copyFileSafely(Path from, Path to) throws IOException {
        Files.createDirectories(to.getParent());
        try {
            Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
        } catch (NoSuchFileException ignored) {
            if (Files.exists(from)) throw ignored;
        }
    }

    public static void renameProfile(String profile, String newProfile) {
        runProfileOperation(() -> renameProfile0(profile, newProfile));
    }

    private static void renameProfile0(String profile, String newProfile) {
        profile = normalizeProfileName(profile, false);
        newProfile = normalizeNewProfileName(newProfile);
        if (profile.equals(newProfile)) return;
        Path oldPath = profilePath(profile);
        Path newPath = profilePath(newProfile);
        synchronized (ConfigManager.class) {
            if (!Files.isDirectory(oldPath)) throw new IllegalArgumentException("Profile does not exist: " + profile);
            if (isTaken(newPath, oldPath)) throw new IllegalArgumentException("Profile already exists: " + newProfile);
        }
        saveProfileState(profile);
        boolean activeProfile = activeProfile().equals(profile);
        String from = profile, to = newProfile;
        runLockedOnUiThread(() -> moveProfile(from, to, oldPath, newPath, activeProfile), "the profile rename");
        notifyProfileRenamed(profile, newProfile);
        if (activeProfile) notifyProfileChanged(newProfile);
    }

    private static void moveProfile(String profile, String newProfile, Path oldPath, Path newPath, boolean activeProfile) {
        if (!Files.isDirectory(oldPath)) throw new IllegalArgumentException("Profile does not exist: " + profile);
        if (isTaken(newPath, oldPath)) throw new IllegalArgumentException("Profile already exists: " + newProfile);
        boolean favorite = isFavoriteProfile(profile);
        String icon = profileIcon(profile);
        if (activeProfile) active.saveAll();
        try {
            if (Files.exists(newPath)) {
                // moving directly is a no-op for a case-only rename on a case-insensitive filesystem
                Path staging = oldPath.resolveSibling(".oneconfig-rename-" + newProfile);
                Files.move(oldPath, staging);
                try {
                    Files.move(staging, newPath);
                } catch (IOException e) {
                    try {
                        Files.move(staging, oldPath);
                    } catch (IOException rollbackFailure) {
                        e.addSuppressed(rollbackFailure);
                    }
                    throw e;
                }
            } else {
                Files.move(oldPath, newPath);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to rename profile: " + profile, e);
        }
        if (favorite) {
            setFavoriteProfile(profile, false);
            setFavoriteProfile(newProfile, true);
        }
        setProfileIcon(profile, null);
        if (!icon.equals(defaultProfileIcon())) {
            setProfileIcon(newProfile, icon);
        }
        if (activeProfile) {
            openProfile(newProfile, false);
        }
    }

    // a case-only rename on a case-insensitive filesystem finds the profile itself at the new path
    private static boolean isTaken(Path newPath, Path oldPath) {
        try {
            return Files.exists(newPath) && !Files.isSameFile(newPath, oldPath);
        } catch (IOException e) {
            return true;
        }
    }

    public static void deleteProfile(String profile) {
        runProfileOperation(() -> deleteProfile0(profile));
    }

    private static void deleteProfile0(String profile) {
        profile = normalizeProfileName(profile, false);
        synchronized (ConfigManager.class) {
            if (!Files.isDirectory(profilePath(profile))) {
                throw new IllegalArgumentException("Profile does not exist: " + profile);
            }
        }
        boolean switchedToRoot = activeProfile().equals(profile);
        if (switchedToRoot) openProfileOnUiThread("", false);
        IllegalStateException failure = null;
        synchronized (ConfigManager.class) {
            try {
                deleteDirectory(profilePath(profile));
                setProfileIcon(profile, null);
                setFavoriteProfile(profile, false);
            } catch (IOException e) {
                failure = new IllegalStateException("Failed to delete profile: " + profile, e);
            }
        }
        if (failure != null) {
            if (switchedToRoot) notifyProfileChanged("");
            throw failure;
        }
        notifyProfileDeleted(profile);
        if (switchedToRoot) notifyProfileChanged("");
    }

    public static void exportProfile(String profile, Path destination) {
        runProfileOperation(() -> exportProfile0(profile, destination));
    }

    private static void exportProfile0(String profile, Path destination) {
        profile = normalizeProfileName(profile, true);
        Objects.requireNonNull(destination, "destination");
        Path source = profileDir(profile).toAbsolutePath().normalize();
        Path target = destination.toAbsolutePath().normalize();
        if (target.getParent() == null) {
            throw new IllegalArgumentException("Export destination must be a file path");
        }
        Set<String> ownedEntries;
        synchronized (ConfigManager.class) {
            if (!profile.isEmpty() && !Files.isDirectory(source)) {
                throw new IllegalArgumentException("Profile does not exist: " + profile);
            }
            if (target.startsWith(source)) {
                throw new IllegalArgumentException("Export destination cannot be inside the profile");
            }
            ownedEntries = profile.isEmpty() ? ownedProfileEntries() : Collections.emptySet();
        }
        saveProfileState(profile);
        Map<String, Tree> secureTrees = secureTrees();
        Path temporary = null;
        try {
            Path parent = target.getParent();
            Files.createDirectories(parent);
            Path realSource = source.toRealPath();
            Path realParent = parent.toRealPath();
            if (realParent.startsWith(realSource)) {
                throw new IllegalArgumentException("Export destination cannot be inside the profile");
            }
            // zips there are auto-imported and deleted by profiles()
            if (Files.isDirectory(PROFILES_DIR) && realParent.equals(PROFILES_DIR.toRealPath())) {
                throw new IllegalArgumentException("Export destination cannot be the profiles folder");
            }
            temporary = Files.createTempFile(parent, "oneconfig-profile-", ".zip.tmp");
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(temporary))) {
                if (profile.isEmpty()) {
                    if (Files.exists(source)) {
                        try (DirectoryStream<Path> stream = Files.newDirectoryStream(source)) {
                            for (Path entry : stream) {
                                if (!ownedEntries.contains(entry.getFileName().toString())) continue;
                                if (Files.isDirectory(entry)) {
                                    zipDirectory(entry, source, zip, secureTrees);
                                } else if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                                    zipFile(entry, source, zip, secureTrees);
                                }
                            }
                        }
                    }
                } else {
                    zipDirectory(source, source, zip, secureTrees);
                }
                writeArchiveContributions(profile, source, zip);
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            temporary = null;
        } catch (IOException e) {
            try {
                if (temporary != null) Files.deleteIfExists(temporary);
            } catch (IOException cleanupError) {
                e.addSuppressed(cleanupError);
            }
            throw new IllegalStateException("Failed to export profile: " + profile, e);
        }
    }

    private static void writeArchiveContributions(String profile, Path source, ZipOutputStream zip) throws IOException {
        for (ProfileArchiveContributor contributor : archiveContributors) {
            String name = contributor.entryName();
            Path existing = source.resolve(name);
            byte[] data;
            try {
                data = contributor.contribute(profile, source);
            } catch (RuntimeException e) {
                LOGGER.warn("Failed to add {} to the export of profile {}", name, profile, e);
                data = null;
            }
            if (data == null && Files.isRegularFile(existing, LinkOption.NOFOLLOW_LINKS)) data = Files.readAllBytes(existing);
            if (data == null) continue;
            zip.putNextEntry(new ZipEntry(name));
            zip.write(data);
            zip.closeEntry();
        }
    }

    private static void zipDirectory(Path directory, Path root, ZipOutputStream zip, Map<String, Tree> secureTrees) throws IOException {
        if (!Files.exists(directory)) return;
        try (Stream<Path> stream = Files.walk(directory)) {
            Iterator<Path> iterator = stream.iterator();
            while (iterator.hasNext()) {
                Path entry = iterator.next();
                if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) zipFile(entry, root, zip, secureTrees);
            }
        }
    }

    private static void zipFile(Path file, Path root, ZipOutputStream zip, Map<String, Tree> secureTrees) throws IOException {
        if (isCorruptedBackup(file)) return;
        String name = root.relativize(file).toString().replace('\\', '/');
        for (ProfileArchiveContributor contributor : archiveContributors) {
            if (name.equals(contributor.entryName())) return;
        }
        Tree live = secureTrees.get(name);
        byte[] stripped = live == null ? null : withoutSecureValues(file, live);
        ZipEntry entry = new ZipEntry(name);
        zip.putNextEntry(entry);
        if (stripped != null) {
            zip.write(stripped);
        } else {
            Files.copy(file, zip);
        }
        zip.closeEntry();
    }

    private static boolean isCorruptedBackup(Path file) {
        String name = file.getFileName().toString();
        if (name.endsWith(".corrupted")) return true;
        int marker = name.lastIndexOf(".corrupted.");
        if (marker < 0) return false;
        String suffix = name.substring(marker + ".corrupted.".length());
        return !suffix.isEmpty() && suffix.chars().allMatch(Character::isDigit);
    }

    private static Map<String, Tree> secureTrees() {
        Map<String, Tree> out = new HashMap<>();
        for (Tree tree : active().trees()) {
            String id = tree.getID();
            if (id != null && SecureValues.hasSecure(tree)) {
                out.put(Paths.get(id).normalize().toString().replace('\\', '/'), tree);
            }
        }
        return out;
    }

    private static byte[] withoutSecureValues(Path file, Tree live) throws IOException {
        FileSerializer<String> serializer = serializerFor(file);
        if (serializer == null) throw new IOException("No serializer to remove the secure values from " + file);
        String src = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        if (src.trim().isEmpty()) return new byte[0];
        Tree saved;
        try {
            saved = serializer.deserialize(src);
        } catch (Exception e) {
            throw new IOException("Failed to read " + file + " to remove its secure values", e);
        }
        SecureValues.stripSecure(live, saved);
        return serializer.serialize(saved).getBytes(StandardCharsets.UTF_8);
    }

    private static @Nullable FileSerializer<String> serializerFor(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String extension = dot == -1 ? ".yml" : name.substring(dot);
        for (FileSerializer<String> serializer : active().backend.getSerializers()) {
            if (Arrays.asList(serializer.getExtensions()).contains(extension)) return serializer;
        }
        return null;
    }

    private static void saveProfileState(String profile) {
        synchronized (ConfigManager.class) {
            if (activeProfile().equals(profile)) activeLocked().saveAll();
        }
        for (ProfileChangeListener listener : profileListeners) {
            try {
                listener.onProfileSaving(profile);
            } catch (Throwable t) {
                throw new IllegalStateException("Failed to save profile state: " + profile, t);
            }
        }
    }

    private static void notifyProfileDeleted(String profile) {
        for (ProfileChangeListener listener : profileListeners) {
            try {
                listener.onProfileDeleted(profile);
            } catch (Throwable t) {
                LOGGER.error("Profile delete listener failed", t);
            }
        }
    }

    private static void notifyProfileCreated(String profile) {
        for (ProfileChangeListener listener : profileListeners) {
            try {
                listener.onProfileCreated(profile);
            } catch (Throwable t) {
                LOGGER.error("Profile create listener failed", t);
            }
        }
    }

    private static void notifyProfileChanged(String profile) {
        for (ProfileChangeListener listener : profileListeners) {
            try {
                listener.onProfileChanged(profile);
            } catch (Throwable t) {
                LOGGER.error("Profile change listener failed", t);
            }
        }
    }

    private static void notifyProfileRenamed(String oldProfile, String newProfile) {
        for (ProfileChangeListener listener : profileListeners) {
            try {
                listener.onProfileRenamed(oldProfile, newProfile);
            } catch (Throwable t) {
                LOGGER.error("Profile rename listener failed", t);
            }
        }
    }

    public static synchronized List<String> favoriteProfiles() {
        activeLocked();
        Object favorites = internal().get("profiles.json").getProp("favoriteProfiles").get();
        if (favorites == null) return Collections.emptyList();
        ArrayList<String> out = new ArrayList<>();
        if (favorites instanceof Object[] array) {
            for (Object favorite : array) {
                addFavoriteProfile(out, favorite);
            }
        } else if (favorites instanceof Iterable<?> iterable) {
            for (Object favorite : iterable) {
                addFavoriteProfile(out, favorite);
            }
        } else {
            addFavoriteProfile(out, favorites);
        }
        return Collections.unmodifiableList(out);
    }

    private static void addFavoriteProfile(List<String> out, Object favorite) {
        if (favorite != null) {
            try {
                String normalized = normalizeProfileName(favorite.toString(), true);
                if ((normalized.isEmpty() || Files.isDirectory(profilePath(normalized))) && !out.contains(normalized)) {
                    out.add(normalized);
                }
            } catch (IllegalArgumentException e) {
                LOGGER.debug("Skipping invalid favorite profile {}", favorite, e);
            }
        }
    }

    public static synchronized boolean isFavoriteProfile(String profile) {
        profile = normalizeProfileName(profile, true);
        return favoriteProfiles().contains(profile);
    }

    public static synchronized void setFavoriteProfile(String profile, boolean favorite) {
        profile = normalizeProfileName(profile, true);
        if (favorite && !profile.isEmpty() && !Files.isDirectory(profilePath(profile))) {
            throw new IllegalArgumentException("Profile does not exist: " + profile);
        }
        ArrayList<String> favorites = new ArrayList<>(favoriteProfiles());
        if (favorite) {
            if (!favorites.contains(profile)) favorites.add(profile);
        } else {
            favorites.remove(profile);
        }
        favorites.sort(String.CASE_INSENSITIVE_ORDER);
        internal().get("profiles.json").getProp("favoriteProfiles").setAs(favorites.toArray(new String[0]));
        internal().save("profiles.json");
    }

    public static synchronized Map<String, String> profileIcons() {
        activeLocked();
        Object icons = internal().get("profiles.json").getProp("profileIcons").get();
        LinkedHashMap<String, String> out = new LinkedHashMap<>();
        if (icons instanceof Object[] array) {
            for (Object icon : array) {
                addProfileIcon(out, icon);
            }
        } else if (icons instanceof Iterable<?> iterable) {
            for (Object icon : iterable) {
                addProfileIcon(out, icon);
            }
        } else {
            addProfileIcon(out, icons);
        }
        return Collections.unmodifiableMap(out);
    }

    private static void addProfileIcon(Map<String, String> out, Object entry) {
        if (entry == null) return;
        String value = entry.toString();
        int separator = value.indexOf('=');
        if (separator <= 0 || separator == value.length() - 1) return;
        try {
            String profile = normalizeProfileName(value.substring(0, separator), false);
            String icon = normalizeProfileIcon(value.substring(separator + 1));
            if (Files.isDirectory(profilePath(profile))) {
                out.put(profile, icon);
            }
        } catch (IllegalArgumentException e) {
            LOGGER.debug("Skipping invalid profile icon entry {}", value, e);
        }
    }

    public static synchronized String profileIcon(String profile) {
        profile = normalizeProfileName(profile, true);
        if (profile.isEmpty()) return defaultProfileIcon();
        return profileIcons().getOrDefault(profile, defaultProfileIcon());
    }

    public static synchronized void setProfileIcon(String profile, @Nullable String icon) {
        profile = normalizeProfileName(profile, true);
        if (profile.isEmpty()) return;
        String normalizedIcon = normalizeProfileIcon(icon);
        if (!normalizedIcon.equals(defaultProfileIcon()) && !Files.isDirectory(profilePath(profile))) {
            throw new IllegalArgumentException("Profile does not exist: " + profile);
        }
        LinkedHashMap<String, String> icons = new LinkedHashMap<>(profileIcons());
        if (normalizedIcon.equals(defaultProfileIcon())) {
            icons.remove(profile);
        } else {
            icons.put(profile, normalizedIcon);
        }
        ArrayList<String> entries = new ArrayList<>();
        icons.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .forEach(entry -> entries.add(entry.getKey() + "=" + entry.getValue()));
        internal().get("profiles.json").getProp("profileIcons").setAs(entries.toArray(new String[0]));
        internal().save("profiles.json");
    }

    public static synchronized boolean profileSpecificControls() {
        activeLocked();
        Object value = internal().get("profiles.json").getProp("profileSpecificControls").get();
        return !(value instanceof Boolean enabled) || enabled;
    }

    public static void setProfileSpecificControls(boolean enabled) {
        runProfileOperation(() -> setProfileSpecificControls0(enabled));
    }

    private static void setProfileSpecificControls0(boolean enabled) {
        boolean previous;
        synchronized (ConfigManager.class) {
            activeLocked();
            Property<?> property = internal().get("profiles.json").getProp("profileSpecificControls");
            if (Objects.equals(property.get(), enabled)) return;
            previous = !(property.get() instanceof Boolean) || (Boolean) property.get();
            property.setAs(enabled);
            if (!internal().save("profiles.json")) {
                property.setAs(previous);
                IllegalStateException failure = new IllegalStateException(
                        "Failed to persist profile-specific controls preference"
                );
                if (!internal().save("profiles.json")) {
                    failure.addSuppressed(new IllegalStateException(
                            "Failed to restore profile-specific controls preference after save failure"
                    ));
                }
                throw failure;
            }
        }
        ArrayList<ProfileChangeListener> attempted = new ArrayList<>();
        for (ProfileChangeListener listener : profileListeners) {
            attempted.add(listener);
            try {
                listener.onProfileSpecificControlsChanged(enabled);
            } catch (Throwable t) {
                synchronized (ConfigManager.class) {
                    internal().get("profiles.json").getProp("profileSpecificControls").setAs(previous);
                    if (!internal().save("profiles.json")) {
                        t.addSuppressed(new IllegalStateException(
                                "Failed to persist the rolled-back profile-specific controls preference"
                        ));
                    }
                }
                Collections.reverse(attempted);
                for (ProfileChangeListener notified : attempted) {
                    try {
                        notified.onProfileSpecificControlsChanged(previous);
                    } catch (Throwable rollbackFailure) {
                        t.addSuppressed(rollbackFailure);
                    }
                }
                throw new IllegalStateException("Failed to change profile-specific controls", t);
            }
        }
    }

    private static void runProfileOperation(Runnable operation) {
        if (PROFILE_LIFECYCLE_LOCK.isHeldByCurrentThread() || !PROFILE_LIFECYCLE_LOCK.tryLock()) {
            throw new IllegalStateException("Another profile operation is already in progress");
        }
        PROFILE_OPERATION_DEADLINE.set(System.nanoTime() + PROFILE_OPERATION_BUDGET_NANOS);
        try {
            operation.run();
        } finally {
            PROFILE_OPERATION_DEADLINE.remove();
            PROFILE_LIFECYCLE_LOCK.unlock();
            for (ProfileChangeListener listener : profileListeners) {
                try {
                    listener.onProfileOperationFinished();
                } catch (Throwable t) {
                    LOGGER.error("Profile operation listener failed", t);
                }
            }
        }
    }

    private static long waitBudgetNanos(long fallbackNanos) {
        Long deadline = PROFILE_OPERATION_DEADLINE.get();
        if (deadline == null) return fallbackNanos;
        return Math.max(MINIMUM_WAIT_NANOS, deadline - System.nanoTime());
    }

    @ApiStatus.Internal
    public static void dispatchAndWait(Consumer<Runnable> dispatcher, Runnable action, long fallbackNanos, String what) {
        CompletableFuture<Void> complete = new CompletableFuture<>();
        try {
            dispatcher.accept(() -> {
                try {
                    action.run();
                    complete.complete(null);
                } catch (Throwable t) {
                    complete.completeExceptionally(t);
                }
            });
        } catch (Throwable t) {
            complete.completeExceptionally(t);
        }
        try {
            complete.get(waitBudgetNanos(fallbackNanos), TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            throw new IllegalStateException("Timed out waiting for " + what, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting for " + what, e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause == null) throw new IllegalStateException(what + " failed", e);
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof Error error) throw error;
            throw new IllegalStateException(cause);
        }
    }

    private static void openProfileOnUiThread(String profile, boolean restoreDefaults) {
        runLockedOnUiThread(() -> openProfile(profile, restoreDefaults), "the profile switch");
    }

    private static void runLockedOnUiThread(Runnable action, String what) {
        dispatchAndWait(profileSwitchDispatcher, () -> {
            synchronized (ConfigManager.class) {
                action.run();
            }
        }, PROFILE_OPERATION_BUDGET_NANOS, what);
    }

    private static String defaultProfileIcon() {
        return "profiles";
    }

    private static void rebindInitializedConfigs(boolean restoreDefaults) {
        if (initializedConfigs.isEmpty()) return;
        ArrayList<Config> configs = new ArrayList<>(initializedConfigs.values());
        for (Config config : configs) {
            try {
                config.rebindToActiveProfile(restoreDefaults);
            } catch (Throwable ex) {
                LOGGER.error("Failed to rebind config {} onto active profile", config.id, ex);
            }
        }
    }

    private static String normalizeNewProfileName(String profile) {
        String normalized = normalizeProfileName(profile, false);
        if (normalized.indexOf('$') >= 0) {
            throw new IllegalArgumentException("Profile names cannot contain '$'");
        }
        // Windows silently drops trailing dots, so the stored name would no longer match its folder
        if (normalized.endsWith(".")) {
            throw new IllegalArgumentException("Profile names cannot end with '.'");
        }
        return normalized;
    }

    private static String normalizeProfileName(String profile, boolean allowRoot) {
        String normalized = profile == null ? "" : profile.trim();
        if (normalized.isEmpty()) {
            if (allowRoot) return "";
            throw new IllegalArgumentException("Profile name cannot be empty");
        }
        if (normalized.equals(".") || normalized.equals("..") || normalized.contains("/") || normalized.contains("\\")) {
            throw new IllegalArgumentException("Invalid profile name: " + profile);
        }
        profilePath(normalized);
        return normalized;
    }

    private static String normalizeProfileIcon(String icon) {
        String normalized = icon == null ? "" : icon.trim();
        if (normalized.isEmpty()) return defaultProfileIcon();
        if (normalized.indexOf('=') >= 0) {
            throw new IllegalArgumentException("Invalid profile icon: " + icon);
        }
        return normalized;
    }

    private static Path profilePath(String profile) {
        Path root = PROFILES_DIR.toAbsolutePath().normalize();
        Path path = root.resolve(profile).normalize();
        if (!path.startsWith(root) || path.equals(root)) {
            throw new IllegalArgumentException("Invalid profile name: " + profile);
        }
        return path;
    }

    private static void copyDirectory(Path source, Path target) throws IOException {
        if (!Files.exists(source)) return;
        try (Stream<Path> stream = Files.walk(source)) {
            Iterator<Path> iterator = stream.iterator();
            while (iterator.hasNext()) {
                Path from = iterator.next();
                Path to = target.resolve(source.relativize(from).toString());
                if (Files.isDirectory(from)) {
                    Files.createDirectories(to);
                } else if (Files.isRegularFile(from)) {
                    Files.createDirectories(to.getParent());
                    try {
                        Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
                    } catch (NoSuchFileException ignored) {
                        if (Files.exists(from)) throw ignored;
                        // the active config folder can change underneath profile creation via file watchers
                    }
                }
            }
        }
    }

    private static void deleteDirectory(Path path) throws IOException {
        if (!Files.exists(path)) return;
        try (Stream<Path> stream = Files.walk(path)) {
            Iterator<Path> iterator = stream.sorted(Comparator.reverseOrder()).iterator();
            while (iterator.hasNext()) {
                Files.deleteIfExists(iterator.next());
            }
        }
    }

    public static boolean isFirstRun() {
        return isFirstRun;
    }

    /**
     * Returns a reference to the core config manager which is mounted onto the ./config directory
     * <br>
     * <b>internal use only</b>
     */
    @ApiStatus.Internal
    public static ConfigManager core() {
        return core;
    }

    @ApiStatus.Internal
    public static Tree collect(@NotNull Object o, @NotNull String id) {
        if (o instanceof Tree tree) return tree;
        for (PropertyCollector collector : collectors) {
            Tree t = collector.collect(o);
            if (t != null) {
                t.setID(id);
                return t;
            }
        }
        LOGGER.error("No registered collector for object {}", o.getClass().getName());
        return null;
    }

    /**
     * Register a collector that can be used to collect trees from objects
     * <br>
     * These are shared between all config managers
     */
    public static void registerCollector(PropertyCollector collector) {
        collectors.add(collector);
    }

    @UnmodifiableView
    public Collection<Tree> trees() {
        return backend.getTrees();
    }

    public @Nullable Tree load(String id) {
        runPendingMigrations();
        return backend.load(id);
    }

    public Tree get(String id) {
        runPendingMigrations();
        return backend.get(id);
    }

    public boolean exists(String id) {
        runPendingMigrations();
        return backend.exists(id);
    }

    @ApiStatus.Internal
    public Tree getNoRegister(Path p) throws Exception {
        runPendingMigrations();
        return backend.load0(p, p.getFileName().toString());
    }

    public boolean save(String id) {
        return backend.save(id);
    }

    public boolean save(Tree t) {
        return backend.save(t);
    }

    public void saveAll() {
        backend.saveAll();
    }

    public Path getFolder() {
        return backend.folder;
    }

    private void runPendingMigrations() {
        if (this == active && MigrationRunner.beforeLoad(getFolder())) reloadLoadedTrees();
    }

    private void reloadLoadedTrees() {
        for (Tree tree : new ArrayList<>(backend.getTrees())) {
            if (tree.getID() == null) continue;
            try {
                backend.load(tree);
            } catch (Throwable t) {
                LOGGER.error("Failed to reload tree {} after config migrations", tree.getID(), t);
            }
        }
    }

    public Backend.RegistrationResult register(Tree t) {
        runPendingMigrations();
        if (this == active && !Boolean.TRUE.equals(t.getMetadata(CompatSnapshots.SNAPSHOT_METADATA))) {
            Config.captureDefaults(t);
        }
        Backend.RegistrationResult result = backend.register(t);
        if (this == active) {
            Tree registered = result.get();
            // trees the backend never writes to their own file must not claim a top-level name another mod may own
            if (registered != null && registered.getID() != null
                    && !Boolean.TRUE.equals(registered.getMetadata(Backend.UI_ONLY_METADATA))
                    && registered.getMetadata("custom_save") == null) {
                rememberProfileEntry(registered.getID());
            }
            notifyTreeRegistered(registered);
        }
        return result;
    }

    private static void notifyTreeRegistered(Tree tree) {
        if (tree == null || tree.getID() == null || treeListeners.isEmpty()) return;
        for (TreeRegistrationListener listener : treeListeners) {
            try {
                listener.onTreeRegistered(tree);
            } catch (Throwable t) {
                LOGGER.error("Tree registration listener failed for {}", tree.getID(), t);
            }
        }
    }

    public boolean delete(String id) {
        return backend.delete(id);
    }

    /** Stops tracking a tree without deleting its file, so it can be rebound to a new owner. */
    @ApiStatus.Internal
    public Tree unregister(String id) {
        return backend.unregister(id);
    }

    @ApiStatus.Internal
    public Collection<Tree> gatherAll(String sub) {
        runPendingMigrations();
        return backend.gatherAll(sub);
    }

    public Tree register(@NotNull Object o, @NotNull String id) {
        Tree t = collect(o, id);
        if (t == null) return null;
        return register(t).get();
    }

    private ConfigManager withWatcher() {
        try {
            backend.addWatcher();
        } catch (Exception e) {
            LOGGER.error("Failed to register watcher onto {}", backend.folder, e);
        }
        return this;
    }

    private synchronized void onClose() {
        if (shutdown) return;
        shutdown = true;
        LOGGER.info("shutdown requested; saving all configs in ./{}", backend.folder.getFileName());
        backend.saveAll();
        backend.closeWatcher();
    }

    private synchronized void close() {
        if (shutdown) return;
        shutdown = true;
        backend.closeWatcher();
    }
}
