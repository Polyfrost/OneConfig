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

package org.polyfrost.oneconfig.internal.ui.hud.screens

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.TextHud

class HudEditorSelectionTest {
    private val hud = SelectedHud()

    @AfterEach
    fun tearDown() {
        HudManager.pendingSelection = null
        HudManager.closeEditor()
    }

    @Test
    fun selectsTheHudOnceTheEditorOpens() {
        val selections = HudManager.selectionRevision.intValue

        HudManager.openEditor(hud)

        assertTrue(HudManager.isEditorOpen)
        assertSame(hud, HudManager.pendingSelection)
        assertEquals(selections, HudManager.selectionRevision.intValue, "the editor picks it up when it opens")
    }

    @Test
    fun selectsTheHudInAnEditorThatIsAlreadyOpen() {
        HudManager.openEditor()
        val selections = HudManager.selectionRevision.intValue

        HudManager.openEditor(hud)

        assertSame(hud, HudManager.pendingSelection)
        assertEquals(selections + 1, HudManager.selectionRevision.intValue)
    }

    private class SelectedHud : TextHud("test-editor-selection", "Test Editor Selection HUD", Category.INFO, "", "") {
        public override fun getText(): String = "test"
    }
}
