package org.polyfrost.oneconfig.internal.ui.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.ui.v1.ModToggles
import java.nio.charset.StandardCharsets
import java.nio.file.Files

class ModToggleStoreTest {
    @Test
    fun aModKeptOnForThisRunStaysOffOnDisk() {
        val profile = ConfigManager.activeProfile()
        val file = ConfigManager.profileDir(profile).resolve("disabled-mods")
        Files.createDirectories(file.parent)
        Files.write(file, "storekept\nstoreother".toByteArray(StandardCharsets.UTF_8))

        val loaded = ModToggleStore.load()
        ModToggles.replaceDisabled { live ->
            val next = HashSet<String>(live)
            next.addAll(loaded)
            next
        }
        assertFalse(ModToggles.isEnabled("storekept"))

        ModToggleStore.keepEnabled("storekept")
        assertTrue(ModToggles.isEnabled("storekept"))
        assertFalse(ModToggles.isEnabled("storeother"))

        ModToggleStore.save(setOf("storeother", "storethird"))
        ModToggleStore.onProfileSaving(profile)

        val onDisk = HashSet<String>(Files.readAllLines(file, StandardCharsets.UTF_8))
        assertEquals(setOf("storekept", "storeother", "storethird"), onDisk)
    }
}
