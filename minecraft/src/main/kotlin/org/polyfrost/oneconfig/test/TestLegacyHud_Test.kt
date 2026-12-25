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

package org.polyfrost.oneconfig.test

import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.polyfrost.oneconfig.api.config.v1.annotations.RadioButton
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.hud.v1.LegacyHud

//? if > 1.8.9 {
import net.minecraft.client.gui.GuiGraphicsExtractor

//?}

//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiElement
*///?}

open class TestLegacyHud_Test : LegacyHud("test-legacy-hud", "Item HUD", Category.INFO) {

    @Transient private var stack: ItemStack? = null

    override val width: Float
        get() = W

    override val height: Float
        get() = H

    override fun update(): Boolean = false

    override fun defaultPosition(): Pair<Float, Float> = 10f to 120f

    override fun showByDefault(): Boolean = true

    //? if > 1.8.9 {
    override fun render(mcCtx: GuiGraphicsExtractor) {
    //?} else
    //override fun render() {
        val stack = stack ?: ItemStack(Items.DIAMOND_SWORD).also { stack = it }

        //~ if = 1.8.9 'mcCtx.fill' -> 'GuiElement.fill'
        mcCtx.fill(0, 0, W.toInt(), H.toInt(), 0x80000000.toInt())

        //? if > 1.8.9 {
        //~ if >= 26.1 'renderItem' -> 'item'
        mcCtx.item(stack, 2, 2)
        //?} else
        //Minecraft.getInstance().itemRenderer.renderGuiItem(stack, 2, 2)
    }

    companion object {
        private const val W = 20f
        private const val H = 20f

        @Slider(title = "Test Slider", min = 0f, max = 100f, step = 1f) @JvmField var testSlider: Int = 50

        @RadioButton(title = "Really long title, a reference to _One fish, two fish, red fish, blue fish_. A classical piece from Dr. Suess", options = ["One", "Two", "Red", "Blue"]) @JvmField var testRadio: Int = 0
    }
}
