/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2024 Polyfrost.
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

package org.polyfrost.oneconfig.internal.ui.hud.screens

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.compose.backend.PolyCompose
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.TextHud

class HudClipboardTest {
    private val provider = TestHud()
    private val single = SingleInstanceHud()

    @BeforeEach
    fun setUp() {
        PolyCompose.install()
        ConfigManager.active()
        HudManager.activeInstances.clear()
        HudManager.register(provider, single)
        // paste lays out only HUDs it can measure, which is every HUD while the editor is open
        HudManager.openEditor()
    }

    @AfterEach
    fun tearDown() {
        HudManager.closeEditor()
        HudManager.unregister(provider, true, true)
        HudManager.unregister(single, true, true)
        HudManager.activeInstances.clear()
    }

    @Test
    fun cutHudIsPastedBackWithItsSettings() {
        val hud = place(provider)
        hud.textColor = COLOR
        val clipboard = clipHuds(listOf(hud))
        HudManager.removeHud(hud, delete = true)

        val pasted = duplicateHudGroup(clipboard).single()
        assertTrue(pasted.isReal)
        assertTrue(pasted in HudManager.activeInstances)
        assertEquals(COLOR, pasted.textColor)
    }

    @Test
    fun singleInstanceHudIsOnlyPastedBackOnceCut() {
        val hud = place(single)
        hud.textColor = COLOR
        val clipboard = clipHuds(listOf(hud))
        assertTrue(duplicateHudGroup(clipboard).isEmpty(), "a single-instance HUD that still exists must not be pasted again")
        HudManager.removeHud(hud, delete = true)

        val pasted = duplicateHudGroup(clipboard).single()
        assertTrue(pasted.isReal)
        assertTrue(pasted in HudManager.activeInstances)
        assertEquals(COLOR, pasted.textColor)
    }

    private fun place(provider: Hud): Hud = provider.make().also {
        // nothing is drawn in tests, and paste needs a size to lay the clipboard out
        it.renderedW = 40f
        it.renderedH = 10f
        it.setAbsolutePosition(10f, 10f)
        HudManager.activeInstances.add(it)
    }

    private class TestHud : TextHud("test-clipboard", "Test Clipboard HUD", Hud.Category.INFO, "", "") {
        override fun getText() = "test"
    }

    private class SingleInstanceHud : TextHud("test-clipboard-single", "Test Single Clipboard HUD", Hud.Category.INFO, "", "") {
        override fun multipleInstancesAllowed() = false

        override fun getText() = "test"
    }

    private companion object {
        const val COLOR = 0xFF112233.toInt()
    }
}
