package org.polyfrost.oneconfig.api.platform.v1.internal;

import com.google.common.collect.Iterables;
import dev.deftu.textile.Text;
import dev.deftu.textile.minecraft.platform.VanillaText;
import dev.deftu.textile.minecraft.platform.adventure.AdventureText;
import dev.deftu.textile.minecraft.platform.client.ClientChat;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform;
import org.polyfrost.oneconfig.api.platform.v1.Keys;
import org.polyfrost.oneconfig.api.platform.v1.ModInfo;
import org.polyfrost.oneconfig.api.platform.v1.Options;

//? if > 1.8.9 {
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientLevel;
//?}

public class CompatibilityPlatformImpl implements CompatibilityPlatform {
    private static final Logger LOGGER = LogManager.getLogger("OneConfig/Chat");
    private static volatile boolean warned;

    Options options = new OptionsImpl();
    Keys keys = new KeysImpl();

    @Override
    public void displayChatMessage(Text text) {
        ClientChat.show(text);
    }

    // by its own id, the mod each copy stands in for that Hotwire runs in place of a mod it could not update in place
    public static volatile Map<String, String> liveCopies = Collections.emptyMap();

    @Override
    public Set<ModInfo> getMods() {
        return FabricLoader.getInstance().getAllMods().stream()
                .map(mod -> {
                    var metadata = mod.getMetadata();
                    return new ModInfo(
                        // so the copy's settings, snapshots and cards stay those of the mod it stands in for
                        liveCopies.getOrDefault(metadata.getId(), metadata.getId()),
                        metadata.getName(),
                        metadata.getVersion().getFriendlyString(),
                        Iterables.getFirst(mod.getRootPaths(), null),
                        metadata.getIconPath(Integer.MAX_VALUE).orElse(null),
                        metadata.getAuthors().stream()
                                .map(person -> person.getName())
                                .filter(name -> !name.isBlank())
                                .collect(Collectors.joining(", ")),
                        metadata.getContributors().stream()
                                .map(person -> person.getName())
                                .filter(name -> !name.isBlank())
                                .collect(Collectors.joining(", ")),
                        metadata.getDescription()
                    );
                }).collect(Collectors.toSet());
    }

    @Override
    public boolean isDevelopment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public String version() {
        //? if > 1.8.9 {
        //~ if >= 1.21.8 '.getName()' -> '.name()'
        return SharedConstants.getCurrentVersion().name();
        //?} else
        //return FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();
    }

    @Override
    public String loader() {
        return "fabric";
    }

    @Override
    public Options options() {
        return options;
    }

    @Override
    public Keys keys() {
        return keys;
    }

    @Override
    public long windowHandle() {
        //~ if >= 1.21.10 '.getWindow();' -> '.handle();'
        return Minecraft.getInstance().getWindow().handle();
    }

    @Override
    public int fps() {
        return Minecraft.getInstance().getFps();
    }

    @Override
    public Object wrapPlatformText(Object text) {
        //~ if = 1.8.9 'VanillaText.wrap(component)' -> 'component.asTextile()'
        if (text instanceof net.minecraft.network.chat.Component component) return VanillaText.wrap(component);
        //? if = 1.8.9
        //if (text instanceof net.minecraft.text.Text component) return VanillaText.wrap(component);
        if (text instanceof ComponentLike component) return fromAdventure(component.asComponent());
        return text;
    }

    @Override
    public Text fromAdventure(Component component) {
        //? if > 1.8.9 {
        ClientLevel level = level();
        if (level != null) return AdventureText.wrap(component, level.registryAccess());
        //?}
        return AdventureText.wrap(component);
    }

    @Override
    public Component toAdventure(Text text) {
        try {
            //? if > 1.8.9 {
            ClientLevel level = level();
            if (level != null) return AdventureText.convert(text, level.registryAccess());
            //?}
            return AdventureText.convert(text);
        } catch (Throwable t) {
            if (warned) {
                LOGGER.debug("Failed to convert a text to Adventure; using it without styles", t);
            } else {
                warned = true;
                LOGGER.warn("Failed to convert a text to Adventure; using it without styles (further failures are only logged at debug level)", t);
            }
            return Component.text(text.getString());
        }
    }

    //? if > 1.8.9 {
    private static ClientLevel level() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.level;
    }
    //?}
}
