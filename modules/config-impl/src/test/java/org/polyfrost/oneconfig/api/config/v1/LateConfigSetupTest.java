package org.polyfrost.oneconfig.api.config.v1;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class LateConfigSetupTest {

    private static final String ID = "late_config_setup.json";

    // the options are read through reflection by the config system
    @SuppressWarnings("unused")
    public static class LateConfig extends Config {
        @Switch(title = "Flag")
        public boolean flag = true;

        LateConfig() {
            super(ID, "Late Config Setup", Category.QOL);
            addAliases(new String[]{"late"});
            addMigrationEntry("old", "flag");
        }
    }

    @Test
    void constructorSetupAfterInitializeApplies() throws Exception {
        // simulates a config created after ConfigManager.initialize() without draining other tests' pending configs
        Field initialized = ConfigManager.class.getDeclaredField("initialized");
        initialized.setAccessible(true);
        boolean was = initialized.getBoolean(null);
        initialized.setBoolean(null, true);
        try {
            Tree tree = new LateConfig().getTree();
            assertNotNull(tree);
            assertEquals(List.of("late"), tree.getMetadata("aliases"));
            assertEquals(Map.of("old", "flag"), tree.getMetadata("migrationMap"));
        } finally {
            initialized.setBoolean(null, was);
            ConfigManager.active().delete(ID);
        }
    }
}
