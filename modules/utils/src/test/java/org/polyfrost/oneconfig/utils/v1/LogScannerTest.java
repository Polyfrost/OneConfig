package org.polyfrost.oneconfig.utils.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.polyfrost.oneconfig.api.platform.v1.ModInfo;

import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LogScannerTest {
    public static class Probe {
    }

    @Test
    void identifiesModFromJarRoot(@TempDir Path dir) throws Exception {
        String entry = Probe.class.getName().replace('.', '/') + ".class";
        Path jar = dir.resolve("some mod.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar));
             InputStream in = Probe.class.getClassLoader().getResourceAsStream(entry)) {
            out.putNextEntry(new JarEntry(entry));
            in.transferTo(out);
        }

        // Fabric/Ornithe's ModContainer.getRootPaths() hands out the root inside the jar's zip filesystem
        try (FileSystem fs = FileSystems.newFileSystem(jar);
             URLClassLoader loader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, null)) {
            ModInfo mod = new ModInfo("some_mod", "Some Mod", "1.0", fs.getRootDirectories().iterator().next(), null);
            TestCompatibilityPlatform.MODS.add(mod);
            TestCompatibilityPlatform.MODS.add(new ModInfo("fileless", "Fileless", "1.0", null, null));

            Class<?> probe = Class.forName(Probe.class.getName(), false, loader);
            assertEquals(Set.of(mod), LogScanner.identifyFromClass(probe));
        }
    }
}
