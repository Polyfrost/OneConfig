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

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Regression test for issue #706 where an incompatible value stored where a [PolyColor]
 * is expected used to crash the whole config load
 */
// the stored value must not be a number or string: those get coerced by PolyColorAdapter once
// ConfigManager has registered it, which depends on test class execution order
class CorruptOptionLoadTest {

    class Holder {
        var col: PolyColor = PolyColor.rgba(255, 0, 100, 255)
        var flag: Boolean = false
    }

    @Test
    fun barePreFixLoadCrashes() {
        val dir = Files.createTempDirectory("oc706-crash")
        Files.write(dir.resolve("706test.json"),
                "{ \"col\": true, \"flag\": true }".toByteArray(StandardCharsets.UTF_8))

        val h = Holder()
        val code = codeTree(h)
        // with no failure collection active the incompatible value propagates and aborts the load
        assertThrows(RuntimeException::class.java) { backend(dir).register(code) }
    }

    @Test
    fun withCollectionOnlyTheColorResets() {
        val dir = Files.createTempDirectory("oc706-fix")
        Files.write(dir.resolve("706test.json"),
                "{ \"col\": true, \"flag\": true }".toByteArray(StandardCharsets.UTF_8))

        val h = Holder()
        val defaultColor = h.col
        val code = codeTree(h)

        Tree.beginFailureCollection()
        assertDoesNotThrow { backend(dir).register(code) }
        val failures = Tree.endFailureCollection()

        assertEquals(listOf("col"), failures)
        assertSame(defaultColor, h.col, "color must be left untouched at its default")
        assertEquals(0xFFFF0064.toInt(), h.col.rawArgb)
        assertTrue(h.flag, "the valid sibling option must still load from disk")
    }

    @Test
    fun savingResetsAStoredValueThatIsNotAScalar() {
        for (stored in listOf("{ \"on\": true }", "[{ \"on\": true }]")) {
            val dir = Files.createTempDirectory("oc706-reset")
            Files.write(dir.resolve("706test.json"), ("{ \"flag\": " + stored + " }").toByteArray(StandardCharsets.UTF_8))

            val h = Holder()
            val code = codeTree(h)
            val backend = backend(dir)

            Tree.beginFailureCollection()
            backend.register(code)
            assertEquals(listOf("flag"), Tree.endFailureCollection())
            assertNull(code.getProp("flag")?.unappliedStoredValue, stored)

            assertDoesNotThrow({ backend.save(code) }, stored)
            assertEquals(false, backend.load("706test.json")?.getProp("flag")?.get(), stored)
        }
    }

    enum class Mode {
    A,
    B
    }

    class ModeHolder {
        var mode: Mode = Mode.A
    }

    @Test
    fun savingKeepsAnUnknownEnumValueUntilItIsChanged() {
        val dir = Files.createTempDirectory("oc706-enum")
        Files.write(dir.resolve("706enum.json"), "{ \"mode\": \"FUTURE\" }".toByteArray(StandardCharsets.UTF_8))

        val h = ModeHolder()
        val code = Tree.tree("706enum.json")
        code.put(Properties.field<Any?>("mode", null, ModeHolder::class.java.getDeclaredField("mode"), h))
        // the option's value type is only known at runtime
        @Suppress("UNCHECKED_CAST") val mode = code.getProp("mode") as Property<Mode>
        val cancel = AtomicBoolean(true)
        mode.addCallback { _ -> cancel.get() }
        val backend = backend(dir)

        Tree.beginFailureCollection()
        backend.register(code)
        assertTrue(Tree.endFailureCollection().isEmpty(), "a kept value is not a reset")
        assertEquals(Mode.A, h.mode)

        backend.save(code)
        assertEquals("FUTURE", backend.load("706enum.json")?.getProp("mode")?.get().toString())

        assertTrue(mode.set(Mode.B))
        assertEquals(Mode.A, h.mode)
        backend.save(code)
        assertEquals("FUTURE", backend.load("706enum.json")?.getProp("mode")?.get().toString(), "a cancelled set must keep the stored value")

        cancel.set(false)
        assertFalse(mode.set(Mode.B))
        backend.save(code)
        assertEquals("B", backend.load("706enum.json")?.getProp("mode")?.get().toString())
    }

    private companion object {

        // every NightConfig serializer writes strings
        @Suppress("UNCHECKED_CAST")
        private fun backend(dir: Path): FileBackend = FileBackend(dir, *NightConfigSerializer.ALL as Array<FileSerializer<String>>)

        private fun codeTree(h: Holder): Tree {
            val t = Tree.tree("706test.json")
            t.put(Properties.field<Any?>("col", null, Holder::class.java.getDeclaredField("col"), h))
            t.put(Properties.field<Any?>("flag", null, Holder::class.java.getDeclaredField("flag"), h))
            return t
        }
    }
}
