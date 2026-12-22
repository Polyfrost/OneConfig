package org.polyfrost.oneconfig.internal.compat;

//? if fabric {
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ModMenuShimLoader {
    private static final Logger LOGGER = LogManager.getLogger("OneConfig/ModMenuShim");
    private static final String SHIM_RESOURCE = "META-INF/oneconfig/modmenu-api-shim.jar";
    private static final String INTERMEDIARY_SHIM_RESOURCE = "META-INF/oneconfig/modmenu-api-shim-intermediary.jar";
    private static final String SHIM_ENTRYPOINT = "org.polyfrost.oneconfig.internal.compat.ModMenuApiCompat";
    private static boolean loaded;

    private ModMenuShimLoader() {
    }

    public static void enable() {
        if (loaded || CompatLoader.INSTANCE.hasMod("modmenu")) return;
        loaded = true;
        try {
            Path shimPath = extractShimJar();
            FabricLauncherBase.getLauncher().addToClassPath(shimPath);
            Class<?> compatClass = FabricLauncherBase.getLauncher().loadIntoTarget(SHIM_ENTRYPOINT);
            compatClass.getMethod("enable").invoke(null);
        } catch (Throwable throwable) {
            LOGGER.warn("Failed to load Mod Menu API shim", throwable);
        }
    }

    private static Path extractShimJar() throws Exception {
        Path dir = FabricLoader.getInstance().getGameDir().resolve(".oneconfig");
        Files.createDirectories(dir);
        Path out = dir.resolve("modmenu-api-shim.jar");
        String resource = "intermediary".equals(FabricLoader.getInstance().getMappingResolver().getCurrentRuntimeNamespace())
                ? INTERMEDIARY_SHIM_RESOURCE
                : SHIM_RESOURCE;
        try (InputStream stream = ModMenuShimLoader.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("Missing " + resource);
            }
            Files.copy(stream, out, StandardCopyOption.REPLACE_EXISTING);
        }
        return out;
    }
}
//?}
