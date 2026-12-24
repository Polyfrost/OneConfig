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

import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CountDownLatch

class NetworkUtilsTest {
    @Test
    fun downloadOnlyReplacesTargetWhenComplete(@TempDir dir: Path) {
        val release = CountDownLatch(1)
        val server = HttpServer.create(InetSocketAddress(InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)), 0), 0)
        server.createContext("/ok") { exchange ->
            val body = "new".toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { out ->
                out.write(body)
            }
        }
        server.createContext("/stall") { exchange ->
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.write(ByteArray(1024))
            exchange.responseBody.flush()
            // outlive the client's read timeout so the transfer fails mid-stream
            try {
                release.await()
            } catch (_: InterruptedException) {
                // the exchange is closed below either way
            }
            exchange.close()
        }
        server.start()
        val base = "http://127.0.0.1:" + server.address.port
        val target = dir.resolve("file.bin")
        try {
            Files.writeString(target, "old")
            assertFalse(NetworkUtils.downloadFile(base + "/stall", target, NetworkUtils.DEF_AGENT, 500, false))
            assertEquals("old", Files.readString(target))
            // the default executor serves one exchange at a time
            release.countDown()

            assertTrue(NetworkUtils.downloadFile(base + "/ok", target, NetworkUtils.DEF_AGENT, 500, false))
            assertEquals("new", Files.readString(target))
        } finally {
            release.countDown()
            server.stop(0)
        }
        Files.list(dir).use { files ->
            assertEquals(listOf(target), files.toList())
        }
    }
}
