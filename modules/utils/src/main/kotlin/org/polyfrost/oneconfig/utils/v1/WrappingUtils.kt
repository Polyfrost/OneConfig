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

import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.b2i
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.b2l
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.c2i
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.c2l
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.d2f
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.f2d
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.i2l
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.l2i
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.s2i
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.s2l
import org.polyfrost.oneconfig.utils.v1.ArrayCastUtils.unboxNumberArray
import java.util.IdentityHashMap
import java.lang.reflect.Array as ReflectArray

/**
 * Various utilities for wrapping and unboxing of arrays and lists
 *
 * see [ArrayCastUtils] for more info
 */
public object WrappingUtils {
    private val prim2Wrapper: IdentityHashMap<Class<*>, Class<*>>
    private val wrapper2Prim: IdentityHashMap<Class<*>, Class<*>>

    init {
        // asm: identity map can be used as class objects are singleton
        val m = IdentityHashMap<Class<*>, Class<*>>(8)
        m[Double::class.java] = Double::class.javaObjectType
        m[Long::class.java] = Long::class.javaObjectType
        m[Float::class.java] = Float::class.javaObjectType
        m[Int::class.java] = Int::class.javaObjectType
        m[Char::class.java] = Char::class.javaObjectType
        m[Byte::class.java] = Byte::class.javaObjectType
        m[Boolean::class.java] = Boolean::class.javaObjectType
        m[Short::class.java] = Short::class.javaObjectType
        prim2Wrapper = m
        wrapper2Prim = reverse(m)
    }

    private fun <K, V> reverse(map: IdentityHashMap<K, V>): IdentityHashMap<V, K> {
        val reversed = IdentityHashMap<V, K>(map.size)
        for (entry in map.entries) {
            reversed[entry.value] = entry.key
        }
        return reversed
    }

    /**
     * Return the wrapped class for the given primitive class
     *
     * If this class is not a primitive it will return the same class
     */
    @JvmStatic
    public fun getWrapped(cls: Class<*>): Class<*> = prim2Wrapper.getOrDefault(cls, cls)

    /**
     * Return the primitive class for the given wrapped class
     *
     * If this class is not a wrapper it will return the same class
     */
    @JvmStatic
    public fun getUnwrapped(cls: Class<*>): Class<*> = wrapper2Prim.getOrDefault(cls, cls)

    /**
     * Method that will attempt to get around the quirks of casting involving primitives in java
     *
     * This method will do the following
     *
     * These actions are effectively chained where applicable so a `List<Integer>` can become a long[] if needed
     *
     *     -  Convert Number classes to the target type such as Float into Double
     *     -  Turn Object[] arrays into their actual types by inspecting the type of the first element
     *     -  Turn `Collection<?>` into their array counterparts
     *     -  unbox boxed arrays such as Integer[] into int[]
     *     -  cast array content to the given type if possible
     *     -  convert between common primitve array types such as int[] into long[]
     *
     */
    // the value was checked or converted to the target type
    @Suppress("UNCHECKED_CAST")
    @JvmStatic
    public fun <T> richCast(`in`: Any?, target: Class<T>): T? {
        var value = `in` ?: return null
        val cls = value.javaClass
        if (cls === target || cls.isInstance(target)) return value as T
        if (value is Number) {
            val cp = getUnwrapped(target)
            if (cp === Double::class.java) return value.toDouble() as T
            if (cp === Long::class.java) return value.toLong() as T
            if (cp === Float::class.java) return value.toFloat() as T
            if (cp === Int::class.java) return value.toInt() as T
            if (cp === Short::class.java) return value.toShort() as T
            if (cp === Byte::class.java) return value.toByte() as T
        }
        if (target.isArray) {
            val tType = target.componentType
            var cType: Class<*>? = cls.componentType
            if (cType == null) {
                require(value is Collection<*>) { "cannot convert non-array/collection type " + cls.name + " to array type " + target.name }
                value = value.toTypedArray()
                cType = value.javaClass.componentType
            }
            // elements may mix wrapper types (e.g. Integer and Long), so narrowing by the first element would not work here
            if (Number::class.java.isAssignableFrom(tType)) {
                val out = ReflectArray.newInstance(tType, ReflectArray.getLength(value))
                for (i in 0 until ReflectArray.getLength(out)) {
                    ReflectArray.set(out, i, richCast(ReflectArray.get(value, i), tType))
                }
                return out as T
            }
            if (ReflectArray.getLength(value) == 0) return ReflectArray.newInstance(tType, 0) as T
            // primitive targets are unboxed per element below, so mixed wrapper types (e.g. Integer and Long) are fine there
            if (cType === Any::class.java && !tType.isPrimitive) {
                val arr = value as Array<Any>
                cType = arr[0].javaClass
                val arr2 = ReflectArray.newInstance(cType, arr.size)
                //noinspection SuspiciousSystemArraycopy
                System.arraycopy(arr, 0, arr2, 0, arr.size)
                value = arr2
            }
            if (cType === tType) {
                return value as T
            }
            if (tType.isPrimitive) {
                if (!cType.isPrimitive) {
                    if (Number::class.java.isAssignableFrom(getWrapped(tType))) {
                        return unboxNumberArray(value as Array<Any>, tType) as T
                    }
                    val arr = value as Array<Any>
                    val a = ReflectArray.newInstance(tType, arr.size)
                    for (i in arr.indices) {
                        ReflectArray.set(a, i, arr[i])
                    }
                    return a as T
                }
                if (tType === Int::class.java) {
                    // long short byte char -> int
                    if (cType === Long::class.java) return l2i(value as LongArray) as T // LOSSY //
                    if (cType === Short::class.java) return s2i(value as ShortArray) as T
                    if (cType === Byte::class.java) return b2i(value as ByteArray) as T
                    if (cType === Char::class.java) return c2i(value as CharArray) as T
                } else if (tType === Double::class.java) {
                    // float -> double
                    if (cType === Float::class.java) return f2d(value as FloatArray) as T
                } else if (tType === Float::class.java) {
                    // double -> float
                    if (cType === Double::class.java) return d2f(value as DoubleArray) as T // LOSSY //
                } else if (tType === Long::class.java) {
                    // int short byte char -> long
                    if (cType === Int::class.java) return i2l(value as IntArray) as T
                    if (cType === Short::class.java) return s2l(value as ShortArray) as T
                    if (cType === Byte::class.java) return b2l(value as ByteArray) as T
                    if (cType === Char::class.java) return c2l(value as CharArray) as T
                }
                throw ClassCastException("inconvertible array types: " + cType.simpleName + " -> " + tType.simpleName)
            }
        }
        return value as T
    }

    /**
     * returns true if
     * - the object is a primitive wrapper
     * - the object is a CharSequence
     */
    @JvmStatic
    public fun isSimpleObject(o: Any?): Boolean {
        if (o == null) return true
        return isPrimitiveWrapper(o) || o is CharSequence
    }

    @JvmStatic
    public fun isSimpleClass(c: Class<*>?): Boolean {
        if (c == null) return true
        return c.isEnum || c.isPrimitive || Number::class.java.isAssignableFrom(c) || CharSequence::class.java.isAssignableFrom(c) || c === Boolean::class.javaObjectType || c === Char::class.javaObjectType
    }

    /**
     * returns true if the object is a primitive wrapper
     */
    @JvmStatic
    public fun isPrimitiveWrapper(o: Any?): Boolean = o is Number || o is Boolean || o is Char
}
