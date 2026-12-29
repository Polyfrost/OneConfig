/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by Polyfrost, AND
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

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.hud.v1.internal.HudFontResolver

class TextHudTest {
    @Test
    fun invalidDateTimeTemplateDoesNotThrowAndCanRecover() {
        val hud = TestDateTimeHud("yyyy-MM-dd")

        assertNotNull(hud.text())

        hud.template = "yyyy-MM-ddd"
        assertDoesNotThrow(hud::update)
        assertNull(hud.text())

        hud.template = "yyyy-MM-dd"
        assertDoesNotThrow(hud::update)
        assertNotNull(hud.text())
    }

    @Test
    fun cloneDoesNotShareDisplayState() {
        val provider = TestMutableTextHud("Provider")
        provider.update()

        val clone = provider.clone()
        clone.setText("Clone")
        clone.update()

        assertEquals("LabelProvider", displayText(provider))
        assertEquals("LabelClone", displayText(clone))
    }

    @Test
    fun unchangedInputsKeepTextAndChangedInputsRebuildIt() {
        val hud = TestMutableTextHud("Value")
        hud.update()
        hud.update()
        assertEquals("LabelValue", displayText(hud))

        val clone = hud.clone()
        clone.update()
        assertEquals("LabelValue", displayText(clone))

        hud.prefix = "Other"
        hud.update()
        assertEquals("OtherValue", displayText(hud))

        hud.setText("Next")
        hud.update()
        assertEquals("OtherNext", displayText(hud))
    }

    @Test
    fun bracketsWrapTheWholeLine() {
        val hud = TestMutableTextHud("Value")
        hud.update()
        assertEquals("LabelValue", displayText(hud))

        hud.brackets = true
        hud.update()
        assertEquals("[LabelValue]", displayText(hud))
    }

    @Test
    fun bracketsLeaveAnEmptyLineEmpty() {
        val hud = TestDateTimeHud("yyyy-MM-ddd")
        hud.prefix = ""
        hud.brackets = true
        hud.update()

        assertEquals("", displayText(hud))
    }

    @Test
    fun editorWidthIsInScreenUnits() {
        val hud = TestMutableTextHud("Value")
        hud.customScale = 2f
        hud.applyEditorWidth(100f)

        assertEquals(100f, hud.scaledWidth, 0.001f)
    }

    private class TestDateTimeHud(template: String) : TextHud.DateTime("Date:", template, "") {

        fun text(): String? = getText()
    }

    @Test
    fun fontNameFollowsTheFontFamily() {
        val hud = TestMutableTextHud("Font")
        HudFonts.override = HudFontResolver { family, weight, _ -> "$family-$weight".takeIf { family == "Nunito" } }
        try {
            assertEquals("poppins", hud.getPoppinsFontName())
            hud.fontFamily = "Nunito"
            assertEquals("Nunito-400", hud.getPoppinsFontName())
            hud.fontFamily = "Missing"
            assertEquals("poppins", hud.getPoppinsFontName())
        } finally {
            HudFonts.override = null
        }
    }

    private class TestMutableTextHud(private var value: String) : TextHud("test_text_hud.yml", "Test Text Hud", Hud.Category.INFO, "Label", "") {
        override fun getText(): String = value

        fun setText(text: String) {
            value = text
        }

        public override fun clone(): TestMutableTextHud = super.clone() as TestMutableTextHud
    }

    private companion object {

        private fun displayText(hud: TextHud): String {
            val field = TextHud::class.java.getDeclaredField("displayText")
            field.isAccessible = true
            return field.get(hud) as String
        }
    }
}
