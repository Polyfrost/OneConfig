package org.polyfrost.oneconfig.api.platform.v1.internal

import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.api.platform.v1.Options

open class OptionsImpl : Options {
    override val guiScale: Float
        get() {
            // effective scale never 0 or Auto and matches what GlHost.blitHud uses
            // options.guiScale().get() returns the raw option which mis-sizes the HUD into the top-left
            //? if = 1.8.9 {
            /*return Minecraft.getInstance().window.exactGuiScale.toFloat()
            *///?} else {
            return Minecraft.getInstance().window.guiScale.toFloat()
            //?}
        }
}
