package org.polyfrost.oneconfig.api.config.v1;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import org.polyfrost.oneconfig.api.config.v1.migrate.ConfigMigrations;
import org.polyfrost.oneconfig.api.config.v1.migrate.MigrationScope;
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.OneConfigKeybindAdapter;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import kotlin.Unit;

/**
 * Removes saved keybinds that take every click in menus, so that they load as the default their mod set
 */
final class MenuLockingKeybindReset {
    private static final String KEYBIND_CLASS = OneConfigKeybind.class.getName();
    private static final Map<String, List<List<String>>> REMOVED = new HashMap<>();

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
        Map<String, List<List<String>>> reset;
        synchronized (REMOVED) {
            reset = new HashMap<>(REMOVED);
            REMOVED.clear();
        }
        reset.forEach((file, paths) -> {
            Tree tree = manager.get(file);
            if (tree == null) return;
            for (List<String> path : paths) {
                Node node = tree.get(path);
                if (!(node instanceof Property)) continue;
                Property<?> property = (Property<?>) node;
                Object current = property.get();
                Object def = property.getMetadata("default");
                if (current instanceof OneConfigKeybind && def instanceof OneConfigKeybind) {
                    property.setAsReferential(((OneConfigKeybind) current).mergeOverwrite(Config.copyDefault(def.getClass(), def)));
                }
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
                REMOVED.put(file, removed);
            }
            ConfigManager.LOGGER.info("Reset the keybinds in {} that were set to a plain left click", file);
        }
        // leaves the step pending so that the files that could not be read are tried again
        if (failure != null) throw new UncheckedIOException(failure);
    }

    /** The files of the profile that OneConfig saved, as the Default profile shares its folder with every other mod */
    private static List<String> files(Path root) {
        List<Path> entries = new ArrayList<>();
        try {
            if (root.equals(ConfigManager.profileDir("").toAbsolutePath().normalize())) {
                for (String entry : ConfigManager.ownedProfileEntries()) entries.add(root.resolve(entry));
            } else {
                try (Stream<Path> children = Files.list(root)) {
                    children.forEach(entries::add);
                }
            }
            // these hold the vanilla controls, where a plain left click is the default for attacking
            entries.remove(root.resolve(CompatSnapshotStore.FILE_NAME));
            entries.remove(root.resolve(CompatSnapshotStore.BASELINE_FILE_NAME));
            List<String> files = new ArrayList<>();
            for (Path entry : entries) {
                if (!Files.exists(entry)) continue;
                try (Stream<Path> walk = Files.walk(entry)) {
                    walk.filter(Files::isRegularFile).forEach(p -> files.add(root.relativize(p).toString().replace('\\', '/')));
                }
            }
            return files;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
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
        if (value instanceof UnmodifiableConfig) {
            Iterator<Map.Entry<String, Object>> entries = ((UnmodifiableConfig) value).valueMap().entrySet().iterator();
            while (entries.hasNext()) {
                Map.Entry<String, Object> entry = entries.next();
                List<String> child = new ArrayList<>(path);
                child.add(entry.getKey());
                if (locksMenus(entry.getValue())) {
                    entries.remove();
                    removed.add(child);
                    changed = true;
                } else changed |= reset(entry.getValue(), child, removed);
            }
        } else if (value instanceof List) {
            // loading replaces a list as a whole, so nothing in it needs its default applied
            for (Object child : (List<?>) value) changed |= reset(child, path, new ArrayList<>());
        }
        return changed;
    }

    private boolean locksMenus(Object value) {
        if (!(value instanceof UnmodifiableConfig)) return false;
        Map<String, Object> saved = ((UnmodifiableConfig) value).valueMap();
        if (!KEYBIND_CLASS.equals(saved.get("class"))) return false;
        OneConfigKeybind bind = adapter.deserialize(saved);
        return !bind.getHasUnresolvedInputs()
                && OneConfigKeybind.wouldLockMenus(bind, bind.getKeyCodes(), bind.getMouseBtns(), bind.getMods());
    }
}
