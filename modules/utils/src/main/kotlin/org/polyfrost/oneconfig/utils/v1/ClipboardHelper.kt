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

package org.polyfrost.oneconfig.utils.v1

import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import org.polyfrost.oneconfig.api.platform.v1.Platform
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage
import java.lang.reflect.Method
import java.nio.file.Files
import java.util.Locale
import java.util.ServiceLoader
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import javax.imageio.ImageIO

/**
 * Cross-platform system clipboard access
 *
 * Uses SDL when the game window runs on it, otherwise GLFW/AWT on Windows/Linux and NSPasteboard on macOS
 *
 * Images prefer AWT on Windows and NSPasteboard on macOS, falling back to SDL
 */
public object ClipboardHelper {

    private val LOGGER = LogManager.getLogger("OneConfig/Clipboard")

    private val IS_MAC = System.getProperty("os.name", "")
            .lowercase(Locale.ROOT)
            .contains("mac")

    private const val MACOS_CLIPBOARD_CLASS = "org.polyfrost.oneconfig.utils.v1.MacOSClipboard"
    private const val GLFW_CLASS = "org.lwjgl.glfw.GLFW"
    private const val MAC_TIMEOUT_SECONDS = 30L

    private val SDL: SdlClipboard? = loadSdl()

    @JvmStatic
    public fun getString(): String? {
        try {
            if (SDL != null) {
                return SDL.string
            }
            if (IS_MAC) {
                return invokeMacNullable("getString")
            }
            val nativeValue = getStringFromGlfw()
            if (nativeValue != null) {
                return nativeValue
            }
            val clipboard = Toolkit.getDefaultToolkit().systemClipboard
            if (!clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
                return null
            }
            return clipboard.getData(DataFlavor.stringFlavor) as String?
        } catch (t: Throwable) {
            LOGGER.debug("Failed to read clipboard text", t)
            return null
        }
    }

    @JvmStatic
    public fun setString(value: String?): Boolean {
        if (value.isNullOrEmpty()) {
            return clear()
        }
        try {
            if (SDL != null && SDL.setString(value)) {
                return true
            }
            if (IS_MAC) {
                return invokeMacBoolean("setString", value)
            }
            if (setStringWithGlfw(value)) {
                return true
            }
            Toolkit.getDefaultToolkit().systemClipboard
                    .setContents(StringSelection(value), null)
            return true
        } catch (t: Throwable) {
            LOGGER.debug("Failed to write clipboard text", t)
            return false
        }
    }

    @JvmStatic
    public fun setImage(image: BufferedImage?): Boolean {
        if (image == null) {
            return clear()
        }
        try {
            if (IS_MAC) {
                return setImageWithMac(image) || setImageWithSdl(image)
            }
            if (DesktopHelper.isWindows) {
                return setImageWithAwt(image) || setImageWithSdl(image)
            }
            return setImageWithSdl(image) || setImageWithAwt(image)
        } catch (e: CompletionException) {
            // trying another way this late could replace something that was copied since
            LOGGER.debug("Timed out writing the clipboard image", e)
            return false
        }
    }

    private fun rethrowTimeout(t: Throwable) {
        if (t is CompletionException && t.cause is TimeoutException) throw t
    }

    private fun onRenderThread(action: () -> Boolean): Boolean =
        CompletableFuture.supplyAsync(action, Platform.screen()::runOnUiThread).orTimeout(MAC_TIMEOUT_SECONDS, TimeUnit.SECONDS).join()

    @JvmStatic
    public fun setTransferable(transferable: Transferable?): Boolean {
        if (transferable == null) {
            return clear()
        }
        try {
            if (transferable.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                val data = transferable.getTransferData(DataFlavor.stringFlavor)
                if (data is String) {
                    return setString(data)
                }
            }
            if (IS_MAC) {
                LOGGER.debug("Non-text transferable not supported on macOS clipboard bridge")
                return false
            }
            Toolkit.getDefaultToolkit().systemClipboard.setContents(transferable, null)
            return true
        } catch (t: Throwable) {
            LOGGER.debug("Failed to write clipboard transferable", t)
            return false
        }
    }

