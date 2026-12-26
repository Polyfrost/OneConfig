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
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Collections
import java.util.concurrent.CompletableFuture
import java.util.zip.GZIPInputStream

/**
 * Utility class for accessing the internet
 */
public object NetworkUtils {
    private val LOGGER = LogManager.getLogger("OneConfig/Network")
    private val USER_INFO = Regex("//([^/]*)@")
    private val ANY_URL = Regex("\\b[a-zA-Z][\\w+.-]{0,30}://\\S+")
    public const val DEF_AGENT: String = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36"

    /**
     * Gets the contents of a URL as a String
     *
     * @param url       The URL to read
     * @param userAgent The user agent to use
     * @param timeout   The timeout in milliseconds
     * @param useCaches Whether to use caches
     * @return The contents of the URL or `null` if the request failed
     */
    @JvmStatic
    public fun getString(url: String, userAgent: String, timeout: Int, useCaches: Boolean): String? {
        val sb = StringBuilder()
        try {
            BufferedReader(InputStreamReader(setupConnection(url, userAgent, timeout, useCaches), StandardCharsets.UTF_8)).use { input ->
                while (true) {
                    val line = input.readLine() ?: break
                    sb.append(line).append('\n')
                }
            }
        } catch (e: Exception) {
            LOGGER.error("Failed to getString from {}", withoutQuery(url), withoutQueries(e, url))
            return null
        }
        return sb.toString()
    }

    /**
     * Gets the contents of a URL as a String
     *
     * @param url The URL to read
     * @return The contents of the URL or `null` if the request failed
     * @see NetworkUtils.getString
     */
    @JvmStatic
    public fun getString(url: String): String? = getString(url, DEF_AGENT, 5000, false)

