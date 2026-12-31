package org.polyfrost.oneconfig.internal.utils

import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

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
                    val temp = path.resolveSibling(path.fileName.toString() + ".ocfg-tmp")
                    Files.write(temp, lines, StandardCharsets.UTF_8)
                    Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING)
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
