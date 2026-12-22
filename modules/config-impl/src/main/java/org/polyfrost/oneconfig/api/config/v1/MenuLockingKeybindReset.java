package org.polyfrost.oneconfig.api.config.v1;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import kotlin.Unit;
import org.jetbrains.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.internal.AtomicFiles;
import org.polyfrost.oneconfig.api.config.v1.migrate.ConfigMigrations;
import org.polyfrost.oneconfig.api.config.v1.migrate.MigrationScope;
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.OneConfigKeybindAdapter;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer;
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen;
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Removes saved keybinds that take every click in menus, so that they load as the default their mod set
 */
final class MenuLockingKeybindReset {
    private static final String KEYBIND_CLASS = OneConfigKeybind.class.getName();
    /** OneConfig's own bind that hides every HUD, which can be saved as a plain keybind but never fires in screens */
    private static final String HUD_TOGGLE = "hudToggleAllKeybind";
    private static final Map<Path, List<List<String>>> REMOVED = new HashMap<>();

    private final OneConfigKeybindAdapter adapter = new OneConfigKeybindAdapter();
    private IOException failure;

    private MenuLockingKeybindReset() {
    }

    static void register() {
        ConfigMigrations.register("oneconfig", 1, scope -> {
            new MenuLockingKeybindReset().run(scope);
            return Unit.INSTANCE;
        });
    }

    /**
     * Gives a tree about to load from another profile the defaults of its keybinds, as loading leaves whatever the file
     * does not have, such as a keybind removed from it, at the value from the profile before
     * <br>
     * This is silent because a callback that saves the tree would write over the file before it is read
     */
    static void beforeLoad(ConfigManager manager, Tree tree) {
        resetUnlisted(tree.getID());
        Path file = manager.getFolder().toAbsolutePath().normalize().resolve(tree.getID()).normalize();
        boolean removed;
        synchronized (REMOVED) {
            removed = REMOVED.remove(file) != null;
        }
        if (removed || ConfigManager.isRebindingProfiles() && Files.exists(file)) applyDefaults(tree);
    }

    /** Applies the defaults of the removed keybinds to the trees that were already loaded when the reset ran */
    static void afterMigrations(ConfigManager manager) {
        synchronized (REMOVED) {
            if (REMOVED.isEmpty()) return;
        }
        Path root = manager.getFolder().toAbsolutePath().normalize();
        for (Tree tree : new ArrayList<>(manager.trees())) {
            if (tree.getID() == null) continue;
            List<List<String>> removed;
            synchronized (REMOVED) {
                removed = REMOVED.remove(root.resolve(tree.getID()).normalize());
            }
            if (removed != null) applyDefaults(tree, removed);
        }
    }

    private static void applyDefaults(Tree tree) {
        for (Node node : tree.map.values()) {
            if (node instanceof Tree) applyDefaults((Tree) node);
            else applyDefault(node, true);
        }
    }

    static void applyDefaults(Tree tree, List<List<String>> paths) {
        for (List<String> path : paths) applyDefault(tree.get(path), false);
    }

    private static void applyDefault(@Nullable Node node, boolean silent) {
        if (!(node instanceof Property)) return;
        Property<?> property = (Property<?>) node;
        Object current = property.get();
        Object def = property.getMetadata("default");
        if (current == null && def instanceof OneConfigKeybind) {
            set(property, org.polyfrost.oneconfig.api.config.v1.Config.copyDefault(def.getClass(), def), silent);
            return;
        }
        // one that never fires in screens can be a live view of a vanilla control, which writing would rebind
        if (!(current instanceof OneConfigKeybind) || current instanceof BindNotInScreen) return;
        OneConfigKeybind bind = (OneConfigKeybind) current;
        if (def instanceof OneConfigKeybind) {
            bind.mergeOverwrite(org.polyfrost.oneconfig.api.config.v1.Config.copyDefault(def.getClass(), def));
        } else {
            bind.setKeyCodes(null);
            bind.setMouseBtns(null);
            bind.setMods(KeyModifiers.NONE);
        }
        set(property, bind, silent);
    }

    private static void set(Property<?> property, Object value, boolean silent) {
        if (silent) property.setAsSilently(value);
        else property.setAsReferential(value);
    }

    /**
     * Resets the files of a folder in the Default profile that was not known to be OneConfig's when the rest of the
     * profile was looked into, called before the first config in it loads in any profile
     */
    private static void resetUnlisted(String id) {
        Path file = Paths.get(id).normalize();
        String name = file.getName(0).toString();
        if (file.getNameCount() == 1 || name.equals("..") || ConfigManager.ownedProfileEntries().contains(name)) return;
        Path folder = ConfigManager.profileDir("").toAbsolutePath().normalize().resolve(name);
        if (!Files.isDirectory(folder)) return;
        MenuLockingKeybindReset reset = new MenuLockingKeybindReset();
        for (Path path : walk(folder, e -> ConfigManager.LOGGER.warn("Could not check all the keybinds in {}", folder, e))) {
            try {
                reset.resetAndRecord(path);
            } catch (IOException e) {
                ConfigManager.LOGGER.warn("Could not check the keybinds in {}", path, e);
            }
        }
    }

