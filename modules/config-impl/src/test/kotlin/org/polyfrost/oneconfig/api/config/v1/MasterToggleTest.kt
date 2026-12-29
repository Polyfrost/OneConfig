package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.Accordion
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import java.nio.file.Files
import java.nio.file.Path

class MasterToggleTest {

    // the options are read through reflection by the config system
    class MasterConfig : Config("master_toggle_test.json", "Master Toggle", Category.QOL) {

        @Accordion(title = "Nested")
        object Nested {
            @Switch(title = "Inner") @JvmField var inner: Boolean = true
        }

        var initialized: Int = 0

        init {
            disableAllUnless("modEnabled")
        }

        override fun onInitialized(tree: Tree) {
            initialized++
        }

        companion object {
            @Switch(title = "Enabled") @JvmField var modEnabled: Boolean = false
            @Switch(title = "Top") @JvmField var top: Boolean = true
        }
    }

    // the options are read through reflection by the config system
    class SetupConfig(legacy: Path) : Config("setup_replay_test.json", "Setup Replay", Category.QOL) {

        var fired: Int = 0

        init {
            hideIf("hidden") { true }
            addCallback("hidden") {
            }
            loadFrom(legacy)
        }

        override fun initialize(byConfigManager: Boolean) {
            super.initialize(byConfigManager)
            if (tree == null) return
            addCallback("migrated") { fired++ }
        }

        companion object {
            @Switch(title = "Hidden") @JvmField var hidden: Boolean = true
            @Text(title = "Migrated") @JvmField var migrated: String = "default"
        }
    }

    // the options are read through reflection by the config system
    class AnnotatedConfig : Config("master_toggle_annotation_test.json", "Master Toggle Annotation", Category.QOL) {

        @Accordion(title = "Nested")
        object Nested {
            @MasterToggle @Switch(title = "Nested toggle") @JvmField var nestedToggle: Boolean = true
        }

        companion object {
            @MasterToggle @JvmField var active: Boolean = true
            @Switch(title = "Other") @JvmField var other: Boolean = true
        }
    }

    // the options are read through reflection by the config system
    class WrongTypeConfig : Config("master_toggle_wrong_type_test.json", "Master Toggle Wrong Type", Category.QOL) {

        companion object {
            @MasterToggle @JvmField var active: String = "yes"
        }
    }

    @Test
    fun masterToggleAnnotationMakesAHiddenOption() {
        val config = AnnotatedConfig()
        config.preload()
        for (id in arrayOf("active", "Nested.nestedToggle")) {
            val toggle = config.getProperty(id)
            assertEquals(true, toggle.getMetadata<Any>("masterToggle"))
            assertEquals(true, toggle.getMetadata<Any>("hidden"))
        }
        assertNull(config.getProperty("other").getMetadata<Any>("masterToggle"))
    }

    @Test
    fun masterToggleAnnotationRejectsNonBooleans() {
        assertThrows(RuntimeException::class.java) { WrongTypeConfig().preload() }
    }

    @Test
    fun masterToggleDisablesNestedOptionsOnce() {
        val config = MasterConfig()
        config.preload()
        config.initialize(false)
        assertState(config, 1)

        ConfigManager.createProfile(PROFILE)
        try {
            assertState(config, 2)
        } finally {
            ConfigManager.openProfile("")
            ConfigManager.deleteProfile(PROFILE)
        }
    }

    @Test
    fun constructorSetupSurvivesProfileSwitchButMigrationRunsOnce() {
        val legacy = Files.createTempFile("setup_replay_legacy", ".json")
        Files.writeString(legacy, "{ \"migrated\": \"first\" }")
        val stored = ConfigManager.active().folder.resolve("setup_replay_test.json")
        Files.deleteIfExists(stored)
        val config = SetupConfig(legacy)
        config.preload()
        assertEquals("first", config.getProperty("migrated").get())
        Files.writeString(legacy, "{ \"migrated\": \"second\" }")

        assertSetupAppliedOnce(config)
        ConfigManager.createProfile(PROFILE + "-setup")
        try {
            assertSetupAppliedOnce(config)
            assertNotEquals("second", config.getProperty("migrated").get())
            ConfigManager.openProfile("")
            assertSetupAppliedOnce(config)
        } finally {
            ConfigManager.openProfile("")
            ConfigManager.deleteProfile(PROFILE + "-setup")
            Files.deleteIfExists(legacy)
            Files.deleteIfExists(stored)
        }
    }

    private companion object {
        private fun callbacksOf(property: Property<*>): Collection<*> {
            val field = Property::class.java.getDeclaredField("callbacks")
            field.isAccessible = true
            return field.get(property) as Collection<*>
        }


        private const val PROFILE = "master-toggle-test"

        private fun assertSetupAppliedOnce(config: SetupConfig) {
            val hidden = config.getProperty("hidden")
            assertEquals(Property.Display.HIDDEN, hidden.display)
            assertEquals(1, callbacksOf(hidden).size, "constructor setup must be replayed onto the rebuilt tree")
            val before = config.fired
            config.getProperty("migrated").setAs("set " + before)
            assertEquals(before + 1, config.fired, "setup from an initialize() override must not also be replayed")
        }

        private fun assertState(config: MasterConfig, initialized: Int) {
            assertEquals(initialized, config.initialized)
            val toggle = config.getProperty("modEnabled")
            assertEquals(Property.Display.SHOWN, toggle.display)
            assertEquals(Property.Display.DISABLED, config.getProperty("top").display)
            assertEquals(Property.Display.DISABLED, config.getProperty("Nested.inner").display)
            assertEquals(2, callbacksOf(toggle).size)
            toggle.setAs(true)
            assertEquals(Property.Display.SHOWN, config.getProperty("Nested.inner").display)
            toggle.setAs(false)
        }
    }
}
