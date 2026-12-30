/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.Pair

class HudDeletionPersistenceTest {

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        wipeHudState()
    }

    @AfterEach
    fun tearDown() {
        HudManager.unregister(TestHud(), true, false)
        HudManager.unregister(UndeletableHud(), true, false)
        HudManager.unregister(SingleInstanceHud(), true, false)
        wipeHudState()
    }

    @Test
    fun deletedHudDoesNotComeBackOnNextLaunch() {
        HudManager.register(TestHud())

        launch()
        assertEquals(1, instancesOfTestHud(), "provider with a default position should be given an instance on first launch")

        val instance = HudManager.getHudsOfType(TestHud::class.java)[0]
        HudManager.removeHud(instance, true)
        assertEquals(0, instancesOfTestHud(), "deleting should drop the instance")

        launch()
        assertEquals(0, instancesOfTestHud(), "a deleted HUD must not be re-created on the next launch")
    }

    @Test
    fun hudSavedToDiskIsStillLoadedOnNextLaunch() {
        HudManager.register(TestHud())

        launch()
        assertEquals(1, instancesOfTestHud())

        launch()
        assertEquals(1, instancesOfTestHud(), "an existing HUD should be loaded back from disk")
    }

    @Test
    fun undeletableHudIsRestoredWhenItsConfigGoesMissing() {
        HudManager.register(UndeletableHud())

        launch()
        assertEquals(1, instancesOf(UndeletableHud::class.java))

        // simulate a lost config where the tree is gone but the registry still remembers
        // the provider was given its instance
        val instance = HudManager.getHudsOfType(UndeletableHud::class.java)[0]
        ConfigManager.active().delete(instance.tree.id)

        launch()
        assertEquals(1, instancesOf(UndeletableHud::class.java),
                "a HUD the user cannot delete must be restored, not left in the HUD library")
    }

    @Test
    fun undeletableHudKeepsItsConfigWhenDeletionIsRequested() {
        HudManager.register(UndeletableHud())

        launch()
        val instance = HudManager.getHudsOfType(UndeletableHud::class.java)[0]
        val id = instance.tree.id
        HudManager.removeHud(instance, true)
        ConfigManager.active().saveAll()

        assertEquals(true, Files.exists(ConfigManager.active().folder.resolve(id)),
                "the config of a HUD the user cannot delete must survive a delete request")
    }

    @Test
    fun deletedSingleInstanceHudCanBeAddedAgainWithoutRestarting() {
        HudManager.register(SingleInstanceHud())

        launch()
        val instance = HudManager.getHudsOfType(SingleInstanceHud::class.java)[0]
        HudManager.removeHud(instance, true)
        assertEquals(0, instancesOf(SingleInstanceHud::class.java))

        // a single-instance provider is its own instance so deleting it must hand the provider
        // back to the HUD library in a state where it can be made again
        val provider = requireNotNull(HudManager.getProvider(SingleInstanceHud::class.java))
        val remade = provider.make(null)
        HudManager.activeInstances.add(remade)
        assertEquals(1, instancesOf(SingleInstanceHud::class.java),
                "a deleted single-instance HUD must be re-creatable from the HUD library")
    }

    @Test
    fun readdedSingleInstanceHudStartsFromItsDefaults() {
        HudManager.register(SingleInstanceHud())

        launch()
        val instance = HudManager.getHudsOfType(SingleInstanceHud::class.java)[0]
        val defaultColor = instance.bgColor
        instance.bgColor = 0xFFFF0000.toInt()
        HudManager.removeHud(instance, true)

        val remade = requireNotNull(HudManager.getProvider(SingleInstanceHud::class.java)?.make(null))
        assertEquals(defaultColor, remade.bgColor, "a re-added HUD must not keep the deleted one's settings")
        val captured = remade.tree.getProp("bgColor")?.getMetadata<Any>("default")
        assertEquals(defaultColor as Any, captured, "reset to default must go back to the code default")
    }

    @Test
    fun addingAndDeletingAHudDoNotWaitForASlowDisk() {
        HudManager.register(TestHud())
        launch()
        val manager = ConfigManager.active()
        manager.saveAll()
        val old = HudManager.getHudsOfType(TestHud::class.java)[0]
        val oldFile = manager.folder.resolve(old.tree.id)
        val backend = ConfigManager::class.java.getDeclaredField("backend").apply { isAccessible = true }.get(manager)

        val blocked = CountDownLatch(1)
        val done = CountDownLatch(1)
        val disk = Thread {
            synchronized(backend) {
                blocked.countDown()
                done.await(SLOW_WRITE_MS, TimeUnit.MILLISECONDS)
            }
        }
        disk.start()
        blocked.await()
        val start = System.nanoTime()
        val added = TestHud().make(null)
        added.registerTree()
        HudManager.removeHud(old, true)
        val took = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
        val waiting = Files.exists(oldFile)
        done.countDown()
        disk.join()

        assertTrue(took < SLOW_WRITE_MS / 2, "waited $took ms for the disk")
        assertTrue(waiting, "the file was deleted while the disk was busy")
        manager.saveAll()
        assertFalse(Files.exists(oldFile))
        assertTrue(Files.exists(manager.folder.resolve(added.tree.id)))
    }

    @Test
    fun newInstanceNeverTakesAnIdThatIsAlreadyUsed() {
        val manager = ConfigManager.active()
        for (n in 1000 until 9998) {
            val taken = Tree.tree("huds/" + n + "-test-deletion")
            taken.addMetadata(Backend.UI_ONLY_METADATA, true)
            manager.register(taken)
        }
        // HUDs whose provider is gone stay on disk without being registered
        val orphan = manager.folder.resolve("huds/9998-test-deletion")
        Files.createDirectories(orphan.parent)
        Files.write(orphan, "hudClass: removed.Hud\n".toByteArray(StandardCharsets.UTF_8))

        val made = TestHud().make(null)
        assertEquals("huds/9999-test-deletion", made.tree.id)
    }

    class TestHud : TextHud("test-deletion", "Test Deletion HUD", Hud.Category.INFO, "", "") {

        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(10f, 10f)

        override fun showByDefault(): Boolean = true

        public override fun getText(): String = "test"
    }

    class UndeletableHud : TextHud("test-undeletable", "Test Undeletable HUD", Hud.Category.INFO, "", "") {

        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(10f, 10f)

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        override fun deletable(): Boolean = false

        public override fun getText(): String = "test"
    }

    class SingleInstanceHud : TextHud("test-single-instance", "Test Single Instance HUD", Hud.Category.INFO, "", "") {

        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(10f, 10f)

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "test"
    }

    private companion object {

        private const val SLOW_WRITE_MS = 10_000L

        /**
         * Simulates a game restart by dropping everything HudManager holds in memory so the next
         * initialize() sees only what was persisted to disk
         */
        private fun launch() {
            HudManager.activeInstances.clear()
            knownProviders().clear()
            set("registryTree", null)
            set("init", false)
            for (provider in ArrayList<Hud>(HudManager.providers())) {
                set(provider, "tree", null)
            }
            HudManager.initialize()
        }

        private fun instancesOfTestHud(): Int = instancesOf(TestHud::class.java)

        private fun instancesOf(cls: Class<out Hud>): Int = HudManager.getHudsOfType(cls).size

        private fun wipeHudState() {
            ConfigManager.active().saveAll()
            HudManager.activeInstances.clear()
            knownProviders().clear()
            set("registryTree", null)
            set("init", false)
            val folder = ConfigManager.active().folder
            deleteRecursively(folder.resolve("huds"))
            Files.deleteIfExists(folder.resolve("hud-registry.json"))
            // the registry tree stays tracked by the backend across tests so drop it with the file
            ConfigManager.active().delete("hud-registry.json")
            for (id in trackedHudTrees()) ConfigManager.active().delete(id)
        }

        private fun trackedHudTrees(): Collection<String> {
            val out = ArrayList<String>()
            ConfigManager.active().trees().forEach { t ->
                val id = t.id
                if (id != null && id.startsWith("huds")) out.add(id)
            }
            return out
        }

        private fun deleteRecursively(path: Path) {
            if (!Files.exists(path)) return
            Files.walk(path).use { stream ->
                for (p in Iterable<Path>(stream.sorted(Comparator.reverseOrder<Path>())::iterator)) {
                    Files.deleteIfExists(p)
                }
            }
        }

        private fun set(name: String, value: Any?) {
            set(HudManager, name, value)
        }

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        @JvmStatic
        private fun knownProviders(): MutableSet<String> {
            val f = HudManager::class.java.getDeclaredField("knownProviders")
            f.isAccessible = true
            return f.get(HudManager) as MutableSet<String>
        }

        private fun set(owner: Any, name: String, value: Any?) {
            var cls: Class<*>? = owner.javaClass
            while (cls != null) {
                try {
                    val f = cls.getDeclaredField(name)
                    f.isAccessible = true
                    f.set(owner, value)
                    return
                } catch (_: NoSuchFieldException) {
                    cls = cls.superclass
                }
            }
            throw NoSuchFieldException(name)
        }
    }
}
