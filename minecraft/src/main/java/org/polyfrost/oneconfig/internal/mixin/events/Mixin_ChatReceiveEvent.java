package org.polyfrost.oneconfig.internal.mixin.events;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.ChatEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.kyori.adventure.text.NBTComponent;
import net.kyori.adventure.text.SelectorComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.text.event.ClickEvent.Action;
import net.kyori.adventure.text.event.ClickEvent.Payload;
import net.kyori.adventure.text.event.HoverEvent.ShowEntity;

//? if >= 1.21.6 || = 1.8.9 {
import net.kyori.adventure.key.Key;
import net.kyori.adventure.nbt.api.BinaryTagHolder;
//?}

//? if >= 1.21.5 {
import java.net.URI;
//?}

//? if >= 1.21.6 {
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.Holder;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.Dialog;
//?}

//? if >= 26.4 {
import net.kyori.adventure.platform.modcommon.impl.VanillaDialog;
//?} elif >= 1.21.6 {
/*import org.polyfrost.oneconfig.internal.utils.DialogHolder;
*///?}

//? if >= 26.2 {
import net.kyori.adventure.text.ObjectComponent;
//?}

//? if >= 26.1 {
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.contents.ObjectContents;
//?}

//? if >= 1.21.4 {
import net.kyori.adventure.platform.modcommon.MinecraftClientAudiences;
//?}

//? if > 1.8.9 {
import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.kyori.adventure.identity.Identity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.NbtContents;
import net.minecraft.network.chat.contents.SelectorContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.polyfrost.oneconfig.internal.utils.LocaleBoundComponent;
//?}

//? if < 26.1 && > 1.8.9 {
/*import net.minecraft.client.GuiMessageTag;
*///?}

//? if < 1.21.4 {
/*import net.kyori.adventure.platform.fabric.FabricClientAudiences;
*///?}

//? if = 1.8.9 {
/*import net.kyori.adventure.text.Component;
import net.minecraft.client.gui.chat.ChatGui;
import net.kyori.adventure.text.event.HoverEvent.ShowItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.SnbtParser;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import org.polyfrost.oneconfig.internal.legacy.chat.MutableComponent;
*///?}

//~ if = 1.8.9 'ChatComponent' -> 'ChatGui'
@Mixin(ChatComponent.class)
public abstract class Mixin_ChatReceiveEvent {
    @Unique private static volatile boolean ocfg$warned;
    @Unique private ChatEvent.Receive ocfg$chatEvent;
    //~ if = 1.8.9 'Component' -> 'Text'
    @Unique private Component ocfg$nativeMessage;
    //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
    @Unique private net.kyori.adventure.text.Component ocfg$postedMessage;
    @Unique private Map<String, Object> ocfg$placeholders;
    @Unique private Map<Object, Object> ocfg$natives;

