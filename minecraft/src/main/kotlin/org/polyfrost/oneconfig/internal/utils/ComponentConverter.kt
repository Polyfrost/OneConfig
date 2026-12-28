package org.polyfrost.oneconfig.internal.utils

import net.minecraft.network.chat.Component
import net.kyori.adventure.text.Component as AdventureComponent

//? if >= 26.1 {
import com.google.gson.JsonElement
import com.google.gson.JsonParseException
import com.google.gson.JsonPrimitive
import com.mojang.serialization.JsonOps
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer
import net.minecraft.client.Minecraft
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.ComponentSerialization
//?}

//? if >= 1.21.4 {
import net.kyori.adventure.platform.modcommon.MinecraftClientAudiences
//?}

//? if > 1.8.9 {
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.ComponentContents
import net.minecraft.network.chat.MutableComponent
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.contents.TranslatableContents
import org.apache.logging.log4j.LogManager
//?}

//? if < 1.21.4 {
/*import net.kyori.adventure.platform.fabric.FabricClientAudiences
*///?}

/**
 * Converts chat components between Minecraft and Adventure. Vanilla refuses to encode some click
 * events (such as `open_file`) and Adventure's reader rejects a `custom` click event
 * with a compound payload, so [toAdventure] throws for messages that carry them.
 */
object ComponentConverter {
    //? if > 1.8.9
    private val LOGGER = LogManager.getLogger("OneConfig/Chat")

    @JvmStatic
    fun toAdventure(component: Component): AdventureComponent {
        //? if >= 26.1 {
        val tree = ComponentSerialization.CODEC
            .encodeStart(registries().createSerializationContext(JsonOps.INSTANCE), component)
            .getOrThrow { JsonParseException(it) }
        stripColorAlpha(tree)
        return GsonComponentSerializer.gson().deserializeFromTree(tree)
        //?} elif >= 1.21.4 {
        /*return MinecraftClientAudiences.of().asAdventure(component)
        *///?} elif > 1.8.9 {
        /*return component.asComponent()
        *///?} else
        //return FabricClientAudiences.of().asAdventure(component)
    }

    @JvmStatic
    fun toNative(component: AdventureComponent): Component {
        //? if >= 1.21.4 {
        return MinecraftClientAudiences.of().asNative(component)
        //?} else
        //return FabricClientAudiences.of().toNative(component)
    }

    //? if > 1.8.9 {

    /**
     * Converts a message that [toAdventure] cannot, leaving out the click events that do not
     * convert. The result is only for reading; converting it back would lose those events.
     */
    @JvmStatic
    fun toAdventureWithoutBrokenClickEvents(component: Component): AdventureComponent =
        toAdventure(withoutBrokenClickEvents(component, ::convertsToAdventure))

    internal fun withoutBrokenClickEvents(component: Component, converts: (ClickEvent) -> Boolean): Component {
        val copy = MutableComponent.create(withoutBrokenClickEvents(component.contents, converts))
            .setStyle(withoutBrokenClickEvent(component.style, converts))
        for (sibling in component.siblings) {
            copy.append(withoutBrokenClickEvents(sibling, converts))
        }
        return copy
    }

    private fun withoutBrokenClickEvent(style: Style, converts: (ClickEvent) -> Boolean): Style {
        val click = style.clickEvent
        return if (click != null && !converts(click)) style.withClickEvent(null) else style
    }

    private fun convertsToAdventure(click: ClickEvent): Boolean {
        try {
            toAdventure(Component.empty().withStyle { it.withClickEvent(click) })
            return true
        } catch (e: RuntimeException) {
            LOGGER.debug("Dropping a click event that cannot be converted: {}", click, e)
            return false
        }
    }

    private fun withoutBrokenClickEvents(contents: ComponentContents, converts: (ClickEvent) -> Boolean): ComponentContents {
        if (contents !is TranslatableContents) return contents
        val args = contents.args.clone()
        for (i in args.indices) {
            val arg = args[i]
            if (arg is Component) args[i] = withoutBrokenClickEvents(arg, converts)
        }
        return TranslatableContents(contents.key, contents.fallback, args)
    }
    //?}

    //? if >= 26.1 {
    private fun registries(): RegistryAccess =
        Minecraft.getInstance().level?.registryAccess() ?: RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)

    private fun stripColorAlpha(element: JsonElement) {
        if (element.isJsonArray) {
            for (child in element.asJsonArray) stripColorAlpha(child)
        } else if (element.isJsonObject) {
            for (entry in element.asJsonObject.entrySet()) {
                val value = entry.value
                if (entry.key == "color" && value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                    val color = value.asString
                    if (color.length == 9 && color[0] == '#') entry.setValue(JsonPrimitive("#" + color.substring(3)))
                } else {
                    stripColorAlpha(value)
                }
            }
        }
    }
    //?}
}
