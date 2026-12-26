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

package org.polyfrost.oneconfig.api.config.v1

import org.polyfrost.oneconfig.api.config.v1.annotations.Accordion
import org.polyfrost.oneconfig.api.config.v1.annotations.Button
import org.polyfrost.oneconfig.api.config.v1.annotations.Color
import org.polyfrost.oneconfig.api.config.v1.annotations.DependsOn
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown
import org.polyfrost.oneconfig.api.config.v1.annotations.Number
import org.polyfrost.oneconfig.api.config.v1.annotations.RadioButton
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import java.util.Arrays

// the options are read through reflection by the config system
class TestConfig : Config("test_mod.json", "Test Mod", Category.QOL) {
    @Switch(title = "t") var added: Boolean = false
    @Dropdown(title = "d") var intList: List<Int> = Arrays.asList(32, 54, 2)
    @Color(title = "color", category = "bob") var color: Int = 0xFFFF0064.toInt()

    public override fun initialize(byConfigManager: Boolean) {
        super.initialize(byConfigManager)
    }

    @Accordion(title = "an accordion", description = "AAAAAAAAAAAAAAAAAAAAAAAAAAH", index = 4)
    object AAAAA {
        @Text(title = "Text") @JvmField var text: String = "Hello world!"

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @DependsOn("cow2") @JvmField var cbow: Boolean = false

        @RadioButton(title = "radio when me when me when me:", description = "send help", options = ["Option A", "Option B", "Option C"]) @JvmField var radio2: Int = 0

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cbo2w: Boolean = false

        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cbogw: Boolean = false
    }

    companion object {

        @Switch(title = "Chicken", subcategory = "Chick") @JvmField var chicken: Boolean = true
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do", subcategory = "Chick") @JvmField var cow: Boolean = false
        @Dropdown(title = "drop") @JvmField var dropint: IntArray = intArrayOf(23, 2, 24)
        @Dropdown(title = "drop") @JvmField var dropstr: Array<String> = arrayOf("23", "2", "24")
        @Dropdown(title = "drop") @JvmField var dropbool: BooleanArray = booleanArrayOf(true, false, true)
        @Dropdown(title = "drop") @JvmField var dropfloat: FloatArray = floatArrayOf(23f, 2f, 24f)
        @Dropdown(title = "drop") @JvmField var dropdouble: DoubleArray = doubleArrayOf(23.0, 2.0, 24.0)
        @Dropdown(title = "drop") @JvmField var droplong: LongArray = longArrayOf(23L, 2L, 24L)
        @Dropdown(title = "drop") @JvmField var dropshort: ShortArray = shortArrayOf(23, 2, 24)
        @Suppress("ArrayPrimitive") // boxed on purpose, as mods can declare it this way
        @Dropdown(title = "drop") @JvmField var dropboolean: Array<Boolean> = arrayOf<Boolean>(true, false, true)
        @Number(title = "number", unit = "px", category = "bob") @JvmField var number: Int = 50
        @Slider(title = "Slide", min = 10f, max = 110f, icon = "assets/oneconfig/ico/paintbrush.svg", description = "I do sliding", category = "bob") @JvmField var p: Float = 50f
        @Text(title = "Text") @JvmField var text: String = "Hello world!"
        @Dropdown(title = "A dropdown", description = "I do dropping (on Tuesdays)", options = ["A", "B", "C", "SADW", "AS", "FGAW", "ASDA", "ASDFHUA", "ASHDUIW", "HAWSUDIHWAUI", "&SHAJD", "AWSHUID"]) @JvmField var i: Int = 0
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cow2: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cow3: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cow4: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cow5: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var acow: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var scow: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var cgow: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var c2ow: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var c3ow: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var c4ow: Boolean = false
        @Switch(title = "Cow", description = "Something that is way too long and is going to be trimmed (I hope) because that is what its meant to do") @JvmField var c5ow: Boolean = false
        @RadioButton(title = "radio", description = "send help", options = ["Option A", "Option B", "Option C"]) @JvmField var radio: Int = 0

        @Button(title = "Test")
        @JvmStatic
        private fun testBtn() = Unit
    }
}
