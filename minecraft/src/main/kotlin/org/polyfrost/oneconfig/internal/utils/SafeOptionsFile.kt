package org.polyfrost.oneconfig.internal.utils

import java.io.Closeable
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
    private var failureLogged = false
    private var unresolvedLogged = false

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
        if (!unresolvedLogged) LOGGER.warn("Could not resolve {}, writing it directly", file, e)
        unresolvedLogged = true
        null
    }

    /** Replaces `file` with `temporary` unless writing either of them fails, which keeps the old content. */
    @JvmStatic
    fun commit(temporary: File, file: File, writeFailed: Boolean) = commit(temporary, file, writeFailed) { from, to ->
        Files.move(from, to, StandardCopyOption.ATOMIC_MOVE)
    }

    internal fun commit(temporary: File, file: File, writeFailed: Boolean, move: (Path, Path) -> Unit) {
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
            failureLogged = false
        } catch (e: IOException) {
            // dragging a slider saves on every step
            if (!failureLogged) LOGGER.warn("Could not save {}, keeping its previous content", file, e)
            failureLogged = true
        } finally {
            temporary.delete()
        }
    }

    /** Deletes `temporary` after closing `stream`, which Windows needs first. */
    @JvmStatic
    fun discard(temporary: File, stream: Closeable?) {
        try {
            stream?.close()
        } catch (_: IOException) {
            // closing flushes what is left, which can fail again
        }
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
            // the part that needs new disk space goes first, so on most disks running out leaves the old content whole
            try {
                channel.writeFully(bytes, shared, bytes.size)
                channel.writeFully(bytes, 0, shared)
            } catch (e: IOException) {
                channel.truncate(oldSize)
                throw e
            }
            channel.truncate(bytes.size.toLong())
        }
    }

    private fun FileChannel.writeFully(bytes: ByteArray, from: Int, to: Int) {
        val buffer = ByteBuffer.wrap(bytes, from, to - from)
        while (buffer.hasRemaining()) write(buffer, buffer.position().toLong())
    }
}
