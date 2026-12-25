package org.polyfrost.oneconfig.internal.legacy.compat

//? if = 1.8.9 {
/*import net.minecraft.client.player.AbstractClientPlayer
import org.polyfrost.oneconfig.internal.legacy.PlayerSkin

@JvmDefaultWithoutCompatibility
interface ClientPlayerCompat {
    val skin: PlayerSkin
        get() = PlayerSkin((this as Any as AbstractClientPlayer).skinTextureLocation)
}
*///?}
