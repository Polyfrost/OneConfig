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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Removes saved keybinds that take every click in menus, so that they load as the default their mod set
 */
final class MenuLockingKeybindReset {
    private static final String KEYBIND_CLASS = OneConfigKeybind.class.getName();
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
     * Gives a tree about to load the defaults of the keybinds removed from its file, as loading leaves whatever the file
     * does not have at the value from the profile before
     */
    static void beforeLoad(ConfigManager manager, Tree tree) {
        Path root = manager.getFolder().toAbsolutePath().normalize();
        Path file = root.resolve(tree.getID()).normalize();
        List<List<String>> removed;
        synchronized (REMOVED) {
            removed = REMOVED.remove(file);
        }
        applyDefaults(tree, removed != null ? removed : resetUnlisted(root, file));
    }

    /** Does the same for the trees that were already loaded when the reset ran */
    static void afterReload(ConfigManager manager) {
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

    static void applyDefaults(Tree tree, List<List<String>> paths) {
        for (List<String> path : paths) {
            Node node = tree.get(path);
            if (!(node instanceof Property)) continue;
            Property<?> property = (Property<?>) node;
            Object current = property.get();
            Object def = property.getMetadata("default");
            if (current == null && def instanceof OneConfigKeybind) {
                property.setAsReferential(org.polyfrost.oneconfig.api.config.v1.Config.copyDefault(def.getClass(), def));
                continue;
            }
            // one that never fires in screens can be a live view of a vanilla control, which writing would rebind
            if (!(current instanceof OneConfigKeybind) || current instanceof BindNotInScreen) continue;
            OneConfigKeybind bind = (OneConfigKeybind) current;
            if (def instanceof OneConfigKeybind) {
                bind.mergeOverwrite(org.polyfrost.oneconfig.api.config.v1.Config.copyDefault(def.getClass(), def));
            } else {
                bind.setKeyCodes(null);
                bind.setMouseBtns(null);
                bind.setMods(KeyModifiers.NONE);
            }
            property.setAsReferential(bind);
        }
    }

    /**
     * Resets the files of a folder in the Default profile that was not known to be OneConfig's when the rest of the
     * profile was looked into, called before the first config in it loads
     *
     * @return the paths of the keybinds removed from the given file
     */
    private static List<List<String>> resetUnlisted(Path root, Path file) {
        if (!isShared(root) || !file.startsWith(root) || root.equals(file.getParent())) return Collections.emptyList();
        Path folder = root.resolve(root.relativize(file).getName(0));
        if (!Files.isDirectory(folder) || ConfigManager.ownedProfileEntries().contains(folder.getFileName().toString())) {
            return Collections.emptyList();
        }
        MenuLockingKeybindReset reset = new MenuLockingKeybindReset();
        Map<Path, List<List<String>>> removed = new HashMap<>();
        try (Stream<Path> walk = Files.walk(folder)) {
            for (Path path : (Iterable<Path>) walk.filter(Files::isRegularFile)::iterator) removed.put(path, reset.resetFile(path));
        } catch (IOException | UncheckedIOException e) {
            ConfigManager.LOGGER.warn("Could not check the keybinds in {}", folder, e);
        }
        return removed.getOrDefault(file, Collections.emptyList());
    }

    private void run(MigrationScope scope) {
        Path root = scope.getProfileFolder();
        Set<String> owned = isShared(root) ? ConfigManager.ownedProfileEntries() : null;
        for (Path file : files(root, owned)) {
            List<List<String>> removed;
            try {
                removed = resetFile(file);
            } catch (IOException e) {
                if (owned == null || owned.contains(root.relativize(file).getName(0).toString())) failure = e;
                else ConfigManager.LOGGER.warn("Could not check the keybinds in {}", file, e);
                continue;
            }
            if (removed.isEmpty()) continue;
            synchronized (REMOVED) {
                REMOVED.put(file, removed);
            }
        }
        // leaves the step pending so that the files that could not be read are tried again
        if (failure != null) throw new UncheckedIOException(failure);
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
            for (Path entry : entries) {
                try (Stream<Path> walk = Files.walk(entry)) {
                    walk.filter(Files::isRegularFile).forEach(files::add);
                } catch (IOException e) {
                    failure = e;
                } catch (UncheckedIOException e) {
                    failure = e.getCause();
                }
            }
            return files;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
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
