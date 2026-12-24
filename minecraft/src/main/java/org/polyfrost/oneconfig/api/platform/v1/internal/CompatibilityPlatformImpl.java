package org.polyfrost.oneconfig.api.platform.v1.internal;

import com.google.common.collect.Iterables;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.kyori.adventure.text.Component;
import net.minecraft.client.Minecraft;
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform;
import org.polyfrost.oneconfig.api.platform.v1.Keys;
import org.polyfrost.oneconfig.api.platform.v1.ModInfo;
import org.polyfrost.oneconfig.api.platform.v1.Options;

//? if >= 1.21.4 {
import net.kyori.adventure.platform.modcommon.MinecraftClientAudiences;
//?}

//? if > 1.8.9 {
import net.minecraft.SharedConstants;
//?}

//? if < 1.21.4 {
/*import net.kyori.adventure.platform.fabric.FabricClientAudiences;
*///?}

public class CompatibilityPlatformImpl implements CompatibilityPlatform {
    Options options = new OptionsImpl();
    Keys keys = new KeysImpl();

    @Override
    public void displayChatMessage(Component text) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isSameThread()) {
            minecraft.execute(() -> displayChatMessage(text));
            return;
        }
        //? if >=1.21.4 {
        MinecraftClientAudiences.of().audience().sendMessage(text);
        //?} else {
        /*FabricClientAudiences.of().audience().sendMessage(text);
        *///?}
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
    public Map<String, String> getModLinks(String modId) {
        String loadedId = liveCopies.entrySet().stream()
                .filter(copy -> copy.getValue().equals(modId))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(modId);
        return FabricLoader.getInstance().getModContainer(loadedId).map(mod -> {
            var metadata = mod.getMetadata();
            Map<String, String> links = new LinkedHashMap<>(metadata.getContact().asMap());
            CustomValue modMenu = metadata.getCustomValue("modmenu");
            CustomValue declared = isObject(modMenu) ? modMenu.getAsObject().get("links") : null;
            if (isObject(declared)) {
                for (Map.Entry<String, CustomValue> link : declared.getAsObject()) {
                    if (link.getValue().getType() == CustomValue.CvType.STRING) links.put(link.getKey(), link.getValue().getAsString());
                }
            }
            return links;
        }).orElse(new LinkedHashMap<>());
    }

    private static boolean isObject(CustomValue value) {
        return value != null && value.getType() == CustomValue.CvType.OBJECT;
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
    public String resolveComponent(Component component) {
        //? if >=1.21.4 {
        var minecraftComponent = MinecraftClientAudiences.of().asNative(component);
        //?} else {
        /*var minecraftComponent = FabricClientAudiences.of().toNative(component);
        *///?}
        return minecraftComponent.getString();
    }

    @Override
    public Object wrapPlatformComponent(Object component) {
        if (component instanceof net.minecraft.network.chat.Component comp) {
            //? if >=1.21.4 {
            return MinecraftClientAudiences.of().asAdventure(comp);
            //?} else {
            /*return comp.asComponent();
            *///?}
        }
        return component;
    }
}