    @ApiStatus.Experimental
    @Suppress("DEPRECATION") // the replacement goes through URI, which rejects URLs that callers can currently pass
    @JvmStatic
    public fun post(url: String, body: ByteArray, contentType: String, headers: Map<String, String>, timeoutMillis: Int): String? {
        var connection: HttpURLConnection? = null
        try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.useCaches = false
            connection.doOutput = true
            connection.readTimeout = timeoutMillis
            connection.connectTimeout = timeoutMillis
            connection.setRequestProperty("User-Agent", DEF_AGENT)
            connection.setRequestProperty("Content-Type", contentType)
            for (header in headers.entries) {
                connection.setRequestProperty(header.key, header.value)
            }
            connection.setFixedLengthStreamingMode(body.size)
            connection.outputStream.use { out ->
                out.write(body)
            }
            val status = connection.responseCode
            if (status < 200 || status >= 300) {
                val error = connection.errorStream
                val message = if (error == null) "" else readBody(connection, error)
                LOGGER.error("POST to {} failed with HTTP {}: {}", withoutQuery(url), status, withoutQueries(message, url))
                return null
            }
            return readBody(connection, connection.inputStream)
        } catch (e: Exception) {
            LOGGER.error("Failed to POST to {}", withoutQuery(url), withoutQueries(e, url))
            return null
        } finally {
            connection?.disconnect()
        }
    }

    @ApiStatus.Experimental
    @JvmStatic
    public fun post(url: String, body: ByteArray, contentType: String, headers: Map<String, String>): String? = post(url, body, contentType, headers, 10000)

    @ApiStatus.Experimental
    @JvmStatic
    public fun post(url: String, body: ByteArray, contentType: String): String? = post(url, body, contentType, Collections.emptyMap(), 10000)

    @ApiStatus.Experimental
    @JvmStatic
    public fun postJson(url: String, json: String, headers: Map<String, String>, timeoutMillis: Int): String? = post(url, json.toByteArray(StandardCharsets.UTF_8), "application/json; charset=utf-8", headers, timeoutMillis)

    @ApiStatus.Experimental
    @JvmStatic
    public fun postJson(url: String, json: String, headers: Map<String, String>): String? = postJson(url, json, headers, 10000)

    @ApiStatus.Experimental
    @JvmStatic
    public fun postJson(url: String, json: String): String? = postJson(url, json, Collections.emptyMap(), 10000)

    @ApiStatus.Experimental
    @JvmStatic
    public fun postAsync(url: String, body: ByteArray, contentType: String, headers: Map<String, String>, timeoutMillis: Int): CompletableFuture<String?> = CompletableFuture.supplyAsync({ post(url, body, contentType, headers, timeoutMillis) }, Multithreading.getExecutor())

    @ApiStatus.Experimental
    @JvmStatic
    public fun postAsync(url: String, body: ByteArray, contentType: String, headers: Map<String, String>): CompletableFuture<String?> = postAsync(url, body, contentType, headers, 10000)

    @ApiStatus.Experimental
    @JvmStatic
    public fun postAsync(url: String, body: ByteArray, contentType: String): CompletableFuture<String?> = postAsync(url, body, contentType, Collections.emptyMap(), 10000)

    @Throws(IOException::class)
    private fun readBody(connection: HttpURLConnection, raw: InputStream): String {
        val body = if ("gzip".equals(connection.contentEncoding, ignoreCase = true)) GZIPInputStream(raw) else raw
        body.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                out.write(buffer, 0, read)
            }
            return String(out.toByteArray(), StandardCharsets.UTF_8)
        }
    }

    /**
     * Downloads a file from a URL. An existing file at `path` is only replaced once the download has completed.
     *
     * @param url       The URL to download from
     * @param path      The path to download to
     * @param userAgent The user agent to use
     * @param timeout   The timeout in milliseconds
     * @param useCaches Whether to use caches
     * @return Whether the download was successful
     */
    @JvmStatic
    public fun downloadFile(url: String, path: Path, userAgent: String, timeout: Int, useCaches: Boolean): Boolean {
        val part = path.resolveSibling(path.fileName.toString() + ".part")
        try {
            setupConnection(url, userAgent, timeout, useCaches).use { stream ->
                Files.copy(stream, part, StandardCopyOption.REPLACE_EXISTING)
                Files.move(part, path, StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: Exception) {
            LOGGER.error("Failed to download file from {}", withoutQuery(url), withoutQueries(e, url))
            try {
                Files.deleteIfExists(part)
            } catch (ex: IOException) {
                LOGGER.debug("Failed to delete partial download {}", part, ex)
            }
            return false
        }
        return true
    }

    /**
     * Downloads a file from a URL
     *
     * @param url  The URL to download from
     * @param path The file to download to
     * @return Whether the download was successful
     * @see NetworkUtils.downloadFile
     */
    @JvmStatic
    public fun downloadFile(url: String, path: Path): Boolean = downloadFile(url, path, DEF_AGENT, 5000, false)

    /**
     * Launches a URL in the default browser
     *
     * @param uri The URI to launch
     * @see java.awt.Desktop.browse
     */
    @JvmStatic
    public fun browseLink(uri: String) {
        DesktopHelper.browse(URI.create(uri))
    }

    @Throws(IOException::class)
    @JvmStatic
    public fun setupConnection(url: String): InputStream = setupConnection(url, DEF_AGENT, 5000, false)

    @Throws(IOException::class)
    @JvmStatic
    public fun setupConnection(url: String, userAgent: String, timeout: Int, useCaches: Boolean): InputStream {
        try {
            return openStream(url, userAgent, timeout, useCaches)
        } catch (e: IOException) {
            // callers log it too
            throw withoutQueries(e, url)
        }
    }

    @Suppress("DEPRECATION") // the replacement goes through URI, which rejects URLs that callers can currently pass
    private fun openStream(url: String, userAgent: String, timeout: Int, useCaches: Boolean): InputStream {
        val connection = (URL(url).openConnection() as HttpURLConnection)
        connection.requestMethod = "GET"
        connection.useCaches = useCaches
        connection.addRequestProperty("User-Agent", userAgent)
        connection.readTimeout = timeout
        connection.connectTimeout = timeout
        connection.doOutput = true
        val stream = connection.inputStream
        return if ("gzip".equals(connection.contentEncoding, ignoreCase = true)) GZIPInputStream(stream) else stream
    }

    /**
     * The URL without its query, fragment, and user info, which can hold private data such as the player's location.
     * Logs get shared publicly, so they must only have this
     */
    @ApiStatus.Internal
    @JvmStatic
    public fun withoutQuery(url: String): String = url.substringBefore('?').substringBefore('#').replace(USER_INFO, "//")

    // a redirect can lead to other URLs than the one that was requested, and servers repeat its query in their errors
    private fun withoutQueries(text: String, url: String): String {
        var clean = text.replace(url, withoutQuery(url)).replace(ANY_URL) { withoutQuery(it.value) }
        // one by one, as HTML escapes what is between them
        val query = url.substringBefore('#').substringAfter('?', "")
        val login = USER_INFO.find(url)?.groupValues?.get(1).orEmpty()
        for (part in query.split('&') + login) if (part.length > 2) clean = clean.replace(part, "")
        return clean
    }

    // Java puts the URL into the messages of some exceptions
    private fun withoutQueries(e: Throwable, url: String): Throwable {
        val message = e.message?.let { withoutQueries(it, url) }
        val cause = e.cause?.let { withoutQueries(it, url) }
        if (message == e.message && cause === e.cause) return e
        val copy = when (e) {
            is FileNotFoundException -> FileNotFoundException(message)
            is MalformedURLException -> MalformedURLException(message)
            else -> IOException(message)
        }
        copy.stackTrace = e.stackTrace
        if (cause != null) copy.initCause(cause)
        return copy
    }
}
