package org.polyfrost.oneconfig.api.platform.v1;

import dev.deftu.textile.Text;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.Set;

public interface CompatibilityPlatform {
    void displayChatMessage(Text text);
    default void displayChatMessage(String text) {
        displayChatMessage(Text.literal(text));
    }
    @Deprecated
    default void displayChatMessage(Component text) {
        displayChatMessage(fromAdventure(text));
    }
    Set<ModInfo> getMods();
    boolean isDevelopment();
    String version();
    String loader();
    Options options();
    Keys keys();

    long windowHandle();

    int fps();

    Object wrapPlatformText(Object text);

    @ApiStatus.Internal
    Text fromAdventure(Component component);
    @ApiStatus.Internal
    Component toAdventure(Text text);

    @Deprecated
    default String resolveComponent(Component component) {
        return fromAdventure(component).getString();
    }
    @Deprecated
    default Object wrapPlatformComponent(Object component) {
        if (component instanceof Component) return component;
        return wrapPlatformText(component) instanceof Text text ? toAdventure(text) : component;
    }
}
