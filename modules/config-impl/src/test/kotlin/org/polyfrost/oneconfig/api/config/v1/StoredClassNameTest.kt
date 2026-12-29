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
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.OneConfigKeybindAdapter
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import java.awt.Color
import java.awt.Dimension
import java.awt.geom.Point2D
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/**
 * A config file must not be able to pick an arbitrary class to load, initialize and instantiate
 */
class StoredClassNameTest {

    // kept outside the canaries, as touching them would initialize them
    private object Seen {
        val events = ArrayList<String>()
    }

    class Canary {
        val constructed = Seen.events.add("constructed")

        companion object {
            init {
                Seen.events += "initialized"
            }
        }
    }

    enum class EnumCanary {
        A;

        companion object {
            init {
                Seen.events += "enum initialized"
            }
        }
    }

    class AdapterCanary

    open class Shade : Color(1)

    // read by the adapter of Color, like Shade
    class SiblingCanary : Color(2) {
        companion object {
            init {
                Seen.events += "sibling initialized"
            }
        }
    }

    private class CanaryAdapter : Adapter<AdapterCanary, String>() {
        override fun deserialize(`in`: String): AdapterCanary = AdapterCanary().also { Seen.events += "adapter used" }
        override fun serialize(`in`: AdapterCanary): String = "canary"
        override fun getTargetClass(): Class<AdapterCanary> = AdapterCanary::class.java
        override fun getOutputClass(): Class<String> = String::class.java
    }

    class Inner {
        var color: Color = Color(1, 2, 3)
    }

    class Holder {
        var size: Dimension = Dimension(1, 2)
        var point: Point2D = Point2D.Float(3f, 4f)
        var unit: TimeUnit = TimeUnit.DAYS
        var number: Int = 1
        var any: Any = "default"
        var inner: Inner = Inner()
        var shade: Color = Color(1, 2, 3)
        var ownShade: Shade = Shade()
        var flag: Boolean = false
    }

    @Test
    fun objectsRoundTripWithTheirStoredSubtype() {
        val dir = Files.createTempDirectory("oc-classes")
        val saved = Holder()
        saved.size = Dimension(10, 20)
        saved.point = Point2D.Double(5.5, 6.5)
        saved.unit = TimeUnit.HOURS
        saved.any = TimeUnit.SECONDS
        saved.inner.color = Color(7, 8, 9)
        saved.flag = true
        Files.writeString(dir.resolve("classes.json"), NightConfigSerializer.JSON.serialize(codeTree(saved)))

        val loaded = Holder()
        backend(dir).register(codeTree(loaded))

        assertEquals(Dimension(10, 20), loaded.size)
        assertInstanceOf(Point2D.Double::class.java, loaded.point)
        assertEquals(Point2D.Double(5.5, 6.5), loaded.point)
        assertEquals(TimeUnit.HOURS, loaded.unit)
        assertEquals(TimeUnit.SECONDS, loaded.any)
        assertEquals(Color(7, 8, 9), loaded.inner.color)
        assertTrue(loaded.flag)
    }

    @Test
    fun aClassTheOptionDoesNotAllowIsNeitherInitializedNorBuilt() {
        ObjectSerializer.INSTANCE.registerTypeAdapter(CanaryAdapter())
        // a class literal does not initialize the class
        val canaries = listOf(
            """{ "class": "${Canary::class.java.name}" }""",
            """{ "class": "${EnumCanary::class.java.name}", "value": "A" }""",
            """{ "class": "${AdapterCanary::class.java.name}", "value": "x" }""",
        )
        for (canary in canaries) for (option in listOf("size", "point", "unit", "number", "inner", "removed")) {
            check(canary, option, canary)
        }
        check(canaries[0], "any", canaries[0])
        val sibling = """{ "class": "${SiblingCanary::class.java.name}", "value": [1, 2, 3, 4] }"""
        for (option in listOf("ownShade", "size", "removed")) check(sibling, option, sibling)
        for (canary in canaries) check(canary, "inner", """{ "class": "${Inner::class.java.name}", "color": $canary }""")
    }

