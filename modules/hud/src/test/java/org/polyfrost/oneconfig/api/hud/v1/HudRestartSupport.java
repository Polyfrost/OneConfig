package org.polyfrost.oneconfig.api.hud.v1;

import org.polyfrost.oneconfig.api.config.v1.ConfigManager;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Drops what {@link HudManager} holds in memory so a test can load HUDs from their files as a restarted game would. */
final class HudRestartSupport {
    private HudRestartSupport() {}

    static void resetManager() throws Exception {
        HudManager.INSTANCE.getActiveInstances().clear();
        set("registryTree", null);
        set("init", false);
        for (Hud p : new ArrayList<>(HudManager.INSTANCE.providers())) {
            Field f = findField(p.getClass(), "tree");
            f.setAccessible(true);
            f.set(p, null);
        }
    }

    static void relaunch() throws Exception {
        resetManager();
        HudManager.INSTANCE.initialize();
    }

    static Path hudFile(String idFragment) throws Exception {
        List<Path> hits = hudFiles(idFragment);
        assertEquals(1, hits.size(), "expected exactly one saved " + idFragment + " config");
        return hits.get(0);
    }

    static List<Path> hudFiles(String idFragment) throws Exception {
        Path folder = ConfigManager.active().getFolder().resolve("huds");
        try (Stream<Path> s = Files.walk(folder)) {
            return s.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().contains(idFragment))
                    .collect(Collectors.toList());
        }
    }

    private static void set(String name, Object v) throws Exception {
        Field f = HudManager.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(HudManager.INSTANCE, v);
    }

    private static Field findField(Class<?> cls, String name) throws Exception {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try { return c.getDeclaredField(name); } catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(name + " not found on " + cls);
    }
}