    @Inject(
            //? if >= 26.1 {
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            //?} elif > 1.8.9 {
            /*method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            *///?} else
            //method = "addMessage(Lnet/minecraft/text/Text;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    //? if >= 26.1 {
    public void chatReceiveCallback(Component message, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag, CallbackInfo ci) {
    //?} elif > 1.8.9 {
    /*public void chatReceiveCallback(Component message, MessageSignature signature, GuiMessageTag tag, CallbackInfo ci) {
    *///?} else
    //private void chatReceiveCallback(Text message, int id, CallbackInfo ci) {
        if (ocfg$post(message)) {
            ci.cancel();
        }
    }

    @ModifyVariable(
            //? if >= 26.1 {
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            //?} elif > 1.8.9 {
            /*method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            *///?} else
            //method = "addMessage(Lnet/minecraft/text/Text;I)V",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true
    )
    //~ if = 1.8.9 'Component' -> 'Text'
    public Component modifyMessage(Component message) {
        return ocfg$consume(message);
    }

    @Unique
    //~ if = 1.8.9 'Component' -> 'Text'
    private boolean ocfg$post(Component message) {
        ocfg$chatEvent = null;
        ocfg$nativeMessage = message;
        ocfg$postedMessage = null;
        ocfg$placeholders = null;
        ocfg$natives = null;

        if (!EventManager.INSTANCE.hasListeners(ChatEvent.Receive.class)) {
            return false;
        }

        Map<String, Object> placeholders = new HashMap<>();
        Map<Object, Object> natives = new IdentityHashMap<>();
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        net.kyori.adventure.text.Component adventure;
        try {
            adventure = ocfg$toAdventure(message, placeholders, natives);
        } catch (Throwable t) {
            ocfg$warn("Failed to convert a chat message for ChatEvent.Receive; passing it through unchanged", t);
            return false;
        }

        ChatEvent.Receive event = new ChatEvent.Receive(adventure);
        EventManager.INSTANCE.post(event);

        ocfg$chatEvent = event;
        ocfg$nativeMessage = message;
        ocfg$postedMessage = adventure;
        ocfg$placeholders = placeholders;
        ocfg$natives = natives;
        return event.cancelled;
    }

    /**
     * Applies the message the listeners left behind then drops the references so a later call cannot
     * pick up a stale event if the two HEAD injectors apply in the opposite order
     */
    @Unique
    //~ if = 1.8.9 'Component' -> 'Text'
    private Component ocfg$consume(Component message) {
        ChatEvent.Receive event = ocfg$chatEvent;
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        net.kyori.adventure.text.Component posted = ocfg$postedMessage;
        //~ if = 1.8.9 'Component' -> 'Text'
        Component original = ocfg$nativeMessage;
        Map<String, Object> placeholders = ocfg$placeholders;
        Map<Object, Object> natives = ocfg$natives;
        ocfg$chatEvent = null;
        ocfg$postedMessage = null;
        ocfg$nativeMessage = null;
        ocfg$placeholders = null;
        ocfg$natives = null;

        if (event == null) return message;
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        net.kyori.adventure.text.Component result = event.getMessage();
        if (result == posted || result.equals(posted)) return original != null ? original : message;
        try {
            return ocfg$restore(result, placeholders, natives);
        } catch (Throwable t) {
            ocfg$warn("Failed to convert a chat message edited by a ChatEvent.Receive listener", t);
            return original != null ? original : message;
        }
    }

    @Unique
    private static Logger ocfg$logger() {
        return LogManager.getLogger("OneConfig/Chat");
    }

    @Unique
    private static void ocfg$warn(String message, Throwable t) {
        if (ocfg$warned) {
            ocfg$logger().debug(message, t);
        } else {
            ocfg$warned = true;
            ocfg$logger().warn(message + " (further failures are only logged at debug level)", t);
        }
    }

    @Unique
    //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component', 'Component component' -> 'Text component'
    private static net.kyori.adventure.text.Component ocfg$toAdventure(Component component, Map<String, Object> placeholders, Map<Object, Object> natives) {
        //? if > 1.8.9 {
        Component sanitized = ocfg$mapEvents(component, placeholders, false);
        //?} else
        //Text sanitized = ocfg$mapEvents(component, placeholders, false);
        if (placeholders.isEmpty()) {
            return ocfg$convert(component);
        }
        return ocfg$mapAdventure(ocfg$convert(sanitized), placeholders, natives, false);
    }

    @Unique
    //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component', 'Component component' -> 'Text component'
    private static net.kyori.adventure.text.Component ocfg$convert(Component component) {
        //? if >= 26.1 {
        JsonElement tree = ComponentSerialization.CODEC
                .encodeStart(ocfg$registries().createSerializationContext(JsonOps.INSTANCE), component)
                .getOrThrow(JsonParseException::new);
        ocfg$stripColorAlpha(tree);
        return GsonComponentSerializer.gson().deserializeFromTree(tree);
        //?} elif >=1.21.4 {
        /*return MinecraftClientAudiences.of().asAdventure(component);
        *///?} elif > 1.8.9 {
        /*return component.asComponent();
        *///?} else
        //return FabricClientAudiences.of().asAdventure(component);
    }

    @Unique
    //~ if = 1.8.9 'static Component' -> 'static Text', 'net.kyori.adventure.text.Component' -> 'Component'
    private static Component ocfg$restore(net.kyori.adventure.text.Component message, Map<String, Object> placeholders, Map<Object, Object> natives) {
        Map<String, Object> tokens = new HashMap<>(placeholders);
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        net.kyori.adventure.text.Component mapped = ocfg$mapAdventure(message, tokens, natives, true);
        if (tokens.isEmpty()) {
            return ocfg$toNative(mapped);
        }
        //? if >= 1.21.4 {
        MinecraftClientAudiences audiences = MinecraftClientAudiences.of();
        //?} elif > 1.8.9 {
        /*FabricClientAudiences audiences = FabricClientAudiences.of();
        *///?}
        //? if > 1.8.9 {
        return new LocaleBoundComponent(
                () -> audiences.audience().getOrDefault(Identity.LOCALE, Locale.US),
                () -> ocfg$mapEvents(ocfg$toNative(audiences.renderer().render(mapped, audiences.audience())), tokens, true)
        );
        //?} else
        //return ocfg$mapEvents(ocfg$toNative(mapped), tokens, true);
    }

    //? if > 1.8.9 {
    @Unique
    private static Component ocfg$mapEvents(Component component, Map<String, Object> placeholders, boolean restore) {
        Style style = component.getStyle();
        if (style.getClickEvent() != null) {
            style = style.withClickEvent(ocfg$mapClick(style.getClickEvent(), placeholders, restore));
        }
        if (style.getHoverEvent() != null) {
            style = style.withHoverEvent(ocfg$mapHover(style.getHoverEvent(), placeholders, restore));
        }
        MutableComponent copy = MutableComponent.create(ocfg$mapContents(component.getContents(), placeholders, restore)).setStyle(style);
        for (Component sibling : component.getSiblings()) {
            copy.append(ocfg$mapEvents(sibling, placeholders, restore));
        }
        return copy;
    }

    @Unique
    private static ComponentContents ocfg$mapContents(ComponentContents contents, Map<String, Object> placeholders, boolean restore) {
        UnaryOperator<Component> map = component -> ocfg$mapEvents(component, placeholders, restore);
        if (contents instanceof TranslatableContents translatable) {
            Object[] args = translatable.getArgs().clone();
            for (int i = 0; i < args.length; i++) {
                if (args[i] instanceof Component arg) {
                    args[i] = map.apply(arg);
                }
            }
            return new TranslatableContents(translatable.getKey(), translatable.getFallback(), args);
        }
        //? if >= 1.21.5 {
        if (contents instanceof SelectorContents selector && selector.separator().isPresent()) {
            return new SelectorContents(selector.selector(), selector.separator().map(map));
        }
        //?} else {
        /*if (contents instanceof SelectorContents selector && selector.getSeparator().isPresent()) {
            return new SelectorContents(selector.getPattern(), selector.getSeparator().map(map));
        }
        *///?}
        //? if >= 26.1 {
        if (contents instanceof NbtContents nbt && nbt.separator().isPresent()) {
            return new NbtContents(nbt.nbtPath(), nbt.interpreting(), nbt.plain(), nbt.separator().map(map), nbt.dataSource());
        }
        if (contents instanceof ObjectContents object && object.fallback().isPresent()) {
            return new ObjectContents(object.contents(), object.fallback().map(map));
        }
        //?} else {
        /*if (contents instanceof NbtContents nbt && nbt.getSeparator().isPresent()) {
            return new NbtContents(nbt.getNbtPath(), nbt.isInterpreting(), nbt.getSeparator().map(map), nbt.getDataSource());
        }
        *///?}
        return contents;
    }

    @Unique
    private static boolean ocfg$survives(ClickEvent click, HoverEvent hover) {
        Component probe = Component.empty().setStyle(Style.EMPTY.withClickEvent(click).withHoverEvent(hover));
        DynamicOps<JsonElement> ops = ocfg$registries().createSerializationContext(JsonOps.INSTANCE);
        try {
            Optional<JsonElement> before = ComponentSerialization.CODEC.encodeStart(ops, probe).result();
            return before.isPresent() && before.equals(ComponentSerialization.CODEC.encodeStart(ops, ocfg$toNative(ocfg$convert(probe))).result());
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Unique
    private static RegistryAccess ocfg$registries() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null ? level.registryAccess() : RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
    //?} else {
    /*@Unique
    private static Text ocfg$mapEvents(Text text, Map<String, Object> placeholders, boolean restore) {
        Text copy = text.copy();
        ocfg$mapEventsInPlace(copy, placeholders, restore);
        return copy;
    }

    @Unique
    private static void ocfg$mapEventsInPlace(Text copy, Map<String, Object> placeholders, boolean restore) {
        if (copy instanceof TranslatableText) {
            for (Object arg : ((TranslatableText) copy).getArgs()) {
                if (arg instanceof Text) {
                    ocfg$mapEventsInPlace((Text) arg, placeholders, restore);
                }
            }
        }
        List<Text> siblings = copy.getSiblings();
        boolean shared = copy instanceof MutableComponent;
        for (int i = 0; i < siblings.size(); i++) {
            Text sibling = siblings.get(i);
            if (shared) {
                sibling = sibling.copy();
                siblings.set(i, sibling);
            }
            ocfg$mapEventsInPlace(sibling, placeholders, restore);
        }
        Style style = copy.getStyle();
        ClickEvent click = ((LegacyStyleAccessor) style).oneconfig$clickEvent();
        HoverEvent hover = ((LegacyStyleAccessor) style).oneconfig$hoverEvent();
        if (style instanceof org.polyfrost.oneconfig.internal.legacy.chat.Style) {
            style = ((org.polyfrost.oneconfig.internal.legacy.chat.Style) style).withInsertion(style.getInsertion());
        }
        if (click != null) {
            style.setClickEvent(ocfg$mapClick(click, placeholders, restore));
        }
        if (hover != null) {
            style.setHoverEvent(ocfg$mapHover(hover, placeholders, restore));
        }
        copy.setStyle(style);
    }

    @Unique
    private static boolean ocfg$survives(ClickEvent click, HoverEvent hover) {
        Text probe = new LiteralText("").setStyle(new Style().setClickEvent(click).setHoverEvent(hover));
        try {
            return Text.Serializer.toJson(probe).equals(Text.Serializer.toJson(ocfg$toNative(ocfg$convert(probe))));
        } catch (RuntimeException e) {
            return false;
        }
    }
    *///?}

    @Unique
    private static ClickEvent ocfg$mapClick(ClickEvent click, Map<String, Object> placeholders, boolean restore) {
        if (restore) {
            //? if >= 1.21.5 {
            Object original = click instanceof ClickEvent.SuggestCommand(String command) ? placeholders.get(command) : null;
            //?} else
            //Object original = click.getAction() == ClickEvent.Action.SUGGEST_COMMAND ? placeholders.get(click.getValue()) : null;
            return original instanceof ClickEvent ? (ClickEvent) original : click;
        }
        if (ocfg$survives(click, null)) {
            return click;
        }
        String token = ocfg$token();
        placeholders.put(token, click);
        //? if >= 1.21.5 {
        return new ClickEvent.SuggestCommand(token);
        //?} else
        //return new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, token);
    }

    @Unique
    private static HoverEvent ocfg$mapHover(HoverEvent hover, Map<String, Object> placeholders, boolean restore) {
        if (restore) {
            //? if >= 1.21.5 {
            Object original = hover instanceof HoverEvent.ShowText(Component value) ? placeholders.get(value.getString()) : null;
            //?} elif > 1.8.9 {
            /*Component value = hover.getValue(HoverEvent.Action.SHOW_TEXT);
            Object original = value != null ? placeholders.get(value.getString()) : null;
            *///?} else
            //Object original = hover.getAction() == HoverEvent.Action.SHOW_TEXT ? placeholders.get(hover.getValue().getString()) : null;
            if (original instanceof HoverEvent) {
                return (HoverEvent) original;
            }
        } else if (ocfg$survives(null, hover)) {
            return hover;
        }

        HoverEvent mapped = hover;
        //? if >= 1.21.5 {
        if (hover instanceof HoverEvent.ShowText text) {
            mapped = new HoverEvent.ShowText(ocfg$mapEvents(text.value(), placeholders, restore));
        } else if (hover instanceof HoverEvent.ShowEntity entity && entity.entity().name.isPresent()) {
            HoverEvent.EntityTooltipInfo info = entity.entity();
            mapped = new HoverEvent.ShowEntity(new HoverEvent.EntityTooltipInfo(info.type, info.uuid, info.name.map(name -> ocfg$mapEvents(name, placeholders, restore))));
        }
        //?} elif > 1.8.9 {
        /*Component text = hover.getValue(HoverEvent.Action.SHOW_TEXT);
        HoverEvent.EntityTooltipInfo info = hover.getValue(HoverEvent.Action.SHOW_ENTITY);
        if (text != null) {
            mapped = new HoverEvent(HoverEvent.Action.SHOW_TEXT, ocfg$mapEvents(text, placeholders, restore));
        } else if (info != null && info.name.isPresent()) {
            mapped = new HoverEvent(HoverEvent.Action.SHOW_ENTITY, new HoverEvent.EntityTooltipInfo(info.type, info.id, info.name.map(name -> ocfg$mapEvents(name, placeholders, restore))));
        }
        *///?} else {
        /*if (hover.getAction() == HoverEvent.Action.SHOW_TEXT) {
            mapped = new HoverEvent(HoverEvent.Action.SHOW_TEXT, ocfg$mapEvents(hover.getValue(), placeholders, restore));
        }
        *///?}
        if (restore || ocfg$survives(null, mapped)) {
            return mapped;
        }

        String token = ocfg$token();
        placeholders.put(token, hover);
        //? if >= 1.21.5 {
        return new HoverEvent.ShowText(Component.literal(token));
        //?} elif > 1.8.9 {
        /*return new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(token));
        *///?} else
        //return new HoverEvent(HoverEvent.Action.SHOW_TEXT, new LiteralText(token));
    }

    @Unique
    private static String ocfg$token() {
        return "oneconfig:" + UUID.randomUUID();
    }

    @Unique
    //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
    private static net.kyori.adventure.text.Component ocfg$mapAdventure(net.kyori.adventure.text.Component component, Map<String, Object> tokens, Map<Object, Object> natives, boolean restore) {
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        UnaryOperator<net.kyori.adventure.text.Component> map = child -> ocfg$mapAdventure(child, tokens, natives, restore);
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        net.kyori.adventure.text.Component mapped = component;
        if (mapped instanceof TranslatableComponent translatable && !translatable.arguments().isEmpty()) {
            List<TranslationArgument> args = new ArrayList<>();
            for (TranslationArgument arg : translatable.arguments()) {
                //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
                args.add(arg.value() instanceof net.kyori.adventure.text.Component value ? TranslationArgument.component(map.apply(value)) : arg);
            }
            mapped = translatable.arguments(args);
        }
        if (mapped instanceof SelectorComponent selector && selector.separator() != null) {
            mapped = selector.separator(map.apply(selector.separator()));
        }
        //~ if < 26.2 'NBTComponent<?>' -> 'NBTComponent<?, ?>'
        if (mapped instanceof NBTComponent<?> nbt && nbt.separator() != null) {
            mapped = nbt.separator(map.apply(nbt.separator()));
        }
        //? if >= 26.2 {
        if (mapped instanceof ObjectComponent object && object.fallback() != null) {
            mapped = object.fallback(map.apply(object.fallback()));
        }
        //?}
        var click = mapped.clickEvent();
        if (click != null) {
            mapped = mapped.clickEvent(ocfg$mapAdventureClick(click, tokens, natives, restore));
        }
        var hover = mapped.hoverEvent();
        if (hover != null) {
            mapped = mapped.hoverEvent(ocfg$mapAdventureHover(hover, tokens, natives, restore));
        }
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        List<net.kyori.adventure.text.Component> children = new ArrayList<>();
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        for (net.kyori.adventure.text.Component child : mapped.children()) {
            children.add(map.apply(child));
        }
        return mapped.children(children);
    }

    @Unique
    @SuppressWarnings("rawtypes")
    private static net.kyori.adventure.text.event.ClickEvent ocfg$mapAdventureClick(net.kyori.adventure.text.event.ClickEvent click, Map<String, Object> tokens, Map<Object, Object> natives, boolean restore) {
        String token = Action.SUGGEST_COMMAND.equals(click.action()) && click.payload() instanceof Payload.Text text ? text.value() : null;
        if (!restore) {
            if (token != null && tokens.get(token) instanceof ClickEvent original) {
                net.kyori.adventure.text.event.ClickEvent adventure = ocfg$adventureClick(original);
                if (adventure != null) {
                    tokens.remove(token);
                    natives.put(adventure, original);
                    return adventure;
                }
            }
            return click;
        }
        if (token != null && tokens.containsKey(token)) {
            return click;
        }
        Object original = natives.get(click);
        if (original == null) {
            original = ocfg$nativeClick(click);
        }
        if (original == null) {
            return click;
        }
        String replacement = ocfg$token();
        tokens.put(replacement, original);
        return net.kyori.adventure.text.event.ClickEvent.suggestCommand(replacement);
    }

    @Unique
    private static net.kyori.adventure.text.event.HoverEvent<?> ocfg$mapAdventureHover(net.kyori.adventure.text.event.HoverEvent<?> hover, Map<String, Object> tokens, Map<Object, Object> natives, boolean restore) {
        String token = hover.value() instanceof TextComponent text && text.children().isEmpty() ? text.content() : null;
        //? if = 1.8.9 {
        /*if (!restore && token != null && tokens.get(token) instanceof HoverEvent original) {
            net.kyori.adventure.text.event.HoverEvent<?> adventure = ocfg$adventureHover(original);
            if (adventure != null) {
                tokens.remove(token);
                natives.put(adventure, original);
                return adventure;
            }
        }
        *///?}
        if (restore && (token == null || !tokens.containsKey(token))) {
            Object original = natives.get(hover);
            //? if = 1.8.9 {
            /*if (original == null) {
                original = ocfg$nativeHover(hover);
            }
            *///?}
            if (original != null) {
                String replacement = ocfg$token();
                tokens.put(replacement, original);
                //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
                return net.kyori.adventure.text.event.HoverEvent.showText(net.kyori.adventure.text.Component.text(replacement));
            }
        }
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        if (hover.value() instanceof net.kyori.adventure.text.Component value) {
            return net.kyori.adventure.text.event.HoverEvent.showText(ocfg$mapAdventure(value, tokens, natives, restore));
        }
        if (hover.value() instanceof ShowEntity entity && entity.name() != null) {
            return net.kyori.adventure.text.event.HoverEvent.showEntity(entity.name(ocfg$mapAdventure(entity.name(), tokens, natives, restore)));
        }
        return hover;
    }

    //? if >= 1.21.5 {
    @Unique
    @SuppressWarnings("rawtypes")
    private static net.kyori.adventure.text.event.ClickEvent ocfg$adventureClick(ClickEvent click) {
        return switch (click) {
            case ClickEvent.OpenUrl(URI uri) -> net.kyori.adventure.text.event.ClickEvent.openUrl(uri.toString());
            case ClickEvent.OpenFile(String path) -> net.kyori.adventure.text.event.ClickEvent.openFile(path);
            case ClickEvent.RunCommand(String command) -> net.kyori.adventure.text.event.ClickEvent.runCommand(command);
            case ClickEvent.SuggestCommand(String command) -> net.kyori.adventure.text.event.ClickEvent.suggestCommand(command);
            case ClickEvent.ChangePage(int page) -> net.kyori.adventure.text.event.ClickEvent.changePage(page);
            case ClickEvent.CopyToClipboard(String value) -> net.kyori.adventure.text.event.ClickEvent.copyToClipboard(value);
            //? if >= 1.21.6 {
            //~ if < 26.4 'new VanillaDialog' -> 'new DialogHolder'
            case ClickEvent.ShowDialog(Holder<Dialog> dialog) -> net.kyori.adventure.text.event.ClickEvent.showDialog(new VanillaDialog(dialog));
            case ClickEvent.Custom(Identifier id, Optional<Tag> payload) -> {
                Key key = Key.key(id.getNamespace(), id.getPath());
                //? if >= 26.2 {
                yield payload.isPresent() ? net.kyori.adventure.text.event.ClickEvent.custom(key, BinaryTagHolder.binaryTagHolder(payload.get().toString())) : net.kyori.adventure.text.event.ClickEvent.custom(key);
                //?} else
                //yield net.kyori.adventure.text.event.ClickEvent.custom(key, BinaryTagHolder.binaryTagHolder(payload.map(Tag::toString).orElse("{}")));
            }
            //?}
            default -> null;
        };
    }

    @Unique
    @SuppressWarnings("rawtypes")
    private static ClickEvent ocfg$nativeClick(net.kyori.adventure.text.event.ClickEvent click) {
        String action = Action.NAMES.key(click.action());
        Payload payload = click.payload();
        if (action != null && payload instanceof Payload.Text text) {
            String value = text.value();
            return switch (action) {
                case "open_url" -> {
                    try {
                        yield new ClickEvent.OpenUrl(URI.create(value));
                    } catch (IllegalArgumentException e) {
                        yield null;
                    }
                }
                case "open_file" -> new ClickEvent.OpenFile(value);
                case "run_command" -> new ClickEvent.RunCommand(value);
                case "suggest_command" -> new ClickEvent.SuggestCommand(value);
                case "copy_to_clipboard" -> new ClickEvent.CopyToClipboard(value);
                default -> null;
            };
        }
        if ("change_page".equals(action) && payload instanceof Payload.Int page) {
            return new ClickEvent.ChangePage(page.integer());
        }
        //? if >= 1.21.6 {
        if (payload instanceof Payload.Dialog dialog) {
            //~ if < 26.4 'VanillaDialog(' -> 'DialogHolder('
            return dialog.dialog() instanceof VanillaDialog(Holder<Dialog> holder) ? new ClickEvent.ShowDialog(holder) : null;
        }
        if (payload instanceof Payload.Custom custom) {
            BinaryTagHolder nbt = custom.nbt();
            try {
                Optional<Tag> tag = nbt == null ? Optional.empty() : Optional.of(TagParser.create(NbtOps.INSTANCE).parseFully(nbt.string()));
                return new ClickEvent.Custom(Identifier.fromNamespaceAndPath(custom.key().namespace(), custom.key().value()), tag);
            } catch (CommandSyntaxException e) {
                return null;
            }
        }
        //?}
        return null;
    }
    //?} else {
    /*@Unique
    @SuppressWarnings("rawtypes")
    private static net.kyori.adventure.text.event.ClickEvent ocfg$adventureClick(ClickEvent click) {
        ClickEvent.Action action = click.getAction();
        String value = click.getValue();
        net.kyori.adventure.text.event.ClickEvent adventure;
        if (action == ClickEvent.Action.OPEN_URL) {
            adventure = net.kyori.adventure.text.event.ClickEvent.openUrl(value);
        } else if (action == ClickEvent.Action.OPEN_FILE) {
            adventure = net.kyori.adventure.text.event.ClickEvent.openFile(value);
        } else if (action == ClickEvent.Action.RUN_COMMAND) {
            adventure = net.kyori.adventure.text.event.ClickEvent.runCommand(value);
        } else if (action == ClickEvent.Action.SUGGEST_COMMAND) {
            adventure = net.kyori.adventure.text.event.ClickEvent.suggestCommand(value);
        } else if (action == ClickEvent.Action.CHANGE_PAGE) {
            try {
                adventure = net.kyori.adventure.text.event.ClickEvent.changePage(Integer.parseInt(value));
            } catch (NumberFormatException e) {
                return null;
            }
        //? if > 1.8.9 {
        } else if (action == ClickEvent.Action.COPY_TO_CLIPBOARD) {
            adventure = net.kyori.adventure.text.event.ClickEvent.copyToClipboard(value);
        //?}
        } else {
            return null;
        }
        return adventure;
    }

    @Unique
    @SuppressWarnings("rawtypes")
    private static ClickEvent ocfg$nativeClick(net.kyori.adventure.text.event.ClickEvent click) {
        String action = Action.NAMES.key(click.action());
        Payload payload = click.payload();
        if ("change_page".equals(action) && payload instanceof Payload.Int page) {
            return new ClickEvent(ClickEvent.Action.CHANGE_PAGE, Integer.toString(page.integer()));
        }
        if (action == null || !(payload instanceof Payload.Text text)) {
            return null;
        }
        ClickEvent.Action nativeAction = switch (action) {
            case "open_url" -> ClickEvent.Action.OPEN_URL;
            case "open_file" -> ClickEvent.Action.OPEN_FILE;
            case "run_command" -> ClickEvent.Action.RUN_COMMAND;
            case "suggest_command" -> ClickEvent.Action.SUGGEST_COMMAND;
            //? if > 1.8.9
            case "copy_to_clipboard" -> ClickEvent.Action.COPY_TO_CLIPBOARD;
            default -> null;
        };
        return nativeAction != null ? new ClickEvent(nativeAction, text.value()) : null;
    }
    *///?}

    //? if = 1.8.9 {
    /*@Unique
    @SuppressWarnings("deprecation")
    private static net.kyori.adventure.text.event.HoverEvent<?> ocfg$adventureHover(HoverEvent hover) {
        try {
            NbtCompound nbt = SnbtParser.parse(hover.getValue().getString());
            if (hover.getAction() == HoverEvent.Action.SHOW_ITEM) {
                Key item = Key.key(nbt.getString("id"));
                int count = nbt.getByte("Count");
                return net.kyori.adventure.text.event.HoverEvent.showItem(nbt.contains("tag", 10)
                        ? ShowItem.showItem(item, count, BinaryTagHolder.binaryTagHolder(nbt.getCompound("tag").toString()))
                        : ShowItem.showItem(item, count));
            }
            if (hover.getAction() == HoverEvent.Action.SHOW_ENTITY) {
                String type = nbt.getString("type").toLowerCase(Locale.ROOT);
                return net.kyori.adventure.text.event.HoverEvent.showEntity(
                        Key.key(type.isEmpty() ? "player" : type),
                        UUID.fromString(nbt.getString("id")),
                        nbt.contains("name", 8) ? Component.text(nbt.getString("name")) : null
                );
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    @Unique
    @SuppressWarnings("deprecation")
    private static HoverEvent ocfg$nativeHover(net.kyori.adventure.text.event.HoverEvent<?> hover) {
        if (hover.value() instanceof ShowEntity entity) {
            NbtCompound nbt = new NbtCompound();
            Key type = entity.type();
            nbt.putString("type", type.namespace().equals(Key.MINECRAFT_NAMESPACE) ? type.value() : type.asString());
            nbt.putString("id", entity.id().toString());
            Component name = entity.name();
            if (name != null) {
                nbt.putString("name", name instanceof TextComponent text && text.children().isEmpty() && text.style().isEmpty()
                        ? text.content()
                        : ocfg$toNative(name).getFormattedString());
            }
            return new HoverEvent(HoverEvent.Action.SHOW_ENTITY, new LiteralText(nbt.toString()));
        }
        if (!(hover.value() instanceof ShowItem item) || !item.dataComponents().isEmpty()
                || item.count() < Byte.MIN_VALUE || item.count() > Byte.MAX_VALUE) {
            return null;
        }
        try {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("id", item.item().asString());
            nbt.putByte("Count", (byte) item.count());
            nbt.putShort("Damage", (short) 0);
            if (item.nbt() != null) {
                nbt.put("tag", SnbtParser.parse(item.nbt().string()));
            }
            return new HoverEvent(HoverEvent.Action.SHOW_ITEM, new LiteralText(nbt.toString()));
        } catch (Exception e) {
            return null;
        }
    }
    *///?}

    //? if >= 26.1 {
    @Unique
    private static void ocfg$stripColorAlpha(JsonElement element) {
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                ocfg$stripColorAlpha(child);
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
                    ocfg$stripColorAlpha(value);
                }
            }
        }
    }
    //?}

    @Unique
    //~ if = 1.8.9 'static Component' -> 'static Text', 'net.kyori.adventure.text.Component' -> 'Component'
    private static Component ocfg$toNative(net.kyori.adventure.text.Component component) {
        //? if >=1.21.4 {
        return MinecraftClientAudiences.of().asNative(component);
        //?} else {
        /*return FabricClientAudiences.of().toNative(component);
        *///?}
    }
}