    @Test
    fun aProfileSwitchDoesNotBuildAClassTheOptionDoesNotAllow() {
        ObjectSerializer.INSTANCE.registerTypeAdapter(CanaryAdapter())
        val profile = "oc_stored_class_profile"
        val canary = """{ "class": "${AdapterCanary::class.java.name}", "value": "x" }"""
        ConfigManager.active().register(codeTree(Holder()))
        val dir = Files.createDirectories(ConfigManager.profileDir(profile))
        Files.writeString(dir.resolve("classes.json"), """{ "size": $canary, "number": $canary, "inner": $canary }""")
        try {
            ConfigManager.openProfile(profile)
            assertEquals(emptyList<String>(), Seen.events)
        } finally {
            ConfigManager.openProfile("")
            ConfigManager.deleteProfile(profile)
            ConfigManager.active().delete("classes.json")
        }
    }

    private fun check(canary: String, option: String, stored: String) {
        val case = "$canary for $option"
        val dir = Files.createTempDirectory("oc-classes")
        val file = dir.resolve("classes.json")
        Files.writeString(file, """{ "$option": $stored, "flag": true }""")
        val h = Holder()
        val defaultSize = h.size
        val code = codeTree(h)
        val backend = backend(dir)

        Tree.beginFailureCollection()
        assertDoesNotThrow({ backend.register(code) }, case)
        assertTrue(Tree.endFailureCollection().isEmpty(), "$case: a kept value is not a reset")
        assertTrue(backend.save(code), case)

        assertEquals(emptyList<String>(), Seen.events, case)
        assertSame(defaultSize, h.size, case)
        assertEquals(Dimension(1, 2), h.size, case)
        assertEquals(Point2D.Float(3f, 4f), h.point, case)
        assertEquals(TimeUnit.DAYS, h.unit, case)
        assertEquals(1, h.number, case)
        assertEquals("default", h.any, case)
        assertTrue(h.flag, "$case: the valid sibling option must still load from disk")
        assertFalse(Files.exists(dir.resolve("classes.json.corrupted")), case)
        if (stored == canary) assertTrue(Files.readString(file).contains(canary.split('"')[3]), "$case: the stored value must stay")
    }

    @Test
    fun anOptionOfAnyTypeCanStillHoldTheClassItAlreadyHolds() {
        val saved = Holder().also { it.any = Dimension(5, 6) }
        val loaded = Holder().also { it.any = Dimension(1, 2) }

        codeTree(loaded).overwrite(NightConfigSerializer.JSON.deserialize(NightConfigSerializer.JSON.serialize(codeTree(saved))), true)

        assertEquals(Dimension(5, 6), loaded.any)
    }

    @Test
    fun anOptionOfAnyTypeCanGoBackToTheClassOfItsDefault() {
        val h = Holder().also { it.any = Dimension(5, 6) }
        val code = codeTree(h)
        Config.captureDefaults(code)
        val backup = NightConfigSerializer.JSON.serialize(code)
        h.any = Point2D.Double(1.0, 2.0)

        code.overwrite(NightConfigSerializer.JSON.deserialize(backup), true)

        assertEquals(Dimension(5, 6), h.any)
    }

    class Binds {
        var bind: BindNotInScreen = BindNotInScreen(intArrayOf(1), null, 0, 0L) { true }
    }

    @Test
    fun aKeybindOptionTakesTheKeysOfAnotherKindAndKeepsItsOwn() {
        ObjectSerializer.INSTANCE.registerTypeAdapter(OneConfigKeybindAdapter())
        val h = Binds()
        val code = Tree.tree("binds.json").put(Properties.field<Any?>("bind", null, Binds::class.java.getDeclaredField("bind"), h))
        val saved = """{ "bind": { "class": "${OneConfigKeybind::class.java.name}", "keyCodes": [4], "durationNanos": 7 } }"""

        code.overwrite(NightConfigSerializer.JSON.deserialize(saved), true)

        assertEquals(7L, h.bind.durationNanos)
    }

    class BindCanary : OneConfigKeybind(null, null, 0, 0L, { true }) {
        companion object {
            init {
                Seen.events += "keybind initialized"
            }
        }
    }

