package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import java.nio.file.Files

class ConstructorSetupDeferralTest {

    // the options are read through reflection by the config system
    class EagerInstanceConfig : Config(ID, "Constructor Setup Deferral", Category.QOL) {

        init {
            addDependency("cleaner", null) { if (disable) Property.Display.DISABLED else Property.Display.SHOWN }
        }

        companion object {
            val INSTANCE: EagerInstanceConfig = EagerInstanceConfig()

            @Switch(title = "Disable") @JvmField var disable: Boolean = false
            @Switch(title = "Cleaner") @JvmField var cleaner: Boolean = true
        }
    }

    @Test
    fun constructorSetupKeepsCodeDefaultsAndStoredValues() {
        val dir = ConfigManager.active().folder
        Files.createDirectories(dir)
        val file = dir.resolve(ID)
        Files.writeString(file, "{ \"disable\": true, \"cleaner\": false }")

        try {
            val config = EagerInstanceConfig.INSTANCE
            assertNull(config.tree)
            config.preload()

            val cleaner = config.getProperty("cleaner")
            assertEquals(true, cleaner.getMetadata<Any>("default"), "code default must survive the constructor")
            assertEquals(false, config.getProperty("disable").getMetadata<Any>("default"))

            assertTrue(EagerInstanceConfig.disable)
            assertFalse(EagerInstanceConfig.cleaner)

            assertEquals(Property.Display.DISABLED, cleaner.display)
        } finally {
            Files.deleteIfExists(file)
        }
    }

    private companion object {

        private const val ID = "ctor_setup_deferral.json"
    }
}
