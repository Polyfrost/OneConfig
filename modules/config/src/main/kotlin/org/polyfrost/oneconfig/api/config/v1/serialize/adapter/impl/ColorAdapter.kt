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

package org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl

import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter
import java.awt.Color

/**
 * The only bundled adapter in the config system which makes colors a lot more readable when serialized
 */
public open class ColorAdapter : Adapter<Color, IntArray>() {
    override fun deserialize(`in`: IntArray): Color = Color(`in`[0], `in`[1], `in`[2], `in`[3])

    override fun serialize(`in`: Color): IntArray = intArrayOf(`in`.red, `in`.green, `in`.blue, `in`.alpha)

    override val targetClass: Class<Color>
        get() = Color::class.java

    override val outputClass: Class<IntArray>
        get() = IntArray::class.java
}
