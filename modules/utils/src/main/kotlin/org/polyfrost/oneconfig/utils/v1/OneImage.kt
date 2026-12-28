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
import org.jetbrains.annotations.ApiStatus
import java.awt.Color
import java.awt.Graphics2D
import java.awt.Paint
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.image.AffineTransformOp
import java.awt.image.BufferedImage
import java.io.BufferedOutputStream
import java.io.BufferedWriter
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64
import javax.imageio.ImageIO

/**
 * An Image wrapper class that is used by the OneConfig system
 */
// public API that mods already use, so it keeps its shape
@Suppress("unused")
@ApiStatus.Experimental
public class OneImage {
    @JvmField public val width: Int
    @JvmField public val height: Int
    @JvmField public val image: BufferedImage
    private var graphics: Graphics2D? = null

    /**
     * Create a new OneImage from the BufferedImage
     */
    public constructor(image: BufferedImage) {
        this.image = image
        width = image.width
        height = image.height
    }

    /**
     * Create a new OneImage from the file
     *
     * @param is InputStream to the image file
     */
    @Throws(IOException::class)
    public constructor(`is`: InputStream) : this(read(`is`))

    /**
     * Create a new OneImage from the file
     *
     * @param path path to the image file
     */
    @Throws(IOException::class)
    public constructor(path: Path) : this(read(path))

    /**
     * Create a new blank image with the specified width and height
     */
    public constructor(width: Int, height: Int) : this(BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB))

    /**
     * Returns the graphics object associated with the image.
     */
    public val g2D: Graphics2D
        get() = graphics ?: image.createGraphics().also {
            graphics = it
            it.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        }

    /**
     * Dispose of the graphics object
     */
    public fun dispose() {
        graphics?.dispose()
        graphics = null
    }

    /**
     * Copy and crop the image to the specified width and height
     *
     * @param startX The x coordinate of the top-left corner of the crop
     * @param startY The y coordinate of the top-left corner of the crop
     * @param width  The width of the crop
     * @param height The height of the crop
     */
    public fun crop(startX: Int, startY: Int, width: Int, height: Int): OneImage = OneImage(image.getSubimage(startX, startY, width, height))

    /**
     * Get the color of a pixel in the image
     */
    public fun getColorAtPos(x: Int, y: Int): Int = image.getRGB(x, y)

    /**
     * Set the color of a pixel in the image
     */
    public fun setColorAtPos(x: Int, y: Int, argb: Int) {
        image.setRGB(x, y, argb)
    }

    /**
     * Attempt to save the image to the specified file
     */
    @Throws(IOException::class)
    public fun save(path: Path) {
        BufferedOutputStream(Files.newOutputStream(path)).use { os ->
            ImageIO.write(image, "png", os)
        }
    }

    /**
     * Attempt to upload the image to Imgur
     *
     * Returns the URL that the server replied with or null if it failed for any reason
     */
    public fun uploadToImgur(): String? {
        try {
            // thanks stack overflow for the help with this
            val url = URI.create("https://api.imgur.com/3/image").toURL()
            val con = url.openConnection() as HttpURLConnection
            con.doInput = true
            con.doOutput = true
            con.requestMethod = "POST"
            con.setRequestProperty("User-Agent", NetworkUtils.DEF_AGENT)
            con.setRequestProperty("Authorization", "Client-ID " + "6cfc432a9954f4d")
            con.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            con.connect()
            val byteOut = ByteArrayOutputStream()
            ImageIO.write(image, "png", byteOut)
            val encoded = URLEncoder.encode("image", StandardCharsets.UTF_8) + "=" + URLEncoder.encode(Base64.getEncoder().encodeToString(byteOut.toByteArray()), StandardCharsets.UTF_8)
            BufferedWriter(OutputStreamWriter(con.outputStream, StandardCharsets.UTF_8)).use { writer ->
                writer.write(encoded)
            }
            if (con.responseCode != 200) {
                LOGGER.error("Error uploading image to Imgur: {}", con.responseCode)
                return null
            }

            con.inputStream.use { `is` ->
                return parseImgurLink(String(`is`.readAllBytes(), StandardCharsets.UTF_8))
            }
        } catch (e: Exception) {
            LOGGER.error("Error uploading image to Imgur!", e)
            return null
        }
    }

    /**
     * Copy the image to the system clipboard and delete the graphics object
     */
    public fun copyToClipboard() {
        ClipboardHelper.setImage(this.image)
        dispose()
    }

    public fun setBrightness(brightness: Float) {
        maskColor(Color(0f, 0f, 0f, brightness))
    }

    public fun maskColor(color: Color) {
        val g2d = g2D
        g2d.color = color
        g2d.fillRect(0, 0, width, height)
        dispose()
    }

    public fun maskPaint(paint: Paint) {
        val g2d = g2D
        g2d.paint = paint
        g2d.fillRect(0, 0, width, height)
        dispose()
    }

    /**
     * Return a new OneImage with the image scaled by the given factor
     *
     * A factor of `1.0` means no change. The result is at least 1 pixel in each dimension
     *
     * @throws IllegalArgumentException if either factor is not positive
     */
    public fun scale(sx: Double, sy: Double): OneImage {
        require(sx > 0 && sy > 0) { "Scale factors must be positive: " + sx + ", " + sy }
        return transform(Math.max(1, (width * sx).toInt()), Math.max(1, (height * sy).toInt()), AffineTransform.getScaleInstance(sx, sy))
    }

    /**
     * Return a copy of this OneImage with the image scaled to the specified width and height
     */
    public fun scaleToSize(width: Int, height: Int): OneImage = scale(width / this.width.toDouble(), height / this.height.toDouble())

    /**
     * Return a copy of this OneImage with the image rotated clockwise about its centre by the specified number of degrees
     *
     * The copy keeps the original dimensions, so anything rotated outside of them is cut off
     */
    public fun rotate(degrees: Double): OneImage = transform(width, height, AffineTransform.getRotateInstance(Math.toRadians(degrees), width / 2.0, height / 2.0))

    /**
     * Return a copy of this OneImage flipped horizontally
     */
    public fun flipHorizontal(): OneImage = transform(width, height, AffineTransform(-1f, 0f, 0f, 1f, width.toFloat(), 0f))

    /**
     * Return a copy of this OneImage flipped vertically
     */
    public fun flipVertical(): OneImage = transform(width, height, AffineTransform(1f, 0f, 0f, -1f, 0f, height.toFloat()))

    private fun transform(outWidth: Int, outHeight: Int, transform: AffineTransform): OneImage {
        val out = OneImage(outWidth, outHeight)
        out.g2D.drawImage(image, AffineTransformOp(transform, AffineTransformOp.TYPE_BILINEAR), 0, 0)
        out.dispose()
        return out
    }

    public companion object {
        private val LOGGER = LogManager.getLogger("OneConfig/Images")

        @Throws(IOException::class)
        private fun read(path: Path): BufferedImage {
            return Files.newInputStream(path).use { read(it) }
        }

        @Throws(IOException::class)
        private fun read(`is`: InputStream): BufferedImage {
            return ImageIO.read(`is`) ?: throw IOException("Unsupported image format")
        }

        @JvmStatic
        internal fun parseImgurLink(response: String): String = JsonUtils.parse(response).asJsonObject.getAsJsonObject("data").get("link").asString
    }
}
