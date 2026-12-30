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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.TextHud

class ShownScaleTest {
    private fun hud(follows: Boolean, fixed: Float = 1f, scale: Float = 1f): Hud = TestHud().apply {
        useGuiScale = follows
        fixedGuiScale = fixed
        customScale = scale
    }

    @Test
    fun `a HUD shows the scale it has on screen`() {
        assertEquals(3f, shownScale(listOf(hud(false, fixed = 3f)), guiScale = 4f), 0.001f)
        assertEquals(2f, shownScale(listOf(hud(true, fixed = 3f)), guiScale = 2f), 0.001f)
    }

    @Test
    fun `HUDs with different bases show the largest scale on screen`() {
        val fixed = hud(false, fixed = 4f)
        val following = hud(true, scale = 1.5f)
        assertEquals(4f, shownScale(listOf(fixed, following), guiScale = 2f), 0.001f)
        assertEquals(6f, shownScale(listOf(fixed, following), guiScale = 4f), 0.001f)
    }

    @Test
    fun `scaling HUDs with different bases keeps their proportions`() {
        val fixed = hud(false, fixed = 4f)
        val following = hud(true, scale = 1.5f)
        val huds = listOf(fixed, following)
        setShownScale(huds, 2f, guiScale = 2f)
        assertEquals(2f, shownScale(huds, guiScale = 2f), 0.001f)
        assertEquals(0.5f, fixed.customScale, 0.001f)
        assertEquals(0.75f, following.customScale, 0.001f)
    }

    @Test
    fun `the range ends where the first HUD reaches its limit`() {
        val huds = listOf(hud(false, fixed = 4f), hud(true, scale = 2f))
        val range = shownScaleRange(huds, guiScale = 2f)
        assertEquals(1f, range.start, 0.001f)
        assertEquals(8f, range.endInclusive, 0.001f)
    }

    @Test
    fun `matching HUDs with different bases gives them one scale on screen`() {
        val fixed = hud(false, fixed = 3f)
        val following = hud(true)
        val huds = listOf(fixed, following)
        assertFalse(matchesShownScale(huds, 3f, guiScale = 2f), "the same stored scale is not the same size")

        matchShownScale(huds, 3f, guiScale = 2f)
        assertEquals(1f, fixed.customScale, 0.001f)
        assertEquals(1.5f, following.customScale, 0.001f)
        assertTrue(matchesShownScale(huds, 3f, guiScale = 2f))
    }

    @Test
    fun `matching stops at the scale range of each HUD`() {
        val large = hud(false, fixed = 4f, scale = 4f)
        val small = hud(true)
        val huds = listOf(large, small)
        matchShownScale(huds, 16f, guiScale = 1f)
        assertEquals(4f, large.customScale, 0.001f)
        assertEquals(4f, small.customScale, 0.001f)
        assertTrue(matchesShownScale(huds, 16f, guiScale = 1f))
    }

    @Test
    fun `following the GUI scale again returns to it`() {
        val hud = hud(true)
        setFollowGuiScale(hud, false, guiScale = 4f)
        assertEquals(4f, shownScale(listOf(hud), guiScale = 2f), 0.001f)

        setFollowGuiScale(hud, true, guiScale = 2f)
        assertEquals(1f, hud.customScale, 0.001f)
        assertEquals(2f, shownScale(listOf(hud), guiScale = 2f), 0.001f)
    }

    class TestHud : TextHud("test-shown-scale", "Test Shown Scale HUD", Hud.Category.INFO, "", "") {
        override var x: Float = 0f
        override var y: Float = 0f
        override val scaledWidth: Float get() = 10f
        override val scaledHeight: Float get() = 10f

        public override fun getText(): String = "test"
    }
}
