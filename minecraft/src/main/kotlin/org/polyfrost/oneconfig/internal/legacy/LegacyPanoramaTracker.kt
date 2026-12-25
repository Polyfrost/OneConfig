package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen

object LegacyPanoramaTracker {
    private var panorama: TitleScreen? = null

    @JvmStatic
    fun capture(screen: Screen?) {
        if (screen is TitleScreen) {
            panorama = screen
        }
    }

    @JvmStatic
    fun current(): TitleScreen? = panorama
}
*///?}
