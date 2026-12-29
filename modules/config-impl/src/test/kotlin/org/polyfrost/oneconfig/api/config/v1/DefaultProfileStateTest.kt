package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.oneconfig.api.config.v1.migrate.ConfigMigrations
import java.nio.file.Files
import java.nio.file.Path

class DefaultProfileStateTest {
    private val tree = Tree.tree(CONFIG).put(Properties.simple("scale", "Scale", "", 1))

    @BeforeEach
    fun setUp() {
        ConfigManager.openProfile("")
        cleanUp()
        val root = ConfigManager.profileDir("")
        Files.writeString(root.resolve(CONFIG), """{ "scale": 4 }""")
        Files.writeString(root.resolve(DISABLED_MODS), "some-mod")
        // registered once for all tests, and each needs it to run again
        Files.deleteIfExists(root.resolve(ConfigMigrations.STORE_FILE))
        ConfigManager.openProfile("")
        ConfigManager.active().register(tree)
        assertEquals(8, scale(), "the migration must have run on the Default profile")
    }

    @AfterEach
    fun tearDown() {
        ConfigManager.openProfile("")
        cleanUp()
    }

    @Test
    fun anImportedDefaultProfileIsNotMigratedAgain(@TempDir dir: Path) {
        val archive = dir.resolve("$PROFILE.zip")
        ConfigManager.exportProfile("", archive)
        Files.createDirectories(ConfigManager.PROFILES_DIR)
        Files.copy(archive, ConfigManager.PROFILES_DIR.resolve("$PROFILE.zip"))
        ConfigManager.profiles()

        ConfigManager.openProfile(PROFILE)

        assertStateKept()
    }

    @Test
    fun aClonedDefaultProfileIsNotMigratedAgain() {
        ConfigManager.cloneProfile("", PROFILE)

        assertStateKept()
    }

    private fun assertStateKept() {
        assertEquals(8, scale())
        assertEquals("some-mod", ConfigManager.profileDir(PROFILE).resolve(DISABLED_MODS).let { if (Files.exists(it)) Files.readString(it) else null })
    }

    private fun scale(): Any? = tree.getProp("scale").get()

    private fun cleanUp() {
        ConfigManager.active().unregister(CONFIG)
        if (PROFILE in ConfigManager.profiles()) ConfigManager.deleteProfile(PROFILE)
        val root = ConfigManager.profileDir("")
        for (name in listOf(CONFIG, DISABLED_MODS)) Files.deleteIfExists(root.resolve(name))
        Files.deleteIfExists(ConfigManager.PROFILES_DIR.resolve("$PROFILE.zip"))
    }

    private companion object {
        private const val PROFILE = "oc_test_default_state"
        private const val CONFIG = "default_state_test.json"
        private const val DISABLED_MODS = "disabled-mods"

        init {
            ConfigMigrations.register("default-state-test", 1) {
                editJson(CONFIG) { this["scale"] = (this["scale"] as Number).toInt() * 2 }
            }
        }
    }
}
