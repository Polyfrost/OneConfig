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

package org.polyfrost.oneconfig.internal.ui.hud.screens.sections

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.backend.PolyCompose
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.TextHud

class ShadowModeTest {
    private val providers = mutableListOf<Hud>()
    private val placed = mutableListOf<Hud>()

    @AfterEach
    fun tearDown() {
        placed.forEach { HudManager.removeHud(it, delete = true) }
        providers.forEach { HudManager.unregister(it, true, true) }
    }

    @Test
    fun `a transparent shadow color goes back to the HUD's default`() {
        val hud = place(TestHud(VISIBLE))
        hud.shadowColor = 0x00FF0000
        hud.showShadow = true
        applyShadowMode(hud, ShadowMode.Off)
        assertFalse(hud.showShadow)
        assertEquals(0x00FF0000, hud.shadowColor)
        applyShadowMode(hud, ShadowMode.Full)
        assertTrue(hud.showShadow)
        assertTrue(hud.fullShadow)
        assertEquals(VISIBLE, hud.shadowColor)
    }

    @Test
    fun `a transparent default still ends up visible`() {
        val hud = place(TestHud(0))
        hud.fullShadow = true
        applyShadowMode(hud, ShadowMode.Normal)
        assertTrue(hud.showShadow)
        assertFalse(hud.fullShadow)
        assertEquals(0x40000000, hud.shadowColor)
    }

    @Test
    fun `a visible shadow color is kept`() {
        val hud = place(TestHud(VISIBLE))
        hud.shadowColor = 0x01FF0000
        applyShadowMode(hud, ShadowMode.Normal)
        assertEquals(0x01FF0000, hud.shadowColor)
    }

    private fun place(provider: TestHud): Hud {
        PolyCompose.install()
        ConfigManager.active()
        HudManager.register(provider)
        providers.add(provider)
        return provider.make().also(placed::add)
    }

    private class TestHud(color: Int) : TextHud("test-shadow-mode", "Test Shadow Mode HUD", Hud.Category.INFO, "", "") {
        init {
            shadowColor = color
        }

        override fun getText() = "test"
    }

    private companion object {
        const val VISIBLE = 0xFF112233.toInt()
    }
}
