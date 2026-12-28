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

package org.polyfrost.oneconfig.utils.v1

/**
 * Utility class for casting between primitive array types
 */
public object ArrayCastUtils {

    @JvmStatic
    public fun unboxNumberArray(array: Array<Any>, type: Class<*>): Any {
        val target = WrappingUtils.getUnwrapped(type)
        return when {
            target === Int::class.java -> i2i(array)
            target === Long::class.java -> l2l(array)
            target === Short::class.java -> s2s(array)
            target === Byte::class.java -> b2b(array)
            target === Char::class.java -> c2c(array)
            target === Float::class.java -> f2f(array)
            target === Double::class.java -> d2d(array)
            else -> throw IllegalArgumentException("Unsupported type: " + target)
        }
    }

    @JvmStatic
    public fun i2i(arr: Array<Any>): IntArray {
        val ret = IntArray(arr.size)
        for (i in arr.indices) {
            ret[i] = (arr[i] as Number).toInt()
        }
        return ret
    }

    @JvmStatic
    public fun s2i(arr: ShortArray): IntArray {
        val ret = IntArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i].toInt()
        }
        return ret
    }

    @JvmStatic
    public fun l2i(arr: LongArray): IntArray {
        val ret = IntArray(arr.size)
        for (i in arr.indices) {
            val `val` = arr[i]
            require(`val` >= Int.MIN_VALUE && `val` <= Int.MAX_VALUE) { "Value out of range for int: " + `val` }
            ret[i] = `val`.toInt()
        }
        return ret
    }

    @JvmStatic
    public fun b2i(arr: ByteArray): IntArray {
        val ret = IntArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i].toInt()
        }
        return ret
    }

    @JvmStatic
    public fun c2i(arr: CharArray): IntArray {
        val ret = IntArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i].code
        }
        return ret
    }

    @JvmStatic
    public fun f2f(arr: Array<Any>): FloatArray {
        val ret = FloatArray(arr.size)
        for (i in arr.indices) {
            ret[i] = (arr[i] as Number).toFloat()
        }
        return ret
    }

    @JvmStatic
    public fun d2f(arr: DoubleArray): FloatArray {
        val ret = FloatArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i].toFloat()
        }
        return ret
    }

    @JvmStatic
    public fun d2d(arr: Array<Any>): DoubleArray {
        val ret = DoubleArray(arr.size)
        for (i in arr.indices) {
            ret[i] = (arr[i] as Number).toDouble()
        }
        return ret
    }

    @JvmStatic
    public fun f2d(arr: FloatArray): DoubleArray {
        val ret = DoubleArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i].toDouble()
        }
        return ret
    }

    @JvmStatic
    public fun l2l(arr: Array<Any>): LongArray {
        val ret = LongArray(arr.size)
        for (i in arr.indices) {
            ret[i] = (arr[i] as Number).toLong()
        }
        return ret
    }

    @JvmStatic
    public fun s2s(arr: Array<Any>): ShortArray {
        val ret = ShortArray(arr.size)
        for (i in arr.indices) {
            ret[i] = (arr[i] as Number).toShort()
        }
        return ret
    }

    @JvmStatic
    public fun b2b(arr: Array<Any>): ByteArray {
        val ret = ByteArray(arr.size)
        for (i in arr.indices) {
            ret[i] = (arr[i] as Number).toByte()
        }
        return ret
    }

    @JvmStatic
    public fun c2c(arr: Array<Any>): CharArray {
        val ret = CharArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i] as Char
        }
        return ret
    }

    @JvmStatic
    public fun i2l(arr: IntArray): LongArray {
        val ret = LongArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i].toLong()
        }
        return ret
    }

    @JvmStatic
    public fun s2l(arr: ShortArray): LongArray {
        val ret = LongArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i].toLong()
        }
        return ret
    }

    @JvmStatic
    public fun b2l(arr: ByteArray): LongArray {
        val ret = LongArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i].toLong()
        }
        return ret
    }

    @JvmStatic
    public fun c2l(arr: CharArray): LongArray {
        val ret = LongArray(arr.size)
        for (i in arr.indices) {
            ret[i] = arr[i].code.toLong()
        }
        return ret
    }
}
