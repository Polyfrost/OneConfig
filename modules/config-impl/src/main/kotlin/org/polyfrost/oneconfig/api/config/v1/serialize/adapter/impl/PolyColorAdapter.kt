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

import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter

public open class PolyColorAdapter : Adapter<PolyColor, Any>() {
    override fun serialize(`in`: PolyColor): Any {
        // chroma may be off, but the player gets their speed back when they turn it on again
        val keepsSpeed = `in`.chroma || `in`.chromaSpeed != DEFAULT_CHROMA_SPEED
        if (!keepsSpeed && !`in`.gradientEnabled) {
            return rgba(`in`.rawArgb)
        }

        val out = HashMap<String, Any>()
        out["rgba"] = rgba(`in`.rawArgb)
        if (`in`.chroma) out["chroma"] = true
        if (keepsSpeed) out["chromaSpeed"] = `in`.chromaSpeed
        if (`in`.gradientEnabled) {
            out["gradient"] = rgba(`in`.gradientArgb)
        }
        return out
    }

    override fun deserialize(`in`: Any): PolyColor {
        if (`in` is Map<*, *>) {
            val color = deserialize(requireNotNull(`in`["rgba"]) { "color without rgba" })
            val speed = `in`["chromaSpeed"]
            var out = color.withChroma(
                    true == `in`["chroma"],
                    if (speed is Number) speed.toFloat() else color.chromaSpeed
            )
            val gradient = `in`["gradient"]
            if (gradient != null) {
                out = out.withGradient(true, deserialize(gradient).rawArgb)
            }
            return out
        }
        if (`in` is IntArray) {
            return PolyColor.Companion.rgba(`in`[0], `in`[1], `in`[2], `in`[3])
        }
        if (`in` is List<*>) {
            return PolyColor.Companion.rgba(
                    (`in`[0] as Number).toInt(),
                    (`in`[1] as Number).toInt(),
                    (`in`[2] as Number).toInt(),
                    (`in`[3] as Number).toInt()
            )
        }
        if (`in` is Number) {
            val argb = `in`.toLong().toInt()
            return PolyColor.Companion.rgba((argb shr 16) and 0xFF, (argb shr 8) and 0xFF, argb and 0xFF, (argb shr 24) and 0xFF)
        }
        if (`in` is String) {
            return PolyColor.Companion.hex(`in`)
        }
        throw IllegalArgumentException("Unsupported PolyColor value: " + `in`)
    }

    override fun getTargetClass(): Class<PolyColor> = PolyColor::class.java

    override fun getOutputClass(): Class<Any> = Any::class.java

    private companion object {
        private const val DEFAULT_CHROMA_SPEED = 1f

        private fun rgba(argb: Int): IntArray = intArrayOf(
                (argb shr 16) and 0xFF,
                (argb shr 8) and 0xFF,
                argb and 0xFF,
                (argb shr 24) and 0xFF
        )
    }
}