    private void run(MigrationScope scope) {
        Path root = scope.getProfileFolder();
        Set<String> owned = isShared(root) ? ConfigManager.ownedProfileEntries() : null;
        for (Path file : files(root, owned)) {
            try {
                resetAndRecord(file);
            } catch (IOException e) {
                if (owned == null || owned.contains(root.relativize(file).getName(0).toString())) failure = e;
                else ConfigManager.LOGGER.warn("Could not check the keybinds in {}", file, e);
            }
        }
        // leaves the step pending so that the files that could not be read are tried again
        if (failure != null) throw new UncheckedIOException(failure);
    }

    private void resetAndRecord(Path file) throws IOException {
        List<List<String>> removed = resetFile(file);
        if (removed.isEmpty()) return;
        synchronized (REMOVED) {
            REMOVED.put(file, removed);
        }
    }

    private static boolean isShared(Path root) {
        return root.equals(ConfigManager.profileDir("").toAbsolutePath().normalize());
    }

    private List<List<String>> resetFile(Path file) throws IOException {
        NightConfigSerializer serializer = serializer(file.getFileName().toString());
        if (serializer == null) return Collections.emptyList();
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        if (!text.contains(KEYBIND_CLASS)) return Collections.emptyList();
        List<List<String>> removed = new ArrayList<>();
        String edited;
        try {
            edited = serializer.edit(text, config -> reset(config, Collections.emptyList(), removed));
        } catch (RuntimeException e) {
            ConfigManager.LOGGER.warn("Could not check the keybinds in {}, leaving it as it is", file, e);
            return Collections.emptyList();
        }
        if (edited == null) return Collections.emptyList();
        AtomicFiles.write(file, edited.getBytes(StandardCharsets.UTF_8));
        ConfigManager.LOGGER.info("Reset the keybinds in {} that were set to a plain left click", file);
        return removed;
    }

    /**
     * The files of the profile that can hold a saved keybind
     * <br>
     * The Default profile shares its folder with every other mod, so only the folders in it that OneConfig saves to are
     * looked into. Its top-level files are all looked at because the ones OneConfig saves may not be listed as its own
     * yet, and the class name of a saved keybind tells them from those of other mods.
     */
    private List<Path> files(Path root, @Nullable Set<String> owned) {
        List<Path> entries = new ArrayList<>();
        try {
            try (Stream<Path> children = Files.list(root)) {
                children.filter(p -> owned == null || Files.isRegularFile(p) || owned.contains(p.getFileName().toString())).forEach(entries::add);
            }
            // these hold the vanilla controls, where a plain left click is the default for attacking
            entries.remove(root.resolve(CompatSnapshotStore.FILE_NAME));
            entries.remove(root.resolve(CompatSnapshotStore.BASELINE_FILE_NAME));
            List<Path> files = new ArrayList<>();
            for (Path entry : entries) files.addAll(walk(entry, e -> failure = e));
            return files;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The files in a folder, going on past the folders in it that cannot be read */
    private static List<Path> walk(Path start, Consumer<IOException> onFailure) {
        List<Path> files = new ArrayList<>();
        try {
            Files.walkFileTree(start, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    if (Files.isRegularFile(file)) files.add(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException e) {
                    onFailure.accept(e);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            onFailure.accept(e);
        }
        return files;
    }

    private static NightConfigSerializer serializer(String name) {
        int dot = name.lastIndexOf('.');
        String extension = dot == -1 ? ".yml" : name.substring(dot);
        for (FileSerializer<?> serializer : NightConfigSerializer.ALL) {
            for (String known : serializer.getExtensions()) {
                if (known.equals(extension)) return (NightConfigSerializer) serializer;
            }
        }
        return null;
    }

    private boolean reset(Object value, List<String> path, List<List<String>> removed) {
        boolean changed = false;
        if (value instanceof Config) {
            Config config = (Config) value;
            for (UnmodifiableConfig.Entry entry : new ArrayList<>(config.entrySet())) {
                List<String> child = new ArrayList<>(path);
                child.add(entry.getKey());
                Object saved = entry.getRawValue();
                if (HUD_TOGGLE.equals(entry.getKey())) continue;
                if (locksMenus(saved)) {
                    config.remove(Collections.singletonList(entry.getKey()));
                    removed.add(child);
                    changed = true;
                } else changed |= reset(saved, child, removed);
            }
        } else if (value instanceof List) {
            // loading replaces a list as a whole, so nothing in it needs its default applied
            for (Object child : (List<?>) value) changed |= reset(child, path, new ArrayList<>());
        }
        return changed;
    }

    private boolean locksMenus(Object value) {
        if (!(value instanceof UnmodifiableConfig)) return false;
        Map<String, Object> saved = new HashMap<>();
        for (UnmodifiableConfig.Entry entry : ((UnmodifiableConfig) value).entrySet()) saved.put(entry.getKey(), entry.getRawValue());
        if (!KEYBIND_CLASS.equals(saved.get("class"))) return false;
        OneConfigKeybind bind = adapter.deserialize(saved);
        return !bind.getHasUnresolvedInputs()
                && OneConfigKeybind.wouldLockMenus(bind, bind.getKeyCodes(), bind.getMouseBtns(), bind.getMods());
    }
}
