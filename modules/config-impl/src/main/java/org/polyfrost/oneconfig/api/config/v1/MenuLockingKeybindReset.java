package org.polyfrost.oneconfig.api.config.v1;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import kotlin.Unit;
import org.polyfrost.oneconfig.api.config.v1.migrate.ConfigMigrations;
import org.polyfrost.oneconfig.api.config.v1.migrate.MigrationScope;
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.OneConfigKeybindAdapter;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer;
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

    private MenuLockingKeybindReset() {
    }

    static void register() {
        ConfigMigrations.register("oneconfig", 1, scope -> {
            new MenuLockingKeybindReset().run(scope);
            return Unit.INSTANCE;
        });
    }

    /**
     * Gives the trees already loaded the defaults of the keybinds removed from their files, as loading a file leaves
     * whatever it does not have at the value from the profile before
     */
    static void applyDefaults(ConfigManager manager) {
        Map<Path, List<List<String>>> reset;
        synchronized (REMOVED) {
            reset = new HashMap<>(REMOVED);
            REMOVED.clear();
        }
        Path root = manager.getFolder().toAbsolutePath().normalize();
        reset.forEach((file, paths) -> {
            if (!file.startsWith(root)) return;
            String id = relative(root, file);
            // getting a tree that is not loaded yet would load it without its config, which then saves its defaults over it
            if (!manager.exists(id)) return;
            Tree tree = manager.get(id);
            for (List<String> path : paths) {
                Node node = tree.get(path);
                if (!(node instanceof Property)) continue;
                Property<?> property = (Property<?>) node;
                Object current = property.get();
                Object def = property.getMetadata("default");
                if (!(current instanceof OneConfigKeybind)) continue;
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
        });
    }

    private void run(MigrationScope scope) {
        IOException failure = null;
        for (String file : files(scope.getProfileFolder())) {
            NightConfigSerializer serializer = serializer(file);
            if (serializer == null) continue;
            String text;
            try {
                text = new String(Files.readAllBytes(scope.resolve(file)), StandardCharsets.UTF_8);
            } catch (IOException e) {
                failure = e;
                continue;
            }
            if (!text.contains(KEYBIND_CLASS)) continue;
            List<List<String>> removed = new ArrayList<>();
            String edited;
            try {
                edited = serializer.edit(text, config -> reset(config, Collections.emptyList(), removed));
            } catch (RuntimeException e) {
                ConfigManager.LOGGER.warn("Could not check the keybinds in {}, leaving it as it is", file, e);
                continue;
            }
            if (edited == null) continue;
            scope.writeText(file, edited);
            synchronized (REMOVED) {
                REMOVED.put(scope.resolve(file), removed);
            }
            ConfigManager.LOGGER.info("Reset the keybinds in {} that were set to a plain left click", file);
        }
        // leaves the step pending so that the files that could not be read are tried again
        if (failure != null) throw new UncheckedIOException(failure);
    }

    /**
     * The files of the profile that can hold a saved keybind
     * <br>
     * The Default profile shares its folder with every other mod, so only the folders in it that OneConfig saves to are
     * looked into. Its top-level files are all looked at because the ones OneConfig saves may not be listed as its own
     * yet, and the class name of a saved keybind tells them from those of other mods.
     */
    private static List<String> files(Path root) {
        List<Path> entries = new ArrayList<>();
        try {
            boolean shared = root.equals(ConfigManager.profileDir("").toAbsolutePath().normalize());
            Set<String> owned = shared ? ConfigManager.ownedProfileEntries() : Collections.emptySet();
            try (Stream<Path> children = Files.list(root)) {
                children.filter(p -> !shared || Files.isRegularFile(p) || owned.contains(p.getFileName().toString())).forEach(entries::add);
            }
            // these hold the vanilla controls, where a plain left click is the default for attacking
            entries.remove(root.resolve(CompatSnapshotStore.FILE_NAME));
            entries.remove(root.resolve(CompatSnapshotStore.BASELINE_FILE_NAME));
            List<String> files = new ArrayList<>();
            for (Path entry : entries) {
                try (Stream<Path> walk = Files.walk(entry)) {
                    walk.filter(Files::isRegularFile).forEach(p -> files.add(relative(root, p)));
                }
            }
            return files;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String relative(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    private static NightConfigSerializer serializer(String file) {
        String name = file.substring(Math.max(file.lastIndexOf('/'), file.lastIndexOf('\\')) + 1);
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
