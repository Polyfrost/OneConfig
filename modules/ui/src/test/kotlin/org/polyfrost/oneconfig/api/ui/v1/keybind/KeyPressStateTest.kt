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

package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KeyPressStateTest {

    @Test
    fun heldIsActiveOnlyWhileDown() {
        val state = KeyPressState()
        assertTrue(state.input(true, KeyPressMode.Held, THRESHOLD_MS, 0L))
        assertTrue(state.active)
        assertFalse(state.input(true, KeyPressMode.Held, THRESHOLD_MS, 10L * MS))
        assertTrue(state.input(false, KeyPressMode.Held, THRESHOLD_MS, 20L * MS))
        assertFalse(state.active)
    }

    @Test
    fun toggleFlipsOnEachPress() {
        val state = KeyPressState()
        state.input(true, KeyPressMode.Toggle, THRESHOLD_MS, 0L)
        state.input(false, KeyPressMode.Toggle, THRESHOLD_MS, 1000L * MS)
        assertTrue(state.active)
        state.input(true, KeyPressMode.Toggle, THRESHOLD_MS, 2000L * MS)
        state.input(false, KeyPressMode.Toggle, THRESHOLD_MS, 2010L * MS)
        assertFalse(state.active)
    }

    @Test
    fun quickPressTapActsAsToggle() {
        val state = KeyPressState()
        state.input(true, KeyPressMode.QuickPress, THRESHOLD_MS, 0L)
        state.input(false, KeyPressMode.QuickPress, THRESHOLD_MS, 100L * MS)
        assertTrue(state.active)
        state.input(true, KeyPressMode.QuickPress, THRESHOLD_MS, 500L * MS)
        state.input(false, KeyPressMode.QuickPress, THRESHOLD_MS, 600L * MS)
        assertFalse(state.active)
    }

    @Test
    fun quickPressHoldReturnsToStateBeforePress() {
        val state = KeyPressState()
        state.input(true, KeyPressMode.QuickPress, THRESHOLD_MS, 0L)
        assertTrue(state.active)
        state.input(false, KeyPressMode.QuickPress, THRESHOLD_MS, 400L * MS)
        assertFalse(state.active)

        state.input(true, KeyPressMode.QuickPress, THRESHOLD_MS, 1000L * MS)
        state.input(false, KeyPressMode.QuickPress, THRESHOLD_MS, 1050L * MS)
        assertTrue(state.active)
        state.input(true, KeyPressMode.QuickPress, THRESHOLD_MS, 2000L * MS)
        assertFalse(state.active)
        state.input(false, KeyPressMode.QuickPress, THRESHOLD_MS, 2500L * MS)
        assertTrue(state.active)
    }

    @Test
    fun quickPressAtThresholdIsStillATap() {
        val state = KeyPressState()
        state.input(true, KeyPressMode.QuickPress, THRESHOLD_MS, 0L)
        state.input(false, KeyPressMode.QuickPress, THRESHOLD_MS, THRESHOLD_MS * MS)
        assertTrue(state.active)
    }

    @Test
    fun releaseOfPressFromAnotherModeIsNotAHold() {
        val state = KeyPressState()
        state.input(true, KeyPressMode.Toggle, THRESHOLD_MS, 0L)
        state.input(false, KeyPressMode.QuickPress, THRESHOLD_MS, 5000L * MS)
        assertTrue(state.active)
    }

    @Test
    fun resetForgetsPressInProgress() {
        val state = KeyPressState()
        state.input(true, KeyPressMode.QuickPress, THRESHOLD_MS, 0L)
        assertTrue(state.reset())
        assertFalse(state.active)
        assertFalse(state.isDown)
        state.input(false, KeyPressMode.QuickPress, THRESHOLD_MS, 5000L * MS)
        assertFalse(state.active)
    }

    private companion object {
        private const val THRESHOLD_MS = 300L
        private const val MS = 1_000_000L
    }
}
