package org.polyfrost.oneconfig.utils.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import java.net.URLClassLoader
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream

class LogScannerTest {
    class Probe

    @Test
    fun identifiesModFromJarRoot(@TempDir dir: Path) {
        val entry = Probe::class.java.name.replace('.', '/') + ".class"
        val jar = dir.resolve("some mod.jar")
        JarOutputStream(Files.newOutputStream(jar)).use { out ->
            out.putNextEntry(JarEntry(entry))
            Probe::class.java.classLoader.getResourceAsStream(entry).use { it.copyTo(out) }
        }

        // Fabric/Ornithe's ModContainer.getRootPaths() hands out the root inside the jar's zip filesystem
        FileSystems.newFileSystem(jar, null as ClassLoader?).use { fs ->
            URLClassLoader(arrayOf(jar.toUri().toURL()), null).use { loader ->
                val mod = ModInfo("some_mod", "Some Mod", "1.0", fs.rootDirectories.first(), null)
                TestCompatibilityPlatform.MODS.add(mod)
                TestCompatibilityPlatform.MODS.add(ModInfo("fileless", "Fileless", "1.0", null, null))

                val probe = Class.forName(Probe::class.java.name, false, loader)
                assertEquals(setOf(mod), LogScanner.identifyFromClass(probe))
            }
        }
    }
}
