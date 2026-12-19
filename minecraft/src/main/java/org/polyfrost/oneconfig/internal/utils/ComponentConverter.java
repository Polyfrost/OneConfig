package org.polyfrost.oneconfig.internal.utils;

//? if >= 26.1 {
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ComponentSerialization;
//?}

//? if >= 1.21.4 {
import net.kyori.adventure.platform.modcommon.MinecraftClientAudiences;
//?}

//? if > 1.8.9 {
import java.util.function.Predicate;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
//?}

//? if < 1.21.4 {
/*import net.kyori.adventure.platform.fabric.FabricClientAudiences;
*///?}

//? if = 1.8.9 {
/*import net.kyori.adventure.text.Component;
import net.minecraft.text.Text;
*///?}

/**
 * Converts chat components between Minecraft and Adventure. Vanilla refuses to encode some click
 * events (such as {@code open_file}) and Adventure's reader rejects a {@code custom} click event
 * with a compound payload, so {@link #toAdventure} throws for messages that carry them.
 */
public final class ComponentConverter {
    //? if > 1.8.9
    private static final Logger LOGGER = LogManager.getLogger("OneConfig/Chat");

    private ComponentConverter() {
    }

    //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component', 'Component component' -> 'Text component'
    public static net.kyori.adventure.text.Component toAdventure(Component component) {
        //? if > 1.8.9 {
        return asAdventure(component);
        //?} else
        //return FabricClientAudiences.of().asAdventure(component);
    }

    //? if > 1.8.9 {
    /**
     * Converts a message that {@link #toAdventure} cannot, leaving out the click events that do not
     * convert. The result is only for reading; converting it back would lose those events.
     */
    public static net.kyori.adventure.text.Component toAdventureWithoutBrokenClickEvents(Component component) {
        return asAdventure(withoutBrokenClickEvents(component, ComponentConverter::convertsToAdventure));
    }
    //?}

    //~ if = 1.8.9 'static Component' -> 'static Text', 'net.kyori.adventure.text.Component' -> 'Component'
    public static Component toNative(net.kyori.adventure.text.Component component) {
        //? if > 1.8.9 {
        return asNative(component);
        //?} else
        //return FabricClientAudiences.of().toNative(component);
    }

    //? if > 1.8.9 {
    private static net.kyori.adventure.text.Component asAdventure(Component component) {
        //? if >= 26.1 {
        JsonElement tree = ComponentSerialization.CODEC
                .encodeStart(registries().createSerializationContext(JsonOps.INSTANCE), component)
                .getOrThrow(JsonParseException::new);
        stripColorAlpha(tree);
        return GsonComponentSerializer.gson().deserializeFromTree(tree);
        //?} elif >= 1.21.4 {
        /*return MinecraftClientAudiences.of().asAdventure(component);
        *///?} else {
        /*return component.asComponent();
        *///?}
    }

    private static Component asNative(net.kyori.adventure.text.Component component) {
        //? if >= 1.21.4 {
        return MinecraftClientAudiences.of().asNative(component);
        //?} else {
        /*return FabricClientAudiences.of().toNative(component);
        *///?}
    }

    static Component withoutBrokenClickEvents(Component component, Predicate<ClickEvent> converts) {
        MutableComponent copy = MutableComponent.create(withoutBrokenClickEvents(component.getContents(), converts))
                .setStyle(withoutBrokenClickEvent(component.getStyle(), converts));
        for (Component sibling : component.getSiblings()) {
            copy.append(withoutBrokenClickEvents(sibling, converts));
        }
        return copy;
    }

    private static Style withoutBrokenClickEvent(Style style, Predicate<ClickEvent> converts) {
        ClickEvent click = style.getClickEvent();
        return click != null && !converts.test(click) ? style.withClickEvent(null) : style;
    }

    private static boolean convertsToAdventure(ClickEvent click) {
        try {
            asAdventure(Component.empty().withStyle(style -> style.withClickEvent(click)));
            return true;
        } catch (RuntimeException e) {
            LOGGER.debug("Dropping a click event that cannot be converted: {}", click, e);
            return false;
        }
    }

    private static ComponentContents withoutBrokenClickEvents(ComponentContents contents, Predicate<ClickEvent> converts) {
        if (contents instanceof TranslatableContents translatable) {
            Object[] args = translatable.getArgs().clone();
            for (int i = 0; i < args.length; i++) {
                if (args[i] instanceof Component arg) {
                    args[i] = withoutBrokenClickEvents(arg, converts);
                }
            }
            return new TranslatableContents(translatable.getKey(), translatable.getFallback(), args);
        }
        return contents;
    }

    //? if >= 26.1 {
    private static RegistryAccess registries() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null ? level.registryAccess() : RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static void stripColorAlpha(JsonElement element) {
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                stripColorAlpha(child);
            }
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                JsonElement value = entry.getValue();
                if ("color".equals(entry.getKey()) && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
                    String color = value.getAsString();
                    if (color.length() == 9 && color.charAt(0) == '#') {
                        entry.setValue(new JsonPrimitive("#" + color.substring(3)));
                    }
                } else {
                    stripColorAlpha(value);
                }
            }
        }
    }
    //?}
    //?}
}
