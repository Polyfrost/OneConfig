package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component.Serializer

class FabricClientAudiences private constructor() {
    private val audience = object : Audience {
        override fun sendMessage(message: Component) {
            Minecraft.getInstance().gui.chat.addMessage(toNative(message))
        }
    }

    fun audience(): Audience = this.audience

    fun toNative(component: Component): net.minecraft.network.chat.Component {
        val json = LEGACY_JSON.serializeToTree(component)
        try {
            return Serializer.fromJson(json.toString())
        } catch (_: JsonParseException) {
            removeUnparsableHovers(json)
            return Serializer.fromJson(json.toString())
        }
    }

    fun asAdventure(component: net.minecraft.network.chat.Component): Component {
        if (component is org.polyfrost.oneconfig.internal.legacy.chat.Component) {
            return component.asComponent()
        }
        return LEGACY_JSON.deserialize(Serializer.toJson(component))
    }

    companion object {
        private val INSTANCE = FabricClientAudiences()
        private val LEGACY_JSON = GsonComponentSerializer.colorDownsamplingGson()

        @JvmStatic
        fun of(): FabricClientAudiences = INSTANCE

        private fun removeUnparsableHovers(json: JsonElement) {
            if (json.isJsonArray) {
                for (element in json.asJsonArray) {
                    removeUnparsableHovers(element)
                }
            } else if (json.isJsonObject) {
                val `object` = json.asJsonObject
                for (entry in `object`.entrySet()) {
                    removeUnparsableHovers(entry.value)
                }
                val hover = `object`.get("hoverEvent")
                if (hover != null && hover.isJsonObject && hover.asJsonObject.has("value")) {
                    try {
                        Serializer.fromJson(hover.asJsonObject.get("value").toString())
                    } catch (_: JsonParseException) {
                        `object`.remove("hoverEvent")
                    }
                }
            }
        }
    }
}
*///?}
