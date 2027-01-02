package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.Accordion
import org.polyfrost.oneconfig.api.config.v1.annotations.DependsOn
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.platform.v1.I18nPlatform
import java.nio.file.Files

class SaveUpdatesDisplayTest {

    // the options are read through reflection by the config system
    class DirectlySetConfig : Config(ID, "Save Updates Display", Category.QOL) {

        @Accordion(title = "Nested")
        object Nested {
            @Switch(title = "Inner") @JvmField var inner: Boolean = true
        }

        init {
            hideIf("detail") { !shown }
            hideIf("Nested.inner") { !shown }
        }

        companion object {
            @Switch(title = "Shown") @JvmField var shown: Boolean = false
            @Switch(title = "Detail") @JvmField var detail: Boolean = true
        }
    }

    class Entry {
        @Switch(title = "Shown") @JvmField var shown: Boolean = false
        @DependsOn("shown") @Switch(title = "Detail") @JvmField var detail: Boolean = true
    }

    class PlainI18nPlatform : I18nPlatform {
        override fun translate(key: String, fallback: String?, vararg args: Any?): Any = fallback ?: key

        override fun getUnformattedText(component: Any?): String = component?.toString().orEmpty()
    }

    @Test
    fun savingUpdatesOptionsWhichDependOnDirectlySetFields() {
        Files.deleteIfExists(ConfigManager.active().folder.resolve(ID))
        val config = DirectlySetConfig()
        config.preload()
        config.initialize(false)
        assertDisplay(config, Property.Display.HIDDEN)

        DirectlySetConfig.shown = true
        config.save()
        assertDisplay(config, Property.Display.SHOWN)
    }

    @Test
    fun savingUpdatesOptionsOfListEntries() {
        Files.deleteIfExists(ConfigManager.active().folder.resolve(LIST_ID))
        val entry = Entry()
        var entries = listOf(entry)
        val list = TreeList.property("entries", null, null, { entries }, { entries = it }, ::Entry, { it, _ -> treeFromObject(it) })
        val config = object : Config(LIST_ID, "Save Updates List Display", Category.QOL) {
            override fun makeTree(): Tree = Tree.tree(LIST_ID).put(list)
        }
        config.preload()
        val detail = TreeList.of(list)!!.trees().single().getProp("detail")
        assertEquals(Property.Display.DISABLED, detail.display)

        entry.shown = true
        config.save()
        assertEquals(Property.Display.SHOWN, detail.display)

        list.setAs(listOf(mapOf("shown" to false)))
        entries.single().shown = true
        config.save()
        assertEquals(Property.Display.SHOWN, TreeList.of(list)!!.trees().single().getProp("detail").display)
    }

    private fun assertDisplay(config: Config, expected: Property.Display) {
        for (id in arrayOf("detail", "Nested.inner")) assertEquals(expected, config.getProperty(id).display, id)
    }

    private companion object {
        private const val ID = "save_updates_display_test.json"
        private const val LIST_ID = "save_updates_list_display_test.json"
    }
}
