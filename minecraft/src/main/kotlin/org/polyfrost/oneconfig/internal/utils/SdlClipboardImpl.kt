package org.polyfrost.oneconfig.internal.utils

import java.awt.image.BufferedImage
import org.polyfrost.oneconfig.utils.v1.SdlClipboard

//? if sdl {
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.function.Supplier
import javax.imageio.ImageIO
import net.minecraft.client.Minecraft
import org.lwjgl.sdl.SDL_ClipboardCleanupCallback
import org.lwjgl.sdl.SDL_ClipboardDataCallback
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil

import org.lwjgl.sdl.SDLClipboard.SDL_ClearClipboardData
import org.lwjgl.sdl.SDLClipboard.SDL_GetClipboardText
import org.lwjgl.sdl.SDLClipboard.SDL_SetClipboardData
import org.lwjgl.sdl.SDLClipboard.SDL_SetClipboardText
import org.lwjgl.system.MemoryUtil.NULL
import org.lwjgl.system.MemoryUtil.memByteBuffer
import org.lwjgl.system.MemoryUtil.memGetAddress
import org.lwjgl.system.MemoryUtil.memPutAddress
import org.lwjgl.system.MemoryUtil.memUTF8Safe
import org.lwjgl.system.MemoryUtil.nmemAllocChecked
import org.lwjgl.system.Pointer.POINTER_SIZE

//?}

class SdlClipboardImpl : SdlClipboard {
    //? if sdl {
    override val isAvailable: Boolean
        get() = true

    override val string: String?
        get() = onRenderThread { SDL_GetClipboardText() }?.ifEmpty { null }

    override fun setString(value: String): Boolean = onRenderThread { SDL_SetClipboardText(value) }

    @Throws(IOException::class)
    override fun setImage(image: BufferedImage): Boolean {
        val out = ByteArrayOutputStream()
        if (!ImageIO.write(image, "png", out)) return false
        val png = out.toByteArray()
        return onRenderThread {
            // the length followed by the PNG, owned by SDL until it calls the cleanup callback
            val data = nmemAllocChecked((POINTER_SIZE + png.size).toLong())
            memPutAddress(data, png.size.toLong())
            memByteBuffer(data + POINTER_SIZE, png.size).put(png)
            MemoryStack.stackPush().use { stack ->
                SDL_SetClipboardData(ImageCallbacks.DATA, ImageCallbacks.CLEANUP, data, stack.pointers(stack.UTF8(ImageCallbacks.IMAGE_MIME)))
            }
        }
    }

    override fun clear(): Boolean = onRenderThread { SDL_ClearClipboardData() }

    // shared by every image and never freed as SDL can ask for the data whenever something pastes it
    private object ImageCallbacks {
        const val IMAGE_MIME = "image/png"
        val DATA = SDL_ClipboardDataCallback.create { userdata, mimeType, size ->
            if (IMAGE_MIME != memUTF8Safe(mimeType)) {
                memPutAddress(size, 0L)
                return@create NULL
            }
            memPutAddress(size, memGetAddress(userdata))
            userdata + POINTER_SIZE
        }
        val CLEANUP = SDL_ClipboardCleanupCallback.create(MemoryUtil::nmemFree)
    }

    // SDL only allows clipboard calls on its main thread which is the render thread
    private fun <T> onRenderThread(task: Supplier<T>): T {
        val minecraft = Minecraft.getInstance()
        if (minecraft.isSameThread) return task.get()
        // Minecraft drops the tasks still queued when leaving a world, which would never complete this
        return CompletableFuture.supplyAsync(task, minecraft).orTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS).join()
    }

    private companion object {
        const val TIMEOUT_SECONDS = 30L
    }
    //?} else {
    /*override val isAvailable: Boolean
        get() = false

    override val string: String?
        get() = null

    override fun setString(value: String): Boolean = false

    override fun setImage(image: BufferedImage): Boolean = false

    override fun clear(): Boolean = false
    *///?}
}
