package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator

class CompatTreeRebuildTest {

    class ModConfig {
        var bar: String = "default"
    }

    private var disk = "default"
    private var unpatched = ModConfig()
    private var patched = ModConfig()

    private fun save() {
        disk = unpatched.bar
        patched = ModConfig()
        patched.bar = unpatched.bar
    }

    private fun reload() {
        unpatched = ModConfig()
        unpatched.bar = disk
        patched = ModConfig()
        patched.bar = disk
    }

    private fun openConfigScreen() {
        val captured = unpatched
        val tree = Tree.tree(TREE_ID)
        val bar = Properties.functional(
                { captured.bar }, { v -> captured.bar = v }, "bar", "Bar", "", String::class.java
        )
        bar.addMetadata("default", "default")
        tree.put(bar)
        tree.addMetadata("custom_save", Runnable { save() })
        CompatSnapshots.register(tree)
    }

    private fun setThroughOneConfigUi(value: String) {
        ConfigManager.active().get(TREE_ID)?.getProp("bar")?.setAs(value)
        ConfigManager.active().save(TREE_ID)
    }

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        ConfigManager.openProfile("")
        cleanup()
    }

    @AfterEach
    fun tearDown() {
        ConfigManager.openProfile("")
        cleanup()
    }

    private fun cleanup() {
        val dir = ConfigManager.PROFILES_DIR.resolve(PROFILE)
        if (Files.isDirectory(dir)) {
            Files.walk(dir).use { s ->
                for (p in s.sorted(Comparator.reverseOrder<Path>()).toArray({ size -> arrayOfNulls<Path>(size) })) Files.deleteIfExists(p)
            }
        }
        Files.deleteIfExists(ConfigManager.profileDir("").resolve("compat-snapshots.json"))
        Files.deleteIfExists(ConfigManager.profileDir("").resolve("compat-baseline.json"))
    }

    @Test
    fun profilesStillApplyAfterTheModReplacesItsConfigInstance() {
        openConfigScreen()
        setThroughOneConfigUi("root")

        ConfigManager.createProfile(PROFILE)
        setThroughOneConfigUi("profile")
        ConfigManager.openProfile("")
        assertEquals("root", patched.bar, "root value before the reload")

        reload()
        openConfigScreen()

        ConfigManager.openProfile(PROFILE)
        assertEquals("profile", patched.bar, "the profile value must reach the mod's live config")

        ConfigManager.openProfile("")
        assertEquals("root", patched.bar, "and switching back must restore the root value")
    }

    private companion object {
        private const val PROFILE = "oc_compat_rebuild_test"
        private const val TREE_ID = "compat_rebuild_test"
    }
}
