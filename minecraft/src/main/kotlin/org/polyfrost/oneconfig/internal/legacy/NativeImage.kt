package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL12

import java.awt.Graphics2D
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt
import java.io.IOException
import java.nio.IntBuffer
import java.nio.file.Path

import javax.imageio.ImageIO

open class NativeImage : AutoCloseable {
    @JvmField val width: Int
    @JvmField val height: Int

    private val image: BufferedImage

    constructor(width: Int, height: Int, useCalloc: Boolean) {
        this.width = width
        this.height = height
        this.image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
    }

    constructor(image: BufferedImage) : this(image.width, image.height, false) {
        val graphics = this.image.createGraphics()
        try {
            graphics.drawImage(image, 0, 0, null)
        } finally {
            graphics.dispose()
        }
    }

    open fun getPixelRGBA(x: Int, y: Int): Int = swapRedBlue(image.getRGB(x, y))

    open fun setPixelRGBA(x: Int, y: Int, color: Int) {
        image.setRGB(x, y, swapRedBlue(color))
    }

    @Throws(IOException::class)
    open fun writeToFile(path: Path) {
        ImageIO.write(image, "png", path.toFile())
    }

    override fun close() {
        image.flush()
    }

    open fun downloadTexture(level: Int, forceOpaque: Boolean) {
        val count = width * height
        val buffer = BufferUtils.createIntBuffer(count)
        val previousAlignment = GL11.glGetInteger(GL11.GL_PACK_ALIGNMENT)

        try {
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1)
            GL11.glGetTexImage(
                    GL11.GL_TEXTURE_2D,
                    level,
                    GL12.GL_BGRA,
                    GL12.GL_UNSIGNED_INT_8_8_8_8_REV,
                    buffer
            )

            val pixels = IntArray(count)
            buffer.get(pixels)

            if (forceOpaque) {
                for (i in pixels.indices) {
                    pixels[i] = pixels[i] or 0xFF000000.toInt()
                }
            }

            image.setRGB(0, 0, width, height, pixels, 0, width)
        } finally {
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, previousAlignment)
        }
    }

    open fun flipY() {
        val pixels = (image.raster.dataBuffer as DataBufferInt).data
        val row = IntArray(width)

        for (y in 0 until height / 2) {
            val opposite = height - 1 - y
            System.arraycopy(pixels, y * width, row, 0, width)
            System.arraycopy(pixels, opposite * width, pixels, y * width, width)
            System.arraycopy(row, 0, pixels, opposite * width, width)
        }
    }

    private companion object {

        private fun swapRedBlue(color: Int): Int = (color and 0xFF00FF00.toInt()) or ((color and 0xFF) shl 16) or ((color ushr 16) and 0xFF)
    }
}
*///?}
