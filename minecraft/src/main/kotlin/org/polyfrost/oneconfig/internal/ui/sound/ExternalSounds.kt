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

package org.polyfrost.oneconfig.internal.ui.sound

import com.google.gson.JsonObject
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.utils.v1.JsonUtils
import org.polyfrost.oneconfig.utils.v1.Multithreading
import org.polyfrost.oneconfig.utils.v1.NetworkUtils

/**
 * Downloads the large UI sound files kept out of the jar (issue #627) and exposes them to Minecraft's
 * sound engine via [OneConfigSoundPackSource] which is a built-in pack rooted at [OneConfigSoundPackSource.PACK_ROOT]
 *
 * The manifest `assets/oneconfig/sounds/external_sounds.json` gives a SHA-1 per file and a file is
 * downloaded only when missing or hash-mismatched so later launches work offline
 */
object ExternalSounds {
    private val LOGGER = LogManager.getLogger("OneConfig/Sounds")
    private const val MANIFEST = "/assets/oneconfig/sounds/external_sounds.json"

    /** Where downloaded oggs live inside the pack `<PACK_ROOT>/assets/oneconfig/sounds/<rel>` */
    private val assetsRoot: Path get() = OneConfigSoundPackSource.PACK_ROOT.resolve("assets/oneconfig/sounds")

    private val manifest: JsonObject? by lazy {
        javaClass.getResourceAsStream(MANIFEST)?.use {
            JsonUtils.parse(it.readBytes().toString(Charsets.UTF_8)).asJsonObject
        } ?: run {
            LOGGER.warn("Missing sound manifest $MANIFEST")
            null
        }
    }

    private val checks = ConcurrentHashMap<String, CompletableFuture<Boolean>>()

    private val RETRY_NANOS = TimeUnit.SECONDS.toNanos(30L)

    @Volatile
    private var lastRetry = System.nanoTime() - RETRY_NANOS - 1

    fun preparePack() {
        try {
            val meta = OneConfigSoundPackSource.PACK_ROOT.resolve("pack.mcmeta")
            Files.createDirectories(meta.parent)
            Files.write(meta, PACK_META.toByteArray(Charsets.UTF_8))
            for (rel in manifest?.getAsJsonObject("files")?.keySet().orEmpty()) {
                val target = assetsRoot.resolve(rel)
                if (Files.exists(target)) continue
                Files.createDirectories(target.parent)
                Files.createFile(target)
            }
        } catch (t: Throwable) {
            LOGGER.warn("Failed to prepare the sound pack", t)
        }
    }

    fun isReady(rel: String): Boolean = checks[rel]?.getNow(false) == true

    fun request(files: Collection<String>): CompletableFuture<Set<String>> {
        val known = files.associateWith { rel -> checks.computeIfAbsent(rel, ::check) }
        val failed = known.filterValues { it.isDone && !it.join() }.keys
        // the volume slider requests them again with every step
        val retry = failed.isNotEmpty() && System.nanoTime() - lastRetry > RETRY_NANOS
        if (retry) lastRetry = System.nanoTime()
        val pending = if (retry) known + failed.associateWith { rel -> check(rel).also { checks[rel] = it } } else known
        // sounds that are there don't wait for the others
        val ready = known.filterValues { it.getNow(false) }.keys
        if (ready.isNotEmpty()) return CompletableFuture.completedFuture(ready)
        return CompletableFuture.allOf(*pending.values.toTypedArray())
            .thenApply { pending.filterValues { check -> check.join() }.keys }
    }

    private fun check(rel: String): CompletableFuture<Boolean> {
        val result = CompletableFuture<Boolean>()
        Multithreading.submit {
            result.complete(
                try {
                    isPresent(rel) || OneConfigConfig.networkAllowed() && download(rel)
                } catch (t: Throwable) {
                    LOGGER.warn("Failed to prepare sound {}", rel, t)
                    false
                },
            )
        }
        return result
    }

    private fun isPresent(rel: String): Boolean {
        val entry = manifest?.getAsJsonObject("files")?.getAsJsonObject(rel) ?: return false
        val target = assetsRoot.resolve(rel)
        return Files.exists(target) &&
            Files.size(target) == entry["size"].asLong &&
            sha1Of(target).equals(entry["sha1"].asString, ignoreCase = true)
    }

    private fun download(rel: String): Boolean {
        val url = (manifest ?: return false)["baseUrl"].asString + rel
        val target = assetsRoot.resolve(rel)
        Files.createDirectories(target.parent)
        LOGGER.info("Downloading sound {} -> {}", url, target)
        if (!NetworkUtils.downloadFile(url, target, NetworkUtils.DEF_AGENT, 30000, false)) {
            LOGGER.warn("Failed to download sound from {}", url)
            return false
        }
        if (!isPresent(rel)) {
            LOGGER.warn("Hash mismatch for downloaded sound {}, discarding", rel)
            Files.write(target, ByteArray(0))
            return false
        }
        return true
    }

    private const val PACK_META =
        //? if > 1.8.9 {
        """{"pack":{"description":"OneConfig downloaded sounds","pack_format":64,"supported_formats":{"min_inclusive":0,"max_inclusive":2147483647},"min_format":0,"max_format":2147483647}}"""
        //?} else
        //"""{"pack":{"description":"OneConfig downloaded sounds","pack_format":1}}"""

    private fun sha1Of(path: Path): String {
        val digest = MessageDigest.getInstance("SHA-1")
        Files.newInputStream(path).use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
    }
}
