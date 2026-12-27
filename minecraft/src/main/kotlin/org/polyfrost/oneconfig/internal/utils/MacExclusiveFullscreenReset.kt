package org.polyfrost.oneconfig.internal.utils

import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import org.polyfrost.oneconfig.api.config.v1.internal.AtomicFiles

object MacExclusiveFullscreenReset {
    private val MAC = System.getProperty("os.name", "").startsWith("Mac")
    private const val PREFIX = "exclusiveFullscreen:"

    @JvmStatic
    fun pending(optionsFile: File?): Boolean = MAC && optionsFile != null && !Files.exists(marker(optionsFile))

    @JvmStatic
    fun reset(optionsFile: File) {
        try {
            if (Files.exists(optionsFile.toPath())) {
                val path = optionsFile.toPath().toRealPath()
                val lines = Files.readAllLines(path, StandardCharsets.UTF_8)
                var changed = false
                for (i in lines.indices) {
                    val line = lines[i]
                    if (line.startsWith(PREFIX) && "true" == line.substring(PREFIX.length).trim { it <= ' ' }) {
                        lines[i] = PREFIX + "false"
                        changed = true
                    }
                }
                if (changed) {
                    val content = lines.joinToString(System.lineSeparator(), postfix = System.lineSeparator())
                    AtomicFiles.write(path, content.toByteArray(StandardCharsets.UTF_8))
                }
            }
            val marker = marker(optionsFile)
            Files.createDirectories(marker.parent)
            if (!Files.exists(marker)) Files.createFile(marker)
        } catch (_: IOException) {
            // the reset is retried on the next launch
        }
    }

    private fun marker(optionsFile: File): Path = optionsFile.toPath().toAbsolutePath().resolveSibling("oneconfig").resolve("macos-exclusive-fullscreen-reset")
}
