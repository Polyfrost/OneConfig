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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.HudStyleOption
import org.polyfrost.oneconfig.api.hud.v1.HudStyleOption.Background
import org.polyfrost.oneconfig.api.hud.v1.HudStyleOption.Border
import org.polyfrost.oneconfig.api.hud.v1.HudStyleOption.Padding
import org.polyfrost.oneconfig.api.hud.v1.HudStyleOption.Shadow
import org.polyfrost.oneconfig.api.hud.v1.HudStyleOption.Text
import org.polyfrost.oneconfig.api.hud.v1.TextHud
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedOptions
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedSection
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedTab
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.usesStyle

class HudStyleOptionsTest {
    private val made = ArrayList<Hud>()

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
    }

    @AfterEach
    fun tearDown() {
        for (hud in made) HudManager.removeHud(hud, delete = true)
    }

    @Test
    fun everyOptionShowsByDefault() {
        val hud = make(PlainHud())

        for (option in HudStyleOption.entries) assertTrue(usesStyle(hud, option), option.name)
        for (option in SharedOptions.all) assertTrue(SharedOptions.isShared(option, listOf(hud)), option.id)
    }

    @Test
    fun hudsWhichDrawTheirOwnBackgroundKeepItsOptions() {
        assertTrue(usesStyle(make(OwnBackgroundHud()), Background))
    }

    @Test
    fun selectionOnlyShowsWhatEveryHudUses() {
        val plain = make(PlainHud())
        val picked = make(PickedHud(setOf(Text, Background)))

        assertEquals(emptyList<String>(), ids(SharedSection.Padding, plain, picked))
        assertEquals(listOf("font", "textScale", "modifiers", "textWeight", "caseType", "textColor"), ids(SharedSection.Text, plain, picked))
        assertEquals(listOf("showBackground", "bgRadius", "bgColor", "merge", "keepBgWhenHidden"), ids(SharedSection.Background, plain, picked))
        assertEquals(ids(SharedSection.Visibility, plain), ids(SharedSection.Visibility, plain, picked))
    }

    @Test
    fun partsOfAnOptionNeedIt() {
        val hud = make(PickedHud(setOf(Shadow, Border, Padding)))

        assertFalse(SharedOptions.anyShared(SharedTab.Style, listOf(hud)), "there is no card left to show them in")
        assertEquals(4, ids(SharedSection.Padding, hud).size)
    }

    private fun ids(section: SharedSection, vararg huds: Hud): List<String> = SharedOptions.shared(section, huds.asList()).map { it.id }

    private fun make(provider: Hud): Hud = provider.make(null).also(made::add)

    private open class PlainHud : TextHud("test-style-options", "Test Style Options HUD", Category.INFO, "", "") {
        public override fun getText(): String = "test"
    }

    private class OwnBackgroundHud : PlainHud() {
        override fun hasBackground(): Boolean = false
    }

    private class PickedHud(override val styleOptions: Set<HudStyleOption>) : PlainHud()
}
