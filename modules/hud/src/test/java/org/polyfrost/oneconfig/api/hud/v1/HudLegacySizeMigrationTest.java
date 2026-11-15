package org.polyfrost.oneconfig.api.hud.v1;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudLegacySizeMigrationTest {
    static class SizeMigHud extends TextHud {
        SizeMigHud() { super("legacy-size-hud", "Legacy Size Hud", Hud.Category.getINFO(), "", ""); }
        @Override public boolean showByDefault() { return true; }
        @Override public boolean multipleInstancesAllowed() { return false; }
        @Override public boolean deletable() { return false; }
        @Override public String getText() { return "hi"; }
    }

    private SizeMigHud provider;

    @BeforeEach
    void setUp() throws Exception {
        ConfigManager.active();
        ConfigManager.openProfile("");
        provider = new SizeMigHud();
        HudManager.register(provider);
        HudRestartSupport.resetManager();
    }

    @AfterEach
    void removeHud() throws Exception {
        HudManager.INSTANCE.unregister(provider, true, true);
        Path folder = ConfigManager.active().getFolder().resolve("huds");
        try (Stream<Path> s = Files.walk(folder)) {
            for (Path file : s.filter(Files::isRegularFile).filter(p -> p.getFileName().toString().contains("legacy-size-hud")).collect(Collectors.toList())) {
                Files.delete(file);
            }
        }
    }

    private static void writeLegacySize() throws Exception {
        Path file = HudRestartSupport.hudFile("legacy-size-hud");
        List<String> out = new ArrayList<>();
        for (String line : Files.readAllLines(file)) {
            String t = line.trim();
            if (t.startsWith("minW:") || t.startsWith("maxW:") || t.startsWith("minH:") || t.startsWith("maxH:")
                    || t.startsWith("staticW:") || t.startsWith("staticH:")) continue;
            out.add(line);
        }
        out.add("staticWidth: true");
        out.add("staticW: 120");
        out.add("staticH: 30");
        Files.write(file, out);
    }

    @Test
    void anOldFixedSizeIsMigratedWhenTheHudLoads() throws Exception {
        HudManager.INSTANCE.initialize();
        ConfigManager.active().saveAll();
        writeLegacySize();

        HudRestartSupport.relaunch();

        Hud hud = HudManager.INSTANCE.getHudsOfType(SizeMigHud.class).get(0);
        assertEquals(120f, hud.getMinW(), 0.001f);
        assertEquals(120f, hud.getMaxW(), 0.001f);
        assertEquals(30f, hud.getMinH(), 0.001f);
        assertEquals(30f, hud.getMaxH(), 0.001f);
    }

    @Test
    void aMigratedSizeIsSavedWithTheHud() throws Exception {
        HudManager.INSTANCE.initialize();
        ConfigManager.active().saveAll();
        writeLegacySize();

        HudRestartSupport.relaunch();

        String saved = new String(Files.readAllBytes(HudRestartSupport.hudFile("legacy-size-hud")), StandardCharsets.UTF_8);
        assertTrue(saved.contains("minW: 120.0"), saved);
    }

    @Test
    void anOldFixedSizeIsMigratedWhenStoredValuesAreLoadedIntoAFreshHud() throws Exception {
        HudManager.INSTANCE.initialize();
        ConfigManager.active().saveAll();
        writeLegacySize();

        HudRestartSupport.resetManager();
        Hud fresh = provider.build$hud(null);
        fresh.loadStoredValues$hud();

        assertEquals(120f, fresh.getMinW(), 0.001f);
        assertEquals(30f, fresh.getMaxH(), 0.001f);
    }
}
