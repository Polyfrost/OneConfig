package org.polyfrost.oneconfig.api.platform.v1.internal

//? if >= 1.21.8 {
import net.minecraft.client.Minecraft
import org.polyfrost.compose.host.ComposeHost
//?}
import org.polyfrost.compose.minecraft.platform.McWindow
import org.polyfrost.oneconfig.api.platform.v1.Options

open class OptionsImpl : Options {
    //? if >= 1.21.8 {
    private var framebufferWidth = 0
    private var framebufferHeight = 0
    private var guiWidth = 0
    private var guiHeight = 0
    private var roundedScale = 0
    private var exactScale = 0f
    //?}

    // must match the scale PolyCompose draws the HUD at: options.guiScale() can be 0 (Auto), and Window.guiScale is
    // rounded when another mod sets a fractional scale, and either one misplaces and mis-sizes every HUD
    override val guiScale: Float
        get() {
            //? if >= 1.21.8 {
            val override = ComposeHost.guiScaleOverride()
            if (override > 0f) return override
            val window = Minecraft.getInstance().window
            if (window.width != framebufferWidth || window.height != framebufferHeight ||
                window.guiScaledWidth != guiWidth || window.guiScaledHeight != guiHeight || window.guiScale != roundedScale
            ) {
                exactScale = McWindow.effectiveGuiScale()
                framebufferWidth = window.width
                framebufferHeight = window.height
                guiWidth = window.guiScaledWidth
                guiHeight = window.guiScaledHeight
                roundedScale = window.guiScale
            }
            return exactScale
            //?} else
            //return McWindow.effectiveGuiScale()
        }
}
