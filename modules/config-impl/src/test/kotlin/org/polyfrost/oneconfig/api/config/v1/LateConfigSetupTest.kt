package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch

class LateConfigSetupTest {

    // the options are read through reflection by the config system
    class LateConfig : Config(ID, "Late Config Setup", Category.QOL) {
        @Switch(title = "Flag") var flag: Boolean = true

        init {
            addAliases(*arrayOf("late"))
            addMigrationEntry("old", "flag")
        }
    }

    @Test
    fun constructorSetupAfterInitializeApplies() {
        // simulates a config created after ConfigManager.initialize() without draining other tests' pending configs
        val initialized = ConfigManager::class.java.getDeclaredField("initialized")
        initialized.isAccessible = true
        val was = initialized.getBoolean(null)
        initialized.setBoolean(null, true)
        try {
            val tree = LateConfig().tree
            assertNotNull(tree)
            assertEquals(listOf("late"), tree.getMetadata<Any>("aliases"))
            assertEquals(mapOf("old" to "flag"), tree.getMetadata<Any>("migrationMap"))
        } finally {
            initialized.setBoolean(null, was)
            ConfigManager.active().delete(ID)
        }
    }

    private companion object {

        private const val ID = "late_config_setup.json"
    }
}
