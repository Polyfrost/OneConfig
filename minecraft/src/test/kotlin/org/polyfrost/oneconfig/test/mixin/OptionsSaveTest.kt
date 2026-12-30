package org.polyfrost.oneconfig.test.mixin

//? if > 1.8.9 {
import java.nio.file.Files
import java.nio.file.Path
import net.minecraft.SharedConstants
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.Options
import net.minecraft.server.Bootstrap
import net.minecraft.server.packs.repository.PackRepository
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import sun.misc.Unsafe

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
        @Suppress("UNCHECKED_CAST")
        (options.keyMappings as Array<KeyMapping?>)[options.keyMappings.size - 1] = null
        options.save()

        assertEquals("old", Files.readString(file))
        assertEquals(listOf("options.txt"), names())
    }

    private fun names() = Files.list(dir).use { files -> files.map { it.fileName.toString() }.toList() }

    companion object {
        private lateinit var minecraft: Minecraft
        private var previous: Minecraft? = null

        @JvmStatic
        @BeforeAll
        fun bootstrap() {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
            // allocated without its constructor, as a real client needs a window
            val unsafe = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as Unsafe
            minecraft = unsafe.allocateInstance(Minecraft::class.java) as Minecraft
            field<PackRepository>().set(minecraft, PackRepository())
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
//?}
