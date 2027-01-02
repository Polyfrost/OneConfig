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

import com.electronwill.nightconfig.json.JsonFormat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import java.awt.Color
import java.awt.Dimension
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean
import java.util.function.Function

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

    interface Shape

    class Circle : Shape {
        var radius: Int = 1
    }

    class Outer {
        var shape: Shape = Circle()
    }

    class Tagged {
        var tags: MutableList<String> = mutableListOf("a")
    }

    class ObjectHolder {
        var mode: Mode = Mode.A
        var size: Dimension = Dimension(1, 2)
        var outer: Outer = Outer()
        var tagged: Tagged = Tagged()
        var color: Color = Color(1, 2, 3)
        var any: Any = "default"
        var good: Mode = Mode.A
        var flag: Boolean = false
    }

    private val runningClass = ObjectSerializer.runningClass

    @AfterEach
    fun restoreClassLookup() {
        ObjectSerializer.runningClass = runningClass
    }

    @Test
    fun anObjectThatCannotBeBuiltOnlySkipsItsOption() {
        // a class can also be there while one it needs is not
        ObjectSerializer.runningClass = Function { if (it == "gone.Parent") throw NoClassDefFoundError(it) else runningClass.apply(it) }
        val gone = mapOf(
            "missing enum" to ("mode" to """{ "class": "gone.Mode", "value": "X" }"""),
            "missing constant" to ("mode" to """{ "class": "${Mode::class.java.name}", "value": "GONE" }"""),
            "missing object" to ("size" to """{ "class": "gone.Size", "width": 5, "none": null, "mod.id": 1, "tags": ["a", null, { "class": "gone.Tag" }] }"""),
            "missing parent class" to ("size" to """{ "class": "gone.Parent", "width": 5 }"""),
            "missing class in an object" to ("outer" to """{ "class": "${Outer::class.java.name}", "shape": { "class": "gone.Shape", "side": 3 } }"""),
            "class that is not a name" to ("mode" to """{ "class": 17 }"""),
            "option with an adapter" to ("color" to """{ "class": "gone.Color", "value": [4, 5, 6, 255] }"""),
            "option of any type" to ("any" to """{ "class": "gone.Any" }"""),
            "option the mod no longer has" to ("removed" to """{ "class": "gone.Removed", "value": "X" }"""),
        )
        for ((case, option) in gone) for (collecting in listOf(true, false)) for (nested in listOf(false, true)) {
            val (id, stored) = option
            val dir = Files.createTempDirectory("oc-missing-class")
            val options = """"$id": $stored, "good": { "class": "${Mode::class.java.name}", "value": "B" }, "flag": true"""
            Files.writeString(dir.resolve("objects.json"), if (nested) """{ "category": { $options } }""" else "{ $options }")

            val h = ObjectHolder()
            val code = objectTree(h, nested)
            val backend = backend(dir)
            if (collecting) Tree.beginFailureCollection()
            assertDoesNotThrow({ backend.register(code) }, case)
            if (collecting) assertTrue(Tree.endFailureCollection().isEmpty(), "$case: a kept value is not a reset")

            assertFalse(Files.exists(dir.resolve("objects.json.corrupted")), case)
            assertEquals(Mode.A, h.mode, case)
            assertEquals(Dimension(1, 2), h.size, case)
            assertEquals("default", h.any, case)
            assertEquals(Color(1, 2, 3), h.color, case)
            assertEquals(Mode.B, h.good, case)
            assertTrue(h.flag, case)

            // whoever reads the file themselves gets no value for a missing class, and the map of an object that needs its type
            val read = requireNotNull(backend.load("objects.json"), { case })
            val direct = (if (nested) read.getChild("category") else read).getProp(id).get()
            if (case == "missing class in an object") assertInstanceOf(Map::class.java, direct) else assertNull(direct, case)

            // saved twice, as the second start reads what the first one wrote
            assertTrue(backend.save(code), case)
            val again = ObjectHolder()
            val secondCode = objectTree(again, nested)
            val second = backend(dir)
            second.register(secondCode)
            assertTrue(second.save(secondCode), case)
            assertEquals(Mode.B, again.good, case)
            assertTrue(again.flag, case)

            val file = JsonFormat.fancyInstance().createParser().parse(Files.readString(dir.resolve("objects.json")))
            val kept = file.get<Any>(if (nested) listOf("category", id) else listOf(id))
            assertEquals(JsonFormat.fancyInstance().createParser().parse(stored), kept, "$case: the stored value must stay")
        }
    }

    @Test
    fun changingAnOptionReplacesTheObjectKeptForIt() {
        val dir = Files.createTempDirectory("oc-missing-class")
        Files.writeString(dir.resolve("objects.json"), """{ "mode": { "class": "gone.Mode", "value": "X" }, "size": { "class": "gone.Size" }, "tagged": { "class": "gone.Tagged" } }""")
        val h = ObjectHolder()
        val code = objectTree(h, false)
        val backend = backend(dir)
        backend.register(code)

        code.getProp("mode").setAs(Mode.B)
        // mods change their own objects without going through the option
        h.size.width = 9
        h.tagged.tags += "b"
        backend.save(code)

        val again = ObjectHolder()
        backend(dir).register(objectTree(again, false))
        assertEquals(Mode.B, again.mode)
        assertEquals(Dimension(9, 2), again.size)
        assertEquals(listOf("a", "b"), again.tagged.tags)
    }

    // switching a mod off and on again sets its options this way, see ConfigMask
    @Test
    fun aSilentChangeThatIsUndoneLeavesTheKeptObject() {
        val dir = Files.createTempDirectory("oc-missing-class")
        Files.writeString(dir.resolve("objects.json"), """{ "mode": { "class": "gone.Mode", "value": "X" } }""")
        val code = objectTree(ObjectHolder(), false)
        val backend = backend(dir)
        backend.register(code)

        code.getProp("mode").setAsSilently(Mode.B)
        code.getProp("mode").setAsSilently(Mode.A)
        backend.save(code)

        assertTrue(Files.readString(dir.resolve("objects.json")).contains("gone.Mode"))
    }

    // a profile switch loads the next file while the options still hold what the last one set
    @Test
    fun anOptionThatCannotBeLoadedGoesBackToItsDefault() {
        val dir = Files.createTempDirectory("oc-missing-class")
        Files.writeString(dir.resolve("objects.json"), """{ "mode": { "class": "gone.Mode", "value": "X" } }""")
        val h = ObjectHolder()
        val code = objectTree(h, false)
        Config.captureDefaults(code)
        h.mode = Mode.B
        val backend = backend(dir)
        backend.register(code)
        assertEquals(Mode.A, h.mode)

        backend.save(code)
        assertTrue(Files.readString(dir.resolve("objects.json")).contains("gone.Mode"))
    }

    @Test
    fun aShareCodeLeavesOutWhatTheSenderCouldNotLoad() {
        val sender = Tree.tree("objects.json").put(Properties.simple("flag", null, null, false))
        sender.overwrite(NightConfigSerializer.JSON.deserialize("""{ "style": { "class": "gone.Style", "value": "X" }, "flag": true }"""), true)
        val receiver = Tree.tree("objects.json").put(Properties.simple("style", null, null, "chosen"), Properties.simple("flag", null, null, false))

        receiver.applyShareCode(sender.toShareCode("OC"), "OC")

        assertEquals("chosen", receiver.getProp("style").get())
        assertEquals(true, receiver.getProp("flag").get())
    }

    @Test
    fun anExportedProfileLeavesOutUnreadableDataThatMayHoldASecureValue() {
        val login = Tree.tree("login").put(Properties.simple("password", null, null, "").also { it.addMetadata("secure", true) })
        val live = Tree.tree("objects.json").put(login, Tree.tree("old").put(Properties.simple("name", null, null, "")), Properties.simple("other", null, null, null, Any::class.java))
        val saved = NightConfigSerializer.JSON.deserialize("""{ "login": { "class": "gone.Login", "password": "hunter2" }, "old": { "class": "gone.Old", "password": "hunter2" }, "other": { "class": "gone.Other" } }""")

        stripSecure(live, saved)

        assertNull(saved["login"])
        assertNull(saved["old"])
        assertTrue(NightConfigSerializer.JSON.serialize(saved).contains("gone.Other"))
    }

    @Test
    fun anExportedObjectHasNoComments() {
        val live = Tree.tree("objects.toml").put(Properties.simple("size", null, null, null, Any::class.java))
        val saved = NightConfigSerializer.TOML.deserialize("[size]\n# password: hunter2\nclass = \"gone.Size\"\nwidth = 5 # hunter2\n[size.inner]\n# hunter2\nheight = 2\n")

        stripSecure(live, saved)

        val out = NightConfigSerializer.TOML.serialize(saved)
        assertTrue(out.contains("gone.Size") && out.contains("height"), out)
        assertFalse(out.contains("hunter2"), out)
    }

    @Test
    fun everyFormatKeepsAnObjectThatCannotBeBuilt() {
        val sources = mapOf(
            NightConfigSerializer.JSON to """{ "size": { "class": "gone.Size", "width": 5, "none": null } }""",
            NightConfigSerializer.YAML to "size: { class: gone.Size, width: 5, none: null }",
            NightConfigSerializer.TOML to "[size]\nclass = \"gone.Size\"\nwidth = 5",
        )
        for ((serializer, source) in sources) {
            val saved = serializer.serialize(serializer.deserialize(source))
            assertEquals(saved, serializer.serialize(serializer.deserialize(saved)))
            for (part in listOf("gone.Size", "width", "5")) assertTrue(saved.contains(part), saved)
            assertEquals(source.contains("none"), saved.contains("none"), saved)
            assertFalse(saved.contains("NullObject"), saved)
        }
    }

    class MapHolder {
        var map: Map<String, String> = mapOf("a" to "b")
    }

    @Test
    fun aMapOptionDoesNotTurnIntoAStoredObject() {
        val dir = Files.createTempDirectory("oc-missing-class")
        Files.writeString(dir.resolve("map.json"), """{ "map": { "class": "gone.Map" } }""")
        val h = MapHolder()
        val code = Tree.tree("map.json").put(Properties.field<Any?>("map", null, MapHolder::class.java.getDeclaredField("map"), h))
        val backend = backend(dir)
        backend.register(code)
        assertEquals(mapOf("a" to "b"), h.map)

        backend.save(code)
        assertTrue(Files.readString(dir.resolve("map.json")).contains("gone.Map"))
    }

    @Test
    fun aMapSetByAModIsNotMistakenForAStoredObject() {
        val h = ObjectHolder()
        val value = mapOf("class" to "Warrior")
        objectTree(h, false).overwrite(Tree.tree("objects.json").put(Properties.simple("any", null, null, value)), true)
        assertEquals(value, h.any)
    }

    @Test
    fun anObjectThatCannotBeBuiltMovesToTheNewNameOfItsOption() {
        val dir = Files.createTempDirectory("oc-missing-class")
        Files.writeString(dir.resolve("objects.json"), """{ "oldMode": { "class": "gone.Mode", "value": "X" }, "flag": true }""")
        val h = ObjectHolder()
        val code = objectTree(h, false)
        code.addMetadata("migrationMap", hashMapOf("oldMode" to "mode"))
        val backend = backend(dir)
        backend.register(code)
        backend.save(code)

        assertEquals(Mode.A, h.mode)
        assertTrue(h.flag)
        val file = JsonFormat.fancyInstance().createParser().parse(Files.readString(dir.resolve("objects.json")))
        assertEquals("gone.Mode", file.get<Any>("mode.class"))
        assertFalse(file.contains("oldMode"))
    }

    @Test
    fun aFileThatIsNotJsonIsStillBackedUpAndReset() {
        val dir = Files.createTempDirectory("oc-invalid")
        Files.writeString(dir.resolve("objects.json"), """{ "flag": true, "mode": """)
        val h = ObjectHolder()
        backend(dir).register(objectTree(h, false))
        assertFalse(h.flag)
        assertEquals("""{ "flag": true, "mode": """, Files.readString(dir.resolve("objects.json.corrupted")))
    }

    private companion object {

        private fun objectTree(h: ObjectHolder, nested: Boolean): Tree {
            val root = Tree.tree("objects.json")
            val t = if (nested) root.getOrPutChild("category") else root
            for (name in listOf("mode", "size", "outer", "tagged", "color", "any", "good", "flag")) {
                t.put(Properties.field<Any?>(name, null, ObjectHolder::class.java.getDeclaredField(name), h))
            }
            return root
        }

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
