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

@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.Composable
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.size
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import java.nio.file.Files

class HudCreationTest {

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        wipeHudState()
    }

    @AfterEach
    fun tearDown() {
        HudManager.unregister(PinHud(), removeActiveInstances = true, delete = true)
        HudManager.unregister(OnlyHud(), removeActiveInstances = true, delete = true)
        HudManager.unregister(BoxHud(), removeActiveInstances = true, delete = true)
        wipeHudState()
    }

    @Test
    fun createdHudKeepsItsSetupAfterARestart() {
        HudManager.register(PinHud())
        launch()

        val hud = HudManager.createHud(PinHud::class.java) {
            assertFalse(it in HudManager.activeInstances, "setup runs before the HUD is shown")
            it.pinned = "shopping"
            it.setAbsolutePosition(120f, 80f)
        }
        assertSame(hud, HudManager.activeInstances.single())
        assertFalse(requireNotNull(hud).hasBeenMoved, "the player has not moved it")

        launch()
        val loaded = HudManager.getHudsOfType(PinHud::class.java).single()
        assertEquals("shopping", loaded.pinned)
        assertEquals(120f, loaded.x, 0.01f)
        assertEquals(80f, loaded.y, 0.01f)
    }

    @Test
    fun createdHudStaysWhereSetupPutItOnceItsSizeIsKnown() {
        HudManager.register(BoxHud())
        launch()

        val hud = requireNotNull(HudManager.createHud(BoxHud::class.java) { it.setAbsolutePosition(700f, 400f) })
        assertEquals(40f, hud.renderedW)
        assertEquals(700f, hud.x, 0.5f)
        assertEquals(400f, hud.y, 0.5f)

        launch()
        val loaded = HudManager.getHudsOfType(BoxHud::class.java).single()
        loaded.renderedW = 40f
        loaded.renderedH = 10f
        assertEquals(700f, loaded.x, 0.5f)
        assertEquals(400f, loaded.y, 0.5f)
    }

    @Test
    fun createdHudKeepsItsDistanceFromAnEdge() {
        HudManager.register(BoxHud())
        launch()

        val hud = requireNotNull(
            HudManager.createHud(BoxHud::class.java) {
                it.section = Section.TopRight
                it.relativeX = 10f
                it.relativeY = 20f
            },
        )

        assertEquals(HudManager.guiScreenWidth - 10f - 40f, hud.x, 0.5f)
        assertEquals(20f, hud.y, 0.5f)
    }

    @Test
    fun removedHudStaysAwayAfterARestart() {
        HudManager.register(PinHud())
        launch()

        HudManager.removeHud(requireNotNull(HudManager.createHud(PinHud::class.java)), delete = true)

        launch()
        assertTrue(HudManager.activeInstances.isEmpty())
    }

    @Test
    fun aHudWhichAllowsOneInstanceIsCreatedOnce() {
        HudManager.register(OnlyHud())
        launch()

        val hud = requireNotNull(HudManager.createHud(OnlyHud::class.java))
        assertNull(HudManager.createHud(OnlyHud::class.java))

        HudManager.removeHud(hud, delete = true)
        assertNotNull(HudManager.createHud(OnlyHud::class.java), "it can be added again once it is gone")
    }

    @Test
    fun failedSetupLeavesNothingBehind() {
        HudManager.register(PinHud(), OnlyHud())
        launch()

        for (type in listOf(PinHud::class.java, OnlyHud::class.java)) {
            assertThrows(IllegalStateException::class.java) { HudManager.createHud(type) { error("broken setup") } }
        }

        assertTrue(HudManager.activeInstances.isEmpty())
        assertTrue(savedHuds().isEmpty(), "no file may bring a half set up HUD back")
        assertNotNull(HudManager.createHud(OnlyHud::class.java), "the next try starts over")
    }

    @Test
    fun failedSetupKeepsSettingsSavedEarlier() {
        val file = ConfigManager.active().folder.resolve("huds/test-creation-only")
        Files.createDirectories(file.parent)
        Files.write(file, "textScale: 2.0\n".toByteArray())
        HudManager.register(OnlyHud())
        launch()

        assertThrows(IllegalStateException::class.java) { HudManager.createHud(OnlyHud::class.java) { error("broken setup") } }

        assertEquals("textScale: 2.0\n", String(Files.readAllBytes(file)))
    }

    @Test
    fun hudsAreNotCreatedBeforeTheyAreLoaded() {
        HudManager.register(PinHud())

        assertFalse(HudManager.isLoaded)
        assertThrows(IllegalStateException::class.java) { HudManager.createHud(PinHud::class.java) }

        launch()
        assertTrue(HudManager.isLoaded)
    }

    @Test
    fun unregisteredTypeIsNotCreated() {
        launch()

        assertNull(HudManager.createHud(PinHud::class.java))
    }

    @Test
    fun hudCreatedRightAfterRegisteringSurvivesTheReloadThatFollows() {
        launch()
        HudManager.register(PinHud())

        val hud = HudManager.createHud(PinHud::class.java)
        nextFrame()

        assertSame(hud, HudManager.activeInstances.single())
    }

    class PinHud : TextHud("test-creation", "Test Creation HUD", Category.INFO, "", "") {
        @Text(title = "Pinned")
        var pinned = ""

        public override fun getText(): String = "test"
    }

    class BoxHud : Hud("test-creation-box", "Test Creation Box HUD", Category.INFO) {
        @Composable
        override fun Content() {
            NodeBox(PolyModifier.size(40f, 10f)) {}
        }

        override fun update(): Boolean = false
    }

    class OnlyHud : TextHud("test-creation-only", "Test Creation Single HUD", Category.INFO, "", "") {
        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "test"
    }

    private companion object {
        fun launch() {
            HudManager.activeInstances.clear()
            for (id in trackedHudTrees()) ConfigManager.active().unregister(id)
            resetManager()
            for (provider in HudManager.providers()) set(provider, "tree", null)
            HudManager.initialize()
        }

        fun nextFrame() {
            HudManager::class.java.getDeclaredMethod("drainProfileReload").apply { isAccessible = true }.invoke(HudManager)
        }

        fun wipeHudState() {
            HudManager.activeInstances.clear()
            resetManager()
            val manager = ConfigManager.active()
            for (id in trackedHudTrees()) manager.delete(id)
            manager.delete("hud-registry.json")
            manager.folder.resolve("huds").toFile().deleteRecursively()
            Files.deleteIfExists(manager.folder.resolve("hud-registry.json"))
        }

        fun savedHuds(): List<String> =
            ConfigManager.active().folder.resolve("huds").toFile().walk().filter { it.isFile }.map { it.name }.toList()

        private fun trackedHudTrees(): List<String> =
            ConfigManager.active().trees().mapNotNull { it.id }.filter { it.startsWith("huds") }

        private fun resetManager() {
            (get(HudManager, "knownProviders") as MutableSet<*>).clear()
            set(HudManager, "registryTree", null)
            set(HudManager, "init", false)
        }

        private fun field(owner: Any, name: String) = generateSequence<Class<*>>(owner.javaClass) { it.superclass }
            .firstNotNullOf { cls -> cls.declaredFields.firstOrNull { it.name == name } }
            .apply { isAccessible = true }

        private fun get(owner: Any, name: String): Any? = field(owner, name).get(owner)

        private fun set(owner: Any, name: String, value: Any?) = field(owner, name).set(owner, value)
    }
}
