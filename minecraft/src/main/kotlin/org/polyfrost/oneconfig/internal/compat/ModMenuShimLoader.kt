package org.polyfrost.oneconfig.internal.compat

//? if fabric {
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.impl.launch.FabricLauncherBase
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

object ModMenuShimLoader {
    private val LOGGER = LogManager.getLogger("OneConfig/ModMenuShim")
    private const val SHIM_RESOURCE = "META-INF/oneconfig/modmenu-api-shim.jar"
    private const val INTERMEDIARY_SHIM_RESOURCE = "META-INF/oneconfig/modmenu-api-shim-intermediary.jar"
    private const val SHIM_ENTRYPOINT = "org.polyfrost.oneconfig.internal.compat.ModMenuApiCompat"
    private var loaded: Boolean = false

    @JvmStatic
    fun enable() {
        if (loaded || CompatLoader.hasMod("modmenu")) return
        loaded = true
        try {
            val shimPath = extractShimJar()
            FabricLauncherBase.getLauncher().addToClassPath(shimPath)
            val compatClass = FabricLauncherBase.getLauncher().loadIntoTarget(SHIM_ENTRYPOINT)
            compatClass.getMethod("enable").invoke(null)
        } catch (throwable: Throwable) {
            LOGGER.warn("Failed to load Mod Menu API shim", throwable)
        }
    }

    @Throws(Exception::class)
    private fun extractShimJar(): Path {
        val dir = FabricLoader.getInstance().gameDir.resolve(".oneconfig")
        Files.createDirectories(dir)
        val out = dir.resolve("modmenu-api-shim.jar")
        val resource = if ("intermediary" == FabricLoader.getInstance().mappingResolver.currentRuntimeNamespace) {
            INTERMEDIARY_SHIM_RESOURCE
        } else {
            SHIM_RESOURCE
        }
        checkNotNull(ModMenuShimLoader::class.java.classLoader.getResourceAsStream(resource)) { "Missing $resource" }.use { stream ->
            Files.copy(stream, out, StandardCopyOption.REPLACE_EXISTING)
        }
        return out
    }
}
//?}
