package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft
import net.minecraft.client.render.Window as ScaledWindow
import org.lwjgl.sdl.SDLVideo
import org.lwjgl.sdl.SDL_DisplayMode
import pl.tomgirl.pylon.window.DisplaySdl
import kotlin.math.abs

// We need this shim because Window#getWidth/getHeight return GUI-scaled dimensions in legacy but framebuffer dimensions in modern.
class Window(private val minecraft: Minecraft) {
    private val scaled = ScaledWindow(minecraft)
    private val display = DisplaySdl.instance()

    @Suppress("MemberNameEqualsClassName") // named like in modern Minecraft
    val window: Long
        get() = display.handle

    fun handle(): Long = display.handle

    val width: Int
        get() = display.width

    val height: Int
        get() = display.height

    val screenWidth: Int
        get() = display.windowWidth

    val screenHeight: Int
        get() = display.windowHeight

    val refreshRate: Int
        get() {
            val handle = display.handle
            val mode = SDLVideo.SDL_GetWindowFullscreenMode(handle) ?: displayMode(handle)
            return mode?.refresh_rate()?.toInt() ?: 0
        }

    private fun displayMode(handle: Long): SDL_DisplayMode? {
        val displayId = SDLVideo.SDL_GetDisplayForWindow(handle)
        return if (displayId == 0) null else SDLVideo.SDL_GetCurrentDisplayMode(displayId)
    }

    val guiScaledWidth: Int
        get() = this.scaled.width

    val guiScaledHeight: Int
        get() = this.scaled.height

    val guiScale: Int
        get() = this.scaled.scale

    val exactGuiScale: Double
        get() {
            val scale = this.scaled.scale
            val scaledWidth = this.scaled.scaledWidth
            if (scaledWidth <= 0) return scale.toDouble()
            val exact = this.minecraft.width / scaledWidth
            return if (abs(exact - scale) < 1.0E-4) scale.toDouble() else exact
        }
}
*///?}