    @Test
    fun aKeybindOptionDoesNotInitializeAnotherKindToReadIt() {
        ObjectSerializer.INSTANCE.registerTypeAdapter(OneConfigKeybindAdapter())
        val h = Binds()
        val code = Tree.tree("binds.json").put(Properties.field<Any?>("bind", null, Binds::class.java.getDeclaredField("bind"), h))
        val saved = """{ "bind": { "class": "${BindCanary::class.java.name}", "durationNanos": 7 } }"""

        code.overwrite(NightConfigSerializer.JSON.deserialize(saved), true)

        assertEquals(7L, h.bind.durationNanos)
        assertEquals(emptyList<String>(), Seen.events)
    }

    class OwnFormatBind(duration: Long) : OneConfigKeybind(null, null, 0, duration, { true })

    private class OwnFormatAdapter : Adapter<OwnFormatBind, Long>() {
        override fun deserialize(`in`: Long): OwnFormatBind = OwnFormatBind(`in`)
        override fun serialize(`in`: OwnFormatBind): Long = `in`.durationNanos
        override fun getTargetClass(): Class<OwnFormatBind> = OwnFormatBind::class.java
        override fun getOutputClass(): Class<Long> = Long::class.javaObjectType
    }

    @Test
    fun aKeybindWithItsOwnAdapterIsReadByIt() {
        ObjectSerializer.INSTANCE.registerTypeAdapter(OneConfigKeybindAdapter())
        ObjectSerializer.INSTANCE.registerTypeAdapter(OwnFormatAdapter())
        val h = Entry().also { it.bind = OwnFormatBind(7L) }
        val code = Tree.tree("binds.json").put(Properties.field<Any?>("bind", null, Entry::class.java.getDeclaredField("bind"), h))
        val saved = NightConfigSerializer.JSON.serialize(code)
        for (now in listOf(OwnFormatBind(1L), OneConfigKeybind(null, null, 0, 1L) { true })) {
            h.bind = now
            code.overwrite(NightConfigSerializer.JSON.deserialize(saved), true)
            assertEquals(7L, h.bind?.durationNanos, now.javaClass.name)
        }
    }

    @Test
    fun anOptionThatCannotBeSetDoesNotBuildTheObjectEither() {
        val option = Properties.functional<Int>({ 2 }, { error("cannot be set") }, "value", null, null, Int::class.javaObjectType)
        option.addMetadata("default", 1)
        val code = Tree.tree("classes.json").put(option)
        val file = """{ "value": { "class": "${EnumCanary::class.java.name}", "value": "A" } }"""

        assertEquals(emptyList<String>(), Tree.collectFailures { code.overwrite(NightConfigSerializer.JSON.deserialize(file), true) })

        assertEquals(emptyList<String>(), Seen.events)
        assertTrue(NightConfigSerializer.JSON.serialize(code).contains("EnumCanary"))
    }

    class CustomBind : OneConfigKeybind(null, null, 0, 5L, { true })

    @Test
    fun theDefaultOfACustomKeybindIsACopy() {
        ObjectSerializer.INSTANCE.registerTypeAdapter(OneConfigKeybindAdapter())
        val live = CustomBind()
        val copy = Config.copyDefault(OneConfigKeybind::class.java, live)
        live.durationNanos = 9L
        assertEquals(5L, (copy as OneConfigKeybind).durationNanos)
    }

    class Consumed(val content: String)

    private class ConsumingAdapter : Adapter<Consumed, MutableMap<String, Any>>() {
        override fun deserialize(`in`: MutableMap<String, Any>): Consumed = Consumed(`in`.remove("content") as String)
        override fun serialize(`in`: Consumed): MutableMap<String, Any> = hashMapOf("content" to `in`.content)
        override fun getTargetClass(): Class<Consumed> = Consumed::class.java

        @Suppress("UNCHECKED_CAST") // a class has no type arguments
        override fun getOutputClass(): Class<MutableMap<String, Any>> = MutableMap::class.java as Class<MutableMap<String, Any>>
    }

