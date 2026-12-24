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

package org.polyfrost.oneconfig.utils.v1

import org.apache.logging.log4j.LogManager
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat

/**
 * Utility class for I/O operations
 */
public object IOUtils {
    private val LOGGER = LogManager.getLogger("OneConfig/IO")

    /**
     * Gets the SHA-256 hash of a file
     *
     * @param path The file to hash
     * @return The SHA-256 hash of the file
     */
    @JvmStatic
    public fun getFileChecksum(path: Path): String {
        try {
            Files.newInputStream(path).use { inputStream ->
                val digest = MessageDigest.getInstance("SHA-256")
                val bytesBuffer = ByteArray(1024)
                while (true) {
                    val bytesRead = inputStream.read(bytesBuffer)
                    if (bytesRead == -1) break
                    digest.update(bytesBuffer, 0, bytesRead)
                }

                return convertByteArrayToHexString(digest.digest())
            }
        } catch (e: Exception) {
            LOGGER.error("Failed to get {} checksum", path.toString(), e)
        }
        return ""
    }

    private fun convertByteArrayToHexString(arrayBytes: ByteArray): String {
        val stringBuffer = StringBuilder()
        val format = HexFormat.of()
        for (arrayByte in arrayBytes) {
            stringBuffer.append(format.toHighHexDigit(arrayByte.toInt()))
            stringBuffer.append(format.toLowHexDigit(arrayByte.toInt()))
        }
        return stringBuffer.toString()
    }
}
