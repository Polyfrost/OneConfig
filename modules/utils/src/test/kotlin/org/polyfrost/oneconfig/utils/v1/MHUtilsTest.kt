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

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import java.lang.invoke.MethodType
import java.lang.reflect.AccessibleObject
import kotlin.Deprecated
import kotlin.DeprecationLevel
import kotlin.ReplaceWith

class MHUtilsTest {

    @Test
    fun works() {
        assertDoesNotThrow {
            assertEquals("abc", STATIC_MH.invokeExact(charArrayOf('a', 'b', 'c'), 0, 3) as String)
            assertEquals("hello", INSTANCE_MH.invoke("hello, world", 0, 5))
        }
    }

    @Test
    fun invokeCatchingSpreadsArgs() {
        assertEquals("hello", MHUtils.invokeCatching<String>(INSTANCE_MH, "hello, world", 0, 5).getOrThrow())
    }

    @Test
    fun invokeExactCatchingRequiresGenericType() {
        val generic = INSTANCE_MH.asType(MethodType.genericMethodType(3))
        assertEquals("hello", MHUtils.invokeExactCatching<String>(generic, "hello, world", 0, 5).getOrThrow())
        assertTrue(MHUtils.invokeExactCatching<Any>(INSTANCE_MH, "hello, world", 0, 5).isFailure)
    }

    @Test
    fun instantiateWorks() {
        assertDoesNotThrow {
            assertEquals("hi2", CTOR.invokeExact(charArrayOf('h', 'i', '2')) as String)
        }
    }

    @Test
    @Deprecated(message = "test", replaceWith = ReplaceWith("void test", "import"), level = DeprecationLevel.HIDDEN)
    fun annotationThingWorks() {
        assertDoesNotThrow {
            val d = this.javaClass.getDeclaredMethod("annotationThingWorks").getAnnotation(Deprecated::class.java)
            val m = MHUtils.getAnnotationValues(d).getOrThrow()
            assertEquals("test", m["message"])
            assertEquals(DeprecationLevel.HIDDEN, m["level"])
            val r = m["replaceWith"] as ReplaceWith
            assertEquals("void test", r.expression)
            assertEquals("import", r.imports[0])
        }
    }

    @Test
    fun removingFiltersWorks() {
        assertDoesNotThrow {
            MHUtils.removeReflectionFilters()
            // this method will fail if the filters are still in place
            AccessibleObject::class.java.getDeclaredField("override")
        }
    }

    @Test
    fun lmfao() {
        val valueOf = MHUtils.getFunctionHandle(String::class.java, "valueOf", String::class.java, CharArray::class.java).getOrThrow()
        assertEquals("abc", valueOf.apply("abc".toCharArray()))
        val consumes = MHUtils.getConsumerHandle(MHUtilsTest::class.java, "consumes", Int::class.javaObjectType).getOrThrow()
        consumes.accept(231)
        val isEmpty = MHUtils.getPredicateHandle(MHUtilsTest::class.java, "isEmpty", String::class.java).getOrThrow()
        assertFalse(isEmpty.test("no"))
        assertTrue(isEmpty.test(""))
    }

    @Test
    fun unreflectWorks() {
        assertDoesNotThrow {
            val m = String::class.java.getDeclaredMethod("substring", Int::class.java, Int::class.java)
            val mh = MHUtils.getMethodHandle(m, "hello, world").getOrThrow()
            assertEquals(mh.invoke(0, 5), "hello")

            val ctor = String::class.java.getDeclaredConstructor(CharArray::class.java)
            val ctorHandle = MHUtils.getConstructorHandle(ctor).getOrThrow()
            assertEquals(ctorHandle.invoke("abc1234".toCharArray()), "abc1234")
        }
    }

    companion object {
        private val STATIC_MH = MHUtils.getStaticMethodHandle(String::class.java, "valueOf", String::class.java, CharArray::class.java, Int::class.java, Int::class.java).getOrThrow()
        private val INSTANCE_MH = MHUtils.getMethodHandle(String::class.java, "substring", String::class.java, Int::class.java, Int::class.java).getOrThrow()
        private val CTOR = MHUtils.getConstructorHandle(String::class.java, CharArray::class.java).getOrThrow()

        @JvmStatic
        fun consumes(a: Int?) {
            if (a != 231) fail<Unit>()
        }

        @JvmStatic
        fun isEmpty(s: String): Boolean = s.isEmpty()
    }
}