    // the tree with a config's defaults is kept and applied on every reset
    @Test
    fun aFilesTreeCanBeAppliedMoreThanOnce() {
        ObjectSerializer.INSTANCE.registerTypeAdapter(ConsumingAdapter())
        val file = NightConfigSerializer.JSON.deserialize("""{ "value": { "class": "${Consumed::class.java.name}", "content": "saved" } }""")
        val option = Properties.simple("value", null, null, Consumed("default"))
        val code = Tree.tree("consumed.json").put(option)
        repeat(2) {
            option.set(Consumed("changed"))
            code.overwrite(file, true)
            assertEquals("saved", option.get()?.content)
        }
    }

    @Test
    fun anObjectItsOptionRefusesStaysInTheFile() {
        val option = Properties.functional<Color>({ Color(1, 2, 3) }, { error("cannot be set") }, "color", null, null, Color::class.java)
        val flag = Properties.simple("flag", null, null, false)
        val code = Tree.tree("classes.json").put(option, flag)
        val file = """{ "color": { "class": "java.awt.Color", "value": [7, 8, 9, 255] }, "flag": true }"""

        assertEquals(emptyList<String>(), Tree.collectFailures { code.overwrite(NightConfigSerializer.JSON.deserialize(file), true) })

        assertEquals(true, flag.get())
        val saved = NightConfigSerializer.JSON.deserialize(NightConfigSerializer.JSON.serialize(code))
        assertEquals(Color(7, 8, 9), saved.getProp("color").get())
    }

    // migrations edit the tree of one file and merge it into that of another
    @Test
    fun aValueChangedInAFilesTreeIsMergedIntoAnother() {
        val file = NightConfigSerializer.JSON.serialize(codeTree(Holder()))
        val from = NightConfigSerializer.JSON.deserialize(file)
        val into = NightConfigSerializer.JSON.deserialize(file)
        from.getProp("unit").setAs(TimeUnit.HOURS)

        into.overwrite(from, true)

        val loaded = Holder()
        codeTree(loaded).overwrite(NightConfigSerializer.JSON.deserialize(NightConfigSerializer.JSON.serialize(into)), true)
        assertEquals(TimeUnit.HOURS, loaded.unit)
    }

    class Entry {
        var bind: OneConfigKeybind? = null
    }

    @Test
    fun aKeybindInAListKeepsItsKind() {
        ObjectSerializer.INSTANCE.registerTypeAdapter(OneConfigKeybindAdapter())
        val field = Entry::class.java.getDeclaredField("bind")
        var entries = emptyList<Entry>()
        val list = TreeList.property("list", null, null, { entries }, { entries = it }, ::Entry, { entry, _ -> Tree.tree().put(Properties.field<Any?>("bind", null, field, entry)) })
        val saved = Entry().also { it.bind = BindNotInScreen(intArrayOf(4), null, 0, 0L) { true } }

        list.setAs(requireNotNull(TreeList.of(list)).encode(listOf(saved)))

        assertInstanceOf(BindNotInScreen::class.java, entries.single().bind)
    }

    // the HUD editor reads where a HUD goes this way before the HUD is there
    @Test
    fun readingAFileDirectlyOnlyBuildsWhatNeedsNoType() {
        val saved = Holder().also { it.unit = TimeUnit.HOURS }
        val read = NightConfigSerializer.JSON.deserialize(NightConfigSerializer.JSON.serialize(codeTree(saved)))

        assertEquals(TimeUnit.HOURS, read.getProp("unit").get())
        assertEquals(1, (read.getProp("size").get() as Map<*, *>)["width"])
    }

    private companion object {

        // every NightConfig serializer writes strings
        @Suppress("UNCHECKED_CAST")
        private fun backend(dir: Path): FileBackend = FileBackend(dir, *NightConfigSerializer.ALL as Array<FileSerializer<String>>)

        private fun codeTree(h: Holder): Tree {
            val t = Tree.tree("classes.json")
            for (name in listOf("size", "point", "unit", "number", "any", "inner", "shade", "ownShade", "flag")) {
                t.put(Properties.field<Any?>(name, null, Holder::class.java.getDeclaredField(name), h))
            }
            return t
        }
    }
}
