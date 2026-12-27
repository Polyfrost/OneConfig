/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2024 Polyfrost.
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

package org.polyfrost.oneconfig.api.config.v1.internal

import org.jetbrains.annotations.ApiStatus
import java.io.FileOutputStream
import java.io.IOException
import java.io.SyncFailedException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.ThreadLocalRandom

@ApiStatus.Internal
public object AtomicFiles {

    /**
     * Replaces `file` with `bytes` through a uniquely named sibling temp file, so readers, crashes and
     * concurrent writers only ever see a complete version. The temp file is flushed to disk before the rename,
     * because a power loss can otherwise keep the rename but lose the content. The parent directory must already exist.
     */
    @Throws(IOException::class)
    @JvmStatic
    public fun write(file: Path, bytes: ByteArray) {
        val parent = file.parent ?: throw NoSuchFileException(file.toString())
        // not Files.createTempFile, which makes the file owner-only on POSIX instead of applying the umask
        val suffix = java.lang.Long.toUnsignedString(ThreadLocalRandom.current().nextLong(), 36)
        val temporary = Files.createFile(parent.resolve("." + file.fileName + "." + suffix + ".tmp"))
        try {
            FileOutputStream(temporary.toFile()).use { out ->
                out.write(bytes)
                try {
                    out.fd.sync()
                } catch (_: SyncFailedException) {
                    // some network and virtual file systems can't flush, and the write itself is still good
                }
            }
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING)
            }
        } /* J2K: multi-catch */  catch (failure: IOException) {
            try {
                Files.deleteIfExists(temporary)
            } catch (cleanupFailure: IOException) {
                failure.addSuppressed(cleanupFailure)
            }
            throw failure
        } catch (failure: RuntimeException) {
            try {
                Files.deleteIfExists(temporary)
            } catch (cleanupFailure: IOException) {
                failure.addSuppressed(cleanupFailure)
            }
            throw failure
        }
    }

    /**
     * [Writes][write] `bytes` unless `file` already holds exactly them.
     *
     * @return whether the file was written
     */
    @Throws(IOException::class)
    @JvmStatic
    public fun writeIfChanged(file: Path, bytes: ByteArray): Boolean {
        if (hasContent(file, bytes)) return false
        write(file, bytes)
        return true
    }

    private fun hasContent(file: Path, bytes: ByteArray): Boolean = try {
        Files.isRegularFile(file) && Files.size(file) == bytes.size.toLong() && Files.readAllBytes(file).contentEquals(bytes)
    } catch (_: IOException) {
        false
    }
}
