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
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.core.Logger
import org.apache.logging.log4j.core.appender.WriterAppender
import org.apache.logging.log4j.core.layout.PatternLayout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.FileNotFoundException
import java.io.StringWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CountDownLatch

class NetworkUtilsTest {
    @Test
    fun failedRequestsLeaveTheQueryAndUserInfoOutOfTheLog(@TempDir dir: Path) {
        val server = HttpServer.create(InetSocketAddress(InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)), 0), 0)
        server.createContext("/moved") { exchange ->
            exchange.responseHeaders.add("Location", "/elsewhere?" + exchange.requestURI.query)
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        for ((path, status) in mapOf("/missing" to 404, "/broken" to 500, "/elsewhere" to 404)) {
            server.createContext(path) { exchange ->
                val body = ("no " + exchange.requestURI).toByteArray(StandardCharsets.UTF_8)
                exchange.sendResponseHeaders(status, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }
        }
        server.createContext("/token") { exchange ->
            val more = "&token=hunter2"
            val moved = !exchange.requestURI.query.endsWith(more)
            if (moved) exchange.responseHeaders.add("Location", exchange.requestURI.toString() + more)
            exchange.sendResponseHeaders(if (moved) 302 else 404, -1)
            exchange.close()
        }
        server.createContext("/echo") { exchange ->
            val body = "can't read https://files.example.com/page?latitude=52.5".toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(400, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        val address = "127.0.0.1:" + server.address.port
        val query = "?latitude=52.5&longitude=13.4#13.4"
        try {
            val log = logOf {
                for (path in listOf("/missing", "/broken", "/moved")) {
                    val url = "http://luna:hunter2@$address$path$query"
                    assertNull(NetworkUtils.getString(url))
                    assertNull(NetworkUtils.postJson(url, "{}"))
                    assertFalse(NetworkUtils.downloadFile(url, dir.resolve("file.bin")))
                }
                assertNull(NetworkUtils.getString("nowhere/forecast$query"))
                assertNull(NetworkUtils.getString("http://luna:hunter2@[::1/forecast$query"))
                assertNull(NetworkUtils.getString("http://luna:hunter2@[::1?mail=a@example.com"))
                assertNull(NetworkUtils.getString("HTTP://$address/missing?city=Los Angeles&latitude=52.5 "))
                assertNull(NetworkUtils.postJson("http://$address/echo", "{}"))
                assertNull(NetworkUtils.getString("http://$address/token?units=metric"))
                assertNull(NetworkUtils.getString("nothing://luna:hunter2@$address/forecast$query"))
            }
            for (path in listOf("/missing", "/broken", "/moved", "/elsewhere")) assertTrue(log.contains("http://$address$path"), log)
            assertTrue(log.contains("nowhere/forecast"), log)
            for (secret in listOf("latitude", "52.5", "13.4", "Angeles", "luna", "hunter2")) assertFalse(log.contains(secret), log)

            val thrown = assertThrows(FileNotFoundException::class.java) { NetworkUtils.setupConnection("http://$address/missing$query") }
            assertEquals("http://$address/missing", thrown.message)
        } finally {
            server.stop(0)
        }
    }

    private fun logOf(action: () -> Unit): String {
        val out = StringWriter()
        val logger = LogManager.getLogger("OneConfig/Network") as Logger
        val layout = PatternLayout.newBuilder().withPattern("%m%n%throwable{full}").build()
        val appender = WriterAppender.createAppender(layout, null, out, "captured", false, true)
        appender.start()
        logger.addAppender(appender)
        try {
            action()
        } finally {
            logger.removeAppender(appender)
        }
        return out.toString()
    }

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
