package org.polyfrost.oneconfig.api.platform.v1;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

public interface CompatibilityPlatform {
    void displayChatMessage(Component text);
    default void displayChatMessage(String text) {
        displayChatMessage(Component.text(text));
    }
    Set<ModInfo> getMods();
    @ApiStatus.Experimental
    default Map<String, String> getModLinks(String modId) {
        return Collections.emptyMap();
    }
    boolean isDevelopment();
    String version();
    String loader();
    Options options();
    Keys keys();

    long windowHandle();

    int fps();

    String resolveComponent(Component component);
    Object wrapPlatformComponent(Object component);
}
