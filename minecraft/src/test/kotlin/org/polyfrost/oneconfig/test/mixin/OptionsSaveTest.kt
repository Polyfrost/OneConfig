package org.polyfrost.oneconfig.test.mixin

import java.nio.file.Files
import java.nio.file.Path
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.Options
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
//? if = 1.8.9 {
/*import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assumptions.assumeTrue
*///?}
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import sun.misc.Unsafe

//? if = 1.21.1 {
/*import com.mojang.blaze3d.platform.Window
import java.util.Optional
*///?}

//? if > 1.8.9 {
import net.minecraft.SharedConstants
import net.minecraft.server.Bootstrap
import net.minecraft.server.packs.repository.PackRepository
//?}

class OptionsSaveTest {
    @TempDir
    lateinit var dir: Path

    @Test
    fun savesEveryOption() {
        val options = Options(minecraft, dir.toFile())
        val file = dir.resolve("options.txt")
        Files.writeString(file, "old")
        options.save()

        val lines = Files.readAllLines(file)
        //? if > 1.8.9
        assertTrue(lines.first().startsWith("version:"), lines.first())
        assertEquals(options.keyMappings.size, lines.count { it.startsWith("key_") })
        assertTrue(lines.any { it.startsWith("soundCategory_music:") })
        assertTrue(lines.last().startsWith("modelPart_"), lines.last())
        assertEquals(listOf("options.txt"), names())
    }

    @Test
    fun aSaveThatFailsPartwayKeepsTheOldFile() {
        val options = Options(minecraft, dir.toFile())
        val file = dir.resolve("options.txt")
        Files.writeString(file, "old")
        // a missing key binding makes vanilla fail partway through the save
        @Suppress("UNCHECKED_CAST")
        (options.keyMappings as Array<KeyMapping?>)[options.keyMappings.size - 1] = null
        options.save()

        assertEquals("old", Files.readString(file))
        assertEquals(listOf("options.txt"), names())
    }

    //? if = 1.8.9 {
    /*@Test
    fun unknownLinesAreMergedOnlyIntoASavedFile() {
        val file = dir.resolve("options.txt")
        val before = "unknownOption:1\noneconfig_legacy_resourcePacks:[\"legacy.zip\"]\nresourcePacks:[\"file/modern.zip\"]\n"
        Files.writeString(file, before)
        val options = Options(minecraft, dir.toFile())

        val key = options.keyMappings[0]
        // a missing key binding makes vanilla fail partway through the save
        @Suppress("UNCHECKED_CAST")
        val mappings = options.keyMappings as Array<KeyMapping?>
        Files.writeString(file, before)
        mappings[0] = null
        options.save()
        assertEquals(before, Files.readString(file))

        mappings[0] = key
        options.save()
        val lines = Files.readAllLines(file)
        assertTrue("unknownOption:1" in lines)
        assertTrue("resourcePacks:[\"file/modern.zip\"]" in lines)
        assertTrue("oneconfig_legacy_resourcePacks:[\"legacy.zip\"]" in lines)
        assertEquals(options.keyMappings.size, lines.count { it.startsWith("key_") })
        assertEquals(listOf("options.txt"), names())
    }

    @Test
    fun unknownLinesAreKeptWhenOnlyTheFileItselfCanBeWritten() {
        val file = dir.resolve("options.txt")
        Files.writeString(file, "unknownOption:1\n")
        val options = Options(minecraft, dir.toFile())
        dir.toFile().setWritable(false)
        try {
            assumeTrue(!Files.isWritable(dir), "this system does not enforce read-only folders")
            options.save()
        } finally {
            dir.toFile().setWritable(true)
        }

        val lines = Files.readAllLines(file)
        assertTrue("unknownOption:1" in lines)
        assertEquals(options.keyMappings.size, lines.count { it.startsWith("key_") })
    }

    @Test
    fun aFailedMergeKeepsTheOldFile() {
        val file = dir.resolve("options.txt")
        Files.writeString(file, "unknownOption:1\n")
        val options = Options(minecraft, dir.toFile())
        options.save()
        val before = Files.readAllBytes(file)

        var blocked = 0
        // vanilla has its file open when it asks for the name, so only the merge that follows is refused
        options.keyMappings[0] = object : KeyMapping("oneconfig.test", 0, "oneconfig.test") {
            override fun getName(): String {
                Files.list(dir).use { files -> files.filter { it != file }.forEach { if (it.toFile().setReadOnly() && !Files.isWritable(it)) blocked++ } }
                return super.getName()
            }
        }
        options.save()

        assumeTrue(blocked > 0, "this system does not enforce read-only files")
        assertArrayEquals(before, Files.readAllBytes(file))
        assertEquals(listOf("options.txt"), names())
    }
    *///?}

    private fun names() = Files.list(dir).use { files -> files.filter(Files::isRegularFile).map { it.fileName.toString() }.toList() }

    companion object {
        private lateinit var minecraft: Minecraft
        private var previous: Minecraft? = null

        @JvmStatic
        @BeforeAll
        fun bootstrap() {
            //? if > 1.8.9 {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
            //?}
            // allocated without its constructor, as a real client needs a window
            val unsafe = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as Unsafe
            minecraft = unsafe.allocateInstance(Minecraft::class.java) as Minecraft
            //? if > 1.8.9
            field<PackRepository>().set(minecraft, PackRepository())
            //? if = 1.21.1 {
            /*val window = unsafe.allocateInstance(Window::class.java)
            Window::class.java.declaredFields.first { it.type == Optional::class.java }.apply { isAccessible = true }.set(window, Optional.empty<Any>())
            field<Window>().set(minecraft, window)
            *///?}
            previous = Minecraft.getInstance()
            field<Minecraft>().set(null, minecraft)
        }

        @JvmStatic
        @AfterAll
        fun restore() = field<Minecraft>().set(null, previous)

        private inline fun <reified T> field() =
            Minecraft::class.java.declaredFields.first { it.type == T::class.java }.apply { isAccessible = true }
    }
}
