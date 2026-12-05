package org.polyfrost.oneconfig.utils.v1;

import net.kyori.adventure.text.Component;
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform;
import org.polyfrost.oneconfig.api.platform.v1.Keys;
import org.polyfrost.oneconfig.api.platform.v1.ModInfo;
import org.polyfrost.oneconfig.api.platform.v1.Options;

import java.util.HashSet;
import java.util.Set;

// Minimal ServiceLoader-provided platform; tests fill MODS before the first ModInfo.getLoadedMods() call.
public class TestCompatibilityPlatform implements CompatibilityPlatform {
    static final Set<ModInfo> MODS = new HashSet<>();

    @Override
    public void displayChatMessage(Component text) {
    }

    @Override
    public Set<ModInfo> getMods() {
        return MODS;
    }

    @Override
    public boolean isDevelopment() {
        return false;
    }

    @Override
    public String version() {
        return "test";
    }

    @Override
    public String loader() {
        return "test";
    }

    @Override
    public Options options() {
        throw new UnsupportedOperationException("not available in tests");
    }

    @Override
    public Keys keys() {
        throw new UnsupportedOperationException("not available in tests");
    }

    @Override
    public long windowHandle() {
        return 0L;
    }

    @Override
    public int fps() {
        return 0;
    }

    @Override
    public String resolveComponent(Component component) {
        return component.toString();
    }

    @Override
    public Object wrapPlatformComponent(Object component) {
        return component;
    }
}