    @JvmStatic
    public fun clear(): Boolean {
        try {
            if (SDL != null && SDL.clear()) {
                return true
            }
            if (IS_MAC) {
                return onRenderThread { invokeMacBoolean("clear") }
            }
            if (setStringWithGlfw("")) {
                return true
            }
            Toolkit.getDefaultToolkit().systemClipboard
                    .setContents(StringSelection(""), null)
            return true
        } catch (t: Throwable) {
            LOGGER.debug("Failed to clear clipboard", t)
            return false
        }
    }

    @Throws(ReflectiveOperationException::class)
    private fun invokeMacNullable(methodName: String): String? {
        val clazz = Class.forName(MACOS_CLIPBOARD_CLASS)
        val method = clazz.getMethod(methodName)
        return method.invoke(null) as String?
    }

    @Throws(ReflectiveOperationException::class)
    private fun invokeMacBoolean(methodName: String, vararg args: String): Boolean {
        val clazz = Class.forName(MACOS_CLIPBOARD_CLASS)
        val method = if (args.isEmpty()) clazz.getMethod(methodName) else clazz.getMethod(methodName, String::class.java)
        return method.invoke(null, *args) == true
    }

    private fun loadSdl(): SdlClipboard? {
        try {
            for (clipboard in ServiceLoader.load(SdlClipboard::class.java, SdlClipboard::class.java.classLoader)) {
                if (clipboard.isAvailable) {
                    return clipboard
                }
            }
        } catch (t: Throwable) {
            LOGGER.debug("Failed to load the SDL clipboard", t)
        }
        return null
    }

    private fun getStringFromGlfw(): String? {
        try {
            val method = Class.forName(GLFW_CLASS).getMethod("glfwGetClipboardString", Long::class.java)
            return method.invoke(null, Platform.compatibility().windowHandle()) as String?
        } catch (t: Throwable) {
            LOGGER.debug("Failed to read GLFW clipboard text", t)
            return null
        }
    }

    private fun setStringWithGlfw(value: String): Boolean {
        try {
            val clazz = Class.forName(GLFW_CLASS)
            val method = findGlfwSetClipboardString(clazz)
            if (method == null) {
                return false
            }
            method.invoke(null, Platform.compatibility().windowHandle(), value)
            return true
        } catch (t: Throwable) {
            LOGGER.debug("Failed to write GLFW clipboard text", t)
            return false
        }
    }

    private fun findGlfwSetClipboardString(clazz: Class<*>): Method? {
        for (method in clazz.methods) {
            if (method.name != "glfwSetClipboardString") {
                continue
            }
            val parameterTypes = method.parameterTypes
            if (parameterTypes.size == 2 &&
                    parameterTypes[0] === Long::class.java &&
                    parameterTypes[1].isAssignableFrom(String::class.java)) {
                return method
            }
        }
        return null
    }

    private fun setImageWithMac(image: BufferedImage): Boolean {
        try {
            val temp = Files.createTempFile("oneconfig-clipboard-", ".png")
            try {
                ImageIO.write(image, "png", temp.toFile())
                // only this part needs the main thread, which is the render thread
                return onRenderThread { invokeMacBoolean("copyImageFromPath", temp.toAbsolutePath().toString()) }
            } finally {
                Files.deleteIfExists(temp)
            }
        } catch (t: Throwable) {
            rethrowTimeout(t)
            LOGGER.debug("Failed to write macOS clipboard image", t)
            return false
        }
    }

    private fun setImageWithAwt(image: BufferedImage): Boolean {
        try {
            Toolkit.getDefaultToolkit().systemClipboard
                    .setContents(ImageSelection(image), null)
            return true
        } catch (t: Throwable) {
            LOGGER.debug("Failed to write AWT clipboard image", t)
            return false
        }
    }

    private fun setImageWithSdl(image: BufferedImage): Boolean {
        try {
            return SDL != null && SDL.setImage(image)
        } catch (t: Throwable) {
            rethrowTimeout(t)
            LOGGER.debug("Failed to write SDL clipboard image", t)
            return false
        }
    }

    private class ImageSelection(private val image: Image) : Transferable {

        override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor)

        override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = DataFlavor.imageFlavor == flavor

        @Throws(UnsupportedFlavorException::class)
        override fun getTransferData(flavor: DataFlavor): Any {
            if (DataFlavor.imageFlavor != flavor) {
                throw UnsupportedFlavorException(flavor)
            }
            return image
        }
    }
}
