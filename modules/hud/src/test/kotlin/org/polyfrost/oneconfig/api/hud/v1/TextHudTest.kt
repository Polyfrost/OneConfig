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
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi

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

    @Test
    fun fontFamilyIsUsedOnceItHasAFace() = withFonts { loaded ->
        val hud = TestMutableTextHud("Font")
        hud.fontFamily = "Nunito"
        assertEquals(Font.Minecraft, hud.font)
        assertEquals("poppins", hud.getPoppinsFontName())

        loaded["Nunito"] = "nunito"
        HudFonts.refreshAll()
        assertEquals(Font.Poppins, hud.font)
        assertEquals("nunito-400", hud.getPoppinsFontName())
        hud.textWeight = Weight.Medium
        hud.textItalic = true
        assertEquals("nunito-500-italic", hud.getPoppinsFontName())
        assertEquals("nunito-500", hud.getPoppinsFontName(bold = false, italic = false))
        assertEquals("nunito-700-italic", hud.getPoppinsFontName(bold = true, italic = true))

        loaded.remove("Nunito")
        HudFonts.refreshAll()
        assertEquals(Font.Minecraft, hud.font)
    }

    @Test
    fun drawingDoesNotResolveTheFontFamily() {
        var resolves = 0
        HudFonts.override = HudFontResolver { _, _, _ -> resolves++; "nunito" }
        try {
            val hud = TestMutableTextHud("Font")
            hud.fontFamily = "Nunito"
            val before = resolves
            repeat(100) {
                hud.font
                hud.getPoppinsFontName()
            }
            assertEquals(before, resolves)
        } finally {
            HudFonts.override = null
        }
    }

    @Test
    fun fontFamilyOfACloneIsItsOwn() = withFonts { loaded ->
        loaded["Nunito"] = "nunito"
        val hud = TestMutableTextHud("Font")
        hud.fontFamily = "Nunito"
        val clone = hud.clone()
        clone.textBold = true
        assertEquals("nunito-700", clone.getPoppinsFontName())
        assertEquals("nunito-400", hud.getPoppinsFontName())

        clone.fontFamily = ""
        assertEquals(Font.Minecraft, clone.font)
        assertEquals(Font.Poppins, hud.font)
    }

    @OptIn(ExperimentalOneConfigUiApi::class)
    @Test
    fun changedDefaultFontReachesHudsWithTheOldFontFamily() = withFonts { loaded ->
        loaded["Nunito"] = "nunito"
        val hud = TestMutableTextHud("Font").also { it.configId = "font_family_style_test" }
        HudStyles.setDefault("font_family_style_test", HudStyle(fontFamily = "Nunito"))
        HudStyles.applyDefaultTo(hud)
        assertEquals(Font.Poppins, hud.font)

        HudManager.register(hud)
        try {
            HudStyles.setDefault("font_family_style_test", HudStyle())
            assertEquals("", hud.fontFamily)
            assertEquals(Font.Minecraft, hud.font)
        } finally {
            HudManager.unregister(hud, true, true)
        }
    }

    private fun withFonts(block: (MutableMap<String, String>) -> Unit) {
        val loaded = HashMap<String, String>()
        HudFonts.override = HudFontResolver { family, weight, italic -> loaded[family]?.let { "$it-$weight" + if (italic) "-italic" else "" } }
        try {
            block(loaded)
        } finally {
            HudFonts.override = null
        }
    }

    private class TestDateTimeHud(template: String) : TextHud.DateTime("Date:", template, "") {

        fun text(): String? = getText()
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
