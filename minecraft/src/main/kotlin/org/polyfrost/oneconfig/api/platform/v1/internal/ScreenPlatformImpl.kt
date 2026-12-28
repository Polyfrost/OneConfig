/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.platform.v1.internal

import java.nio.file.Path
import java.util.Collections
import java.util.concurrent.CopyOnWriteArrayList
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
//? if > 1.8.9
import net.minecraft.client.MouseHandler
import net.minecraft.client.gui.screens.ChatScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
//? if > 1.8.9
import net.minecraft.client.GameNarrator
import org.polyfrost.oneconfig.api.event.v1.EventDelay
import org.polyfrost.oneconfig.api.event.v1.events.FramebufferRenderEvent
import org.polyfrost.oneconfig.api.platform.v1.ScreenPlatform
import org.polyfrost.compose.minecraft.screen.ComposeScreen
import org.polyfrost.compose.minecraft.screen.ComposeSupport
import org.polyfrost.compose.minecraft.render.gl.GlHost
import org.polyfrost.oneconfig.internal.ui.compose.impls.HudEditorUIScreen
import org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen

//? if = 1.8.9
//import org.polyfrost.oneconfig.internal.legacy.LegacyPanoramaTracker

open class ScreenPlatformImpl : ScreenPlatform {

    private val fileDropListeners = CopyOnWriteArrayList<ScreenPlatform.FileDropListener>()

    private var pendingDropX = Float.NaN
    private var pendingDropY = Float.NaN

    override fun runOnUiThread(action: Runnable) {
        val minecraft = Minecraft.getInstance()
        if (minecraft == null || minecraft.isSameThread) action.run()
        else minecraft.execute(action)
    }

    override fun supportsBackdropGlass(): Boolean = !GlHost.vanillaPipeline

    override fun viewportWidth(): Int = Minecraft.getInstance().window.width

    override fun viewportHeight(): Int = Minecraft.getInstance().window.height

    override fun windowWidth(): Int = Minecraft.getInstance().window.screenWidth

    override fun windowHeight(): Int = Minecraft.getInstance().window.screenHeight

    override fun guiWidth(): Int = Minecraft.getInstance().window.guiScaledWidth

    override fun guiHeight(): Int = Minecraft.getInstance().window.guiScaledHeight

    // on Windows contentScale reflects DPI rather than the framebuffer to window ratio so using it
    // here sized the UI wrong (#478) so compute the ratio directly instead
    // https://github.com/glfw/glfw/pull/2457
    override fun pixelRatio(): Float {
        val win = windowWidth()
        if (win > 0) return viewportWidth().toFloat() / win
        return 1.0f
    }

    override fun display(screen: Any?, frames: Int) {
        if (!Minecraft.getInstance().isSameThread) {
            Minecraft.getInstance().schedule({ display(screen, frames) })
            return
        }
        // chat runs a command before closing itself, which would replace a screen set right away
        if (screen != null && frames < 1 && current<Any>() is ChatScreen) {
            display(screen, 1)
            return
        }
        val unavailable = if (screen is ComposeScreen) ComposeSupport.unavailableReason() else null
        if (unavailable != null) {
            showMessage(unavailable)
            return
        }
        //? if >= 26.2 {
        // 26.2 removed Minecraft#setScreen so use Gui#setScreen not setScreenAndShow which force-calls
        // renderFrame and re-enters our renderFrame mixin giving a nested frame and a black flash
        if (frames < 1) Minecraft.getInstance().gui.setScreen(screen as Screen?)
        else EventDelay.of(FramebufferRenderEvent.End::class.java, frames, Runnable { Minecraft.getInstance().gui.setScreen(screen as Screen?) })
        //?} elif > 1.8.9 {
        /*if (frames < 1) Minecraft.getInstance().setScreen(screen as Screen?)
        else EventDelay.of(FramebufferRenderEvent.End::class.java, frames, Runnable { Minecraft.getInstance().setScreen(screen as Screen?) })
        *///?} else {
        /*val target = if (screen == null && Minecraft.getInstance().level == null && current<Any>() is ComposeScreen) LegacyPanoramaTracker.current() else screen
        if (frames < 1) Minecraft.getInstance().setScreen(target as Screen?)
        else EventDelay.of(FramebufferRenderEvent.End::class.java, frames, Runnable { Minecraft.getInstance().setScreen(target as Screen?) })
        *///?}
    }

    override fun showMessage(message: String?) {
        if (message.isNullOrEmpty()) return
        if (!Minecraft.getInstance().isSameThread) {
            Minecraft.getInstance().schedule({ showMessage(message) })
            return
        }
        if (Minecraft.getInstance().gui == null) return
        //~ if >= 26.2 'gui.chat' -> 'gui.hud.chat'
        val chat = Minecraft.getInstance().gui.hud.chat ?: return
        //~ if >= 26.1 'addMessage' -> 'addClientSystemMessage'
        chat.addClientSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED))
    }

    override fun narratorActive(): Boolean {
        //? if > 1.8.9 {
        val minecraft = Minecraft.getInstance()
        return minecraft.narrator.isActive && minecraft.options.narrator().get().shouldNarrateSystem()
        //?} else
        //return false
    }

    override fun narrate(text: String?, interrupt: Boolean) {
        //? if > 1.8.9 {
        if (text.isNullOrBlank() || !narratorActive()) return
        val narrator = Minecraft.getInstance().narrator
        //? if >= 1.21.8 {
        if (interrupt) narrator.saySystemNow(text)
        else narrator.saySystemQueued(Component.literal(text))
        //?} else {
        /*if (interrupt) narrator.sayNow(text)
        else narrator.say(Component.literal(text))
        *///?}
        //?}
    }

    override fun addFileDropListener(listener: ScreenPlatform.FileDropListener) {
        fileDropListeners.add(listener)
    }

    override fun removeFileDropListener(listener: ScreenPlatform.FileDropListener) {
        fileDropListeners.remove(listener)
    }

    open fun recordDropPosition(windowX: Float, windowY: Float) {
        pendingDropX = windowX
        pendingDropY = windowY
    }

    //? if > 1.8.9 {
    open fun dispatchFileDrop(paths: List<Path>) {
        val mouse = Minecraft.getInstance().mouseHandler
        //~ if >= 26.4 'pos()' -> 'pos'
        dispatchFileDrop(paths, mouse.xpos.toFloat(), mouse.ypos.toFloat())
    }
    //?}

    open fun dispatchFileDrop(paths: List<Path>, cursorX: Float, cursorY: Float) {
        val x = if (pendingDropX.isNaN()) cursorX else pendingDropX
        val y = if (pendingDropY.isNaN()) cursorY else pendingDropY
        pendingDropX = Float.NaN
        pendingDropY = Float.NaN
        if (paths.isEmpty()) return
        val dropped = Collections.unmodifiableList(ArrayList(paths))
        runOnUiThread {
            val screen: Any? = current<Any>()
            if (screen !is OneConfigUIScreen && screen !is HudEditorUIScreen) return@runOnUiThread
            for (listener in fileDropListeners) {
                try {
                    listener.onFilesDropped(dropped, x, y)
                } catch (t: Throwable) {
                    LOGGER.error("A file drop listener failed", t)
                }
            }
        }
    }

    @Suppress("UNCHECKED_CAST") // the caller names the screen type it expects
    override fun <T> current(): T? {
        //~ if >= 26.2 '.screen' -> '.gui.screen()'
        return Minecraft.getInstance().gui.screen() as T?
    }

    private companion object {
        private val LOGGER = LogManager.getLogger("OneConfig/ScreenPlatform")
    }
}
