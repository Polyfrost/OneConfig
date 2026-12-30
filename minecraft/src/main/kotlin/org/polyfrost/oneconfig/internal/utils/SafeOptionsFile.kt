package org.polyfrost.oneconfig.internal.utils

import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.FileSystemException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.UUID
import org.apache.logging.log4j.LogManager

/**
 * Lets options.txt be written to a sibling file which only replaces it once complete.
 *
 * Vanilla empties the file before writing it and ignores write errors, so a full disk would lose every setting.
 */
object SafeOptionsFile {
    private val LOGGER = LogManager.getLogger("OneConfig/Options")

    /** Returns the file to write instead of `file`, or null if only `file` itself can be written. */
    @JvmStatic
    fun temporary(file: File): File? = try {
        val target = target(file.toPath())
        val folder = target.parent
        if (folder == null || !Files.isWritable(folder) || (Files.exists(target) && !Files.isWritable(target))) {
            null
        } else {
            folder.resolve(".${target.fileName}.${UUID.randomUUID()}.tmp").toFile()
        }
    } catch (e: IOException) {
        LOGGER.warn("Could not resolve {}, writing it directly", file, e)
        null
    }

    /** Replaces `file` with `temporary` and returns whether it now holds the new content. */
    @JvmStatic
    fun commit(temporary: File, file: File, writeFailed: Boolean): Boolean = commit(temporary, file, writeFailed) { from, to ->
        Files.move(from, to, StandardCopyOption.ATOMIC_MOVE)
    }

    internal fun commit(temporary: File, file: File, writeFailed: Boolean, move: (Path, Path) -> Unit): Boolean {
        try {
            if (writeFailed) throw IOException("Could not write $temporary")
            val target = target(file.toPath())
            try {
                move(temporary.toPath(), target)
            } catch (e: FileSystemException) {
                // Windows refuses to replace a file another program has open, but can still allow writing to it
                try {
                    overwrite(target, Files.readAllBytes(temporary.toPath()))
                } catch (failure: IOException) {
                    failure.addSuppressed(e)
                    throw failure
                }
            }
            return true
        } catch (e: IOException) {
            LOGGER.warn("Could not save {}, keeping its previous content", file, e)
            return false
        } finally {
            discard(temporary)
        }
    }

    @JvmStatic
    fun discard(temporary: File) {
        temporary.delete()
    }

    private fun target(file: Path): Path = when {
        Files.exists(file) -> file.toRealPath()
        Files.isSymbolicLink(file) -> file.toAbsolutePath().resolveSibling(Files.readSymbolicLink(file))
        else -> file.toAbsolutePath()
    }

    private fun overwrite(target: Path, bytes: ByteArray) {
        FileChannel.open(target, StandardOpenOption.WRITE).use { channel ->
            val oldSize = channel.size()
            val shared = minOf(oldSize, bytes.size.toLong()).toInt()
            // the part that needs new disk space goes first, so running out leaves the old content whole
            try {
                channel.writeFully(bytes, shared, bytes.size)
            } catch (e: IOException) {
                channel.truncate(oldSize)
                throw e
            }
            channel.writeFully(bytes, 0, shared)
            channel.truncate(bytes.size.toLong())
        }
    }

    private fun FileChannel.writeFully(bytes: ByteArray, from: Int, to: Int) {
        val buffer = ByteBuffer.wrap(bytes, from, to - from)
        while (buffer.hasRemaining()) write(buffer, buffer.position().toLong())
    }
}
