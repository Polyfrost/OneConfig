package org.polyfrost.oneconfig.internal.utils

import java.io.File
import java.io.IOException
import java.nio.file.FileSystemException
import java.nio.file.Files
import java.nio.file.Path
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class SafeOptionsFileTest {
    @TempDir
    lateinit var dir: Path

    private val options get() = dir.resolve("options.txt")

    @Test
    fun touchesOnlyOptionsAndOneFileBesideIt() {
        Files.writeString(options, "old")
        Files.writeString(dir.resolve("servers.dat"), "servers")

        val temporary = temporary().toPath()
        assertEquals(options.toRealPath().parent, temporary.parent)
        Files.writeString(temporary, "new")
        assertEquals("old", Files.readString(options))
        SafeOptionsFile.commit(temporary.toFile(), options.toFile(), false)

        assertEquals(mapOf("options.txt" to "new", "servers.dat" to "servers"), files())
    }

    @Test
    fun createsAMissingFile() {
        save("new")

        assertEquals(mapOf("options.txt" to "new"), files())
    }

    @Test
    fun aFailedWriteKeepsTheOldFile() {
        Files.writeString(options, "old")
        save("ne", writeFailed = true)

        assertEquals(mapOf("options.txt" to "old"), files())
    }

    @Test
    fun aRefusedMoveStillSaves() {
        for (content in listOf("a much longer file", "same", "x", "")) {
            Files.writeString(options, "four")
            save(content) { from, to -> throw FileSystemException(from.toString(), to.toString(), "in use by another process") }

            assertEquals(mapOf("options.txt" to content), files())
        }
    }

    @Test
    fun aReadOnlyFileIsLeftToVanilla() {
        Files.writeString(options, "old")
        assumeTrue(options.toFile().setReadOnly() && !Files.isWritable(options))

        assertNull(SafeOptionsFile.temporary(options.toFile()))
    }

    @Test
    fun aLinkStaysALink() {
        val shared = Files.createDirectory(dir.resolve("shared")).resolve("options.txt")
        val linked = try {
            Files.createSymbolicLink(options, Path.of("shared", "options.txt"))
        } catch (_: IOException) {
            null
        }
        assumeTrue(linked != null, "this system does not allow links")

        for (content in listOf("first", "second")) {
            save(content)
            assertTrue(Files.isSymbolicLink(options))
            assertEquals(content, Files.readString(shared))
        }
    }

    private fun save(content: String, writeFailed: Boolean = false, move: ((Path, Path) -> Unit)? = null) {
        val file = options.toFile()
        val temporary = temporary()
        temporary.writeText(content)
        if (move == null) SafeOptionsFile.commit(temporary, file, writeFailed) else SafeOptionsFile.commit(temporary, file, writeFailed, move)
    }

    private fun temporary(): File = checkNotNull(SafeOptionsFile.temporary(options.toFile()))

    private fun files(): Map<String, String> = Files.list(dir).use { files ->
        files.toList().associate { it.fileName.toString() to Files.readString(it) }
    }
}
