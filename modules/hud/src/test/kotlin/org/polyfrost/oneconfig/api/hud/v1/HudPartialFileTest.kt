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

import org.apache.logging.log4j.Level
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.core.LogEvent
import org.apache.logging.log4j.core.Logger
import org.apache.logging.log4j.core.appender.AbstractAppender
import org.apache.logging.log4j.core.config.Property
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.hud.v1.internal.HudFontResolver
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.Pair

class HudPartialFileTest {

    private val errors = CopyOnWriteArrayList<String>()
    private val appender = object : AbstractAppender("HudPartialFileTest", null, null, true, Property.EMPTY_ARRAY) {

        override fun append(event: LogEvent) {
            if (event.level == Level.ERROR || event.level == Level.FATAL) errors.add(event.message.formattedMessage)
        }
    }

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        reset()
        appender.start()
        (LogManager.getLogger("OneConfig/HUD") as Logger).addAppender(appender)
    }

    @AfterEach
    fun tearDown() {
        (LogManager.getLogger("OneConfig/HUD") as Logger).removeAppender(appender)
        appender.stop()
        HudManager.unregister(PartialHud(), true, false)
        reset()
    }

    // mods like VanillaHUD migrate their own settings by writing a file without hudClass for a
    // HUD that does not exist yet, so that the HUD picks up those settings when it is first made
    @Test
    fun fileWithoutHudClassIsAdoptedWithoutErrors() {
        val file = ConfigManager.active().folder.resolve(ID)
        Files.createDirectories(file.parent)
        Files.write(file, "{\"hidden\": true}".toByteArray(StandardCharsets.UTF_8))
        HudManager.register(PartialHud())

        HudManager.initialize()

        val huds = HudManager.getHudsOfType(PartialHud::class.java)
        assertEquals(1, huds.size)
        assertTrue(huds[0].hidden, "the migrated value should be adopted by the new HUD")
        assertEquals(emptyList<Any>(), errors)
    }

    @Test
    fun fontUsedForAFontFamilyIsNotSaved() {
        HudFonts.override = HudFontResolver { _, _, _ -> "nunito" }
        try {
            val file = ConfigManager.active().folder.resolve(ID)
            Files.createDirectories(file.parent)
            Files.write(file, "{\"font\": \"Minecraft\", \"fontFamily\": \"Nunito\"}".toByteArray(StandardCharsets.UTF_8))
            HudManager.register(PartialHud())
            HudManager.initialize()

            val hud = HudManager.getHudsOfType(PartialHud::class.java).single()
            assertEquals(Font.Poppins, hud.font)
            assertEquals(Font.Minecraft, requireNotNull(hud.tree).getProp("font")?.get())
        } finally {
            HudFonts.override = null
        }
    }

    class PartialHud : TextHud("test-partial.json", "Test Partial HUD", Hud.Category.INFO, "", "") {

        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(10f, 10f)

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "test"
    }

    private companion object {
        private const val ID = "huds/test-partial.json"

        private fun reset() {
            HudManager.activeInstances.clear()
            knownProviders().clear()
            set("registryTree", null)
            set("init", false)
            val folder = ConfigManager.active().folder
            Files.deleteIfExists(folder.resolve(ID))
            Files.deleteIfExists(folder.resolve("hud-registry.json"))
            ConfigManager.active().delete("hud-registry.json")
            ConfigManager.active().delete(ID)
        }

        @Suppress("UNCHECKED_CAST") // the field is declared as a Set
        @JvmStatic
        private fun knownProviders(): MutableSet<String> {
            val f = HudManager::class.java.getDeclaredField("knownProviders")
            f.isAccessible = true
            return f.get(HudManager) as MutableSet<String>
        }

        private fun set(name: String, value: Any?) {
            val f = HudManager::class.java.getDeclaredField(name)
            f.isAccessible = true
            f.set(HudManager, value)
        }
    }
}
