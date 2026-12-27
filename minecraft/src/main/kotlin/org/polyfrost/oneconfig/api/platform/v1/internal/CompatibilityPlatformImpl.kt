package org.polyfrost.oneconfig.api.platform.v1.internal

import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.metadata.CustomValue
import net.kyori.adventure.text.Component
import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform
import org.polyfrost.oneconfig.api.platform.v1.Keys
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Options

//? if >= 1.21.4 {
import net.kyori.adventure.platform.modcommon.MinecraftClientAudiences
//?}

//? if > 1.8.9 {
import net.minecraft.SharedConstants

//?}

//? if < 1.21.4 {
/*import net.kyori.adventure.platform.fabric.FabricClientAudiences
*///?}

open class CompatibilityPlatformImpl : CompatibilityPlatform {
    private val options: Options = OptionsImpl()
    private val keys: Keys = KeysImpl()

    override fun displayChatMessage(text: Component) {
        val minecraft = Minecraft.getInstance()
        if (!minecraft.isSameThread) {
            minecraft.execute { displayChatMessage(text) }
            return
        }
        //? if >=1.21.4 {
        MinecraftClientAudiences.of().audience().sendMessage(text)
        //?} else {
        /*FabricClientAudiences.of().audience().sendMessage(text)
        *///?}
    }

    override val mods: Set<ModInfo>
        get() = FabricLoader.getInstance().allMods.mapTo(HashSet()) { mod ->
            val metadata = mod.metadata
            ModInfo(
                // so the copy's settings, snapshots and cards stay those of the mod it stands in for
                liveCopies.getOrDefault(metadata.id, metadata.id),
                metadata.name,
                metadata.version.friendlyString,
                mod.rootPaths.firstOrNull(),
                metadata.getIconPath(Int.MAX_VALUE).orElse(null),
                metadata.authors.map { it.name }.filter { it.isNotBlank() }.joinToString(),
                metadata.contributors.map { it.name }.filter { it.isNotBlank() }.joinToString(),
                metadata.description,
            )
        }

    override fun getModLinks(modId: String): Map<String, String> {
        val loadedId = liveCopies.entries.firstOrNull { it.value == modId }?.key ?: modId
        val metadata = FabricLoader.getInstance().getModContainer(loadedId).orElse(null)?.metadata ?: return emptyMap()
        val links = LinkedHashMap(metadata.contact.asMap())
        metadata.getCustomValue("modmenu").objectOrNull()?.get("links").objectOrNull()?.forEach { (key, value) ->
            if (value.type == CustomValue.CvType.STRING) links[key] = value.asString
        }
        return links
    }

    private fun CustomValue?.objectOrNull(): CustomValue.CvObject? = this?.takeIf { it.type == CustomValue.CvType.OBJECT }?.asObject

    override val isDevelopment: Boolean
        get() = FabricLoader.getInstance().isDevelopmentEnvironment

    override fun version(): String {
        //? if > 1.8.9 {
        //~ if >= 1.21.8 '.name' -> '.name()'
        return SharedConstants.getCurrentVersion().name()
        //?} else
        //return FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().metadata.version.friendlyString
    }

    override fun loader(): String = "fabric"

    override fun options(): Options = options

    override fun keys(): Keys = keys

    override fun windowHandle(): Long {
        //~ if >= 1.21.10 '.window.window' -> '.window.handle()'
        return Minecraft.getInstance().window.handle()
    }

    override fun fps(): Int = Minecraft.getInstance().fps

    override fun resolveComponent(component: Component): String {
        //? if >=1.21.4 {
        val minecraftComponent = MinecraftClientAudiences.of().asNative(component)
        //?} else {
        /*val minecraftComponent = FabricClientAudiences.of().toNative(component)
        *///?}
        return minecraftComponent.string
    }

    override fun wrapPlatformComponent(component: Any): Any {
        if (component is net.minecraft.network.chat.Component) {
            //? if >=1.21.4 {
            return MinecraftClientAudiences.of().asAdventure(component)
            //?} else {
            /*return component.asComponent()
            *///?}
        }
        return component
    }

    companion object {

        // by its own id, the mod each copy stands in for that Hotwire runs in place of a mod it could not update in place
        @Volatile @JvmField var liveCopies: Map<String, String> = emptyMap()
    }
}
