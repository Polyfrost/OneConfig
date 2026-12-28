package org.polyfrost.oneconfig.internal.legacy.compat

//? if = 1.8.9 {
/*import com.mojang.authlib.GameProfile
import com.mojang.authlib.minecraft.MinecraftProfileTexture
import net.minecraft.client.resource.skin.SkinManager
import org.polyfrost.oneconfig.internal.legacy.PlayerSkin

import java.util.concurrent.CompletableFuture

@JvmDefaultWithoutCompatibility
interface SkinManagerCompat {
    fun getOrLoad(profile: GameProfile): CompletableFuture<PlayerSkin> {
        val manager = this as Any as SkinManager
        val future = CompletableFuture<PlayerSkin>()
        manager.register(profile, { type, location, _ ->
            if (type == MinecraftProfileTexture.Type.SKIN) {
                future.complete(PlayerSkin(location))
            }
        }, true)
        return future
    }
}
*///?}
