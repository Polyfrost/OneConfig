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

package org.polyfrost.oneconfig.utils.v1;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.ApiStatus;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

/**
 * An Image wrapper class that is used by the OneConfig system
 */
// public API that mods already use, so it keeps its shape
@SuppressWarnings("unused")
@ApiStatus.Experimental
public final class OneImage {
    private static final Logger LOGGER = LogManager.getLogger("OneConfig/Images");
    public final int width, height;
    public final BufferedImage image;
    private Graphics2D graphics = null;

    /**
     * Create a new OneImage from the BufferedImage
     */
    public OneImage(BufferedImage image) {
        this.image = image;
        width = image.getWidth();
        height = image.getHeight();
    }

    /**
     * Create a new OneImage from the file
     *
     * @param is InputStream to the image file
     */
    public OneImage(InputStream is) throws IOException {
        this(read(is));
    }

    /**
     * Create a new OneImage from the file
     *
     * @param path path to the image file
     */
    public OneImage(Path path) throws IOException {
        this(read(path));
    }

    /**
     * Create a new blank image with the specified width and height
     */
    public OneImage(int width, int height) {
        this(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB));
    }

    private static BufferedImage read(Path path) throws IOException {
        try (InputStream is = Files.newInputStream(path)) {
            return read(is);
        }
    }

    private static BufferedImage read(InputStream is) throws IOException {
        BufferedImage image = ImageIO.read(is);
        if (image == null) throw new IOException("Unsupported image format");
        return image;
    }

    /**
     * Returns the graphics object associated with the image.
     */
    public Graphics2D getG2D() {
        if (graphics == null) {
            graphics = image.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        }
        return graphics;
    }

    /**
     * Dispose of the graphics object
     */
    public void dispose() {
        if (graphics != null) {
            graphics.dispose();
            graphics = null;
        }
    }

    /**
     * Copy and crop the image to the specified width and height
     *
     * @param startX The x coordinate of the top-left corner of the crop
     * @param startY The y coordinate of the top-left corner of the crop
     * @param width  The width of the crop
     * @param height The height of the crop
     */
    public OneImage crop(int startX, int startY, int width, int height) {
        return new OneImage(image.getSubimage(startX, startY, width, height));
    }

    /**
     * Get the color of a pixel in the image
     */
    public int getColorAtPos(int x, int y) {
        return image.getRGB(x, y);
    }

    /**
     * Set the color of a pixel in the image
     */
    public void setColorAtPos(int x, int y, int argb) {
        image.setRGB(x, y, argb);
    }

    /**
     * Attempt to save the image to the specified file
     */
    public void save(Path path) throws IOException {
        try (OutputStream os = new BufferedOutputStream(Files.newOutputStream(path))) {
            ImageIO.write(image, "png", os);
        }
    }

    /**
     * Attempt to upload the image to Imgur
     * <p>
     * Returns the URL that the server replied with or null if it failed for any reason
     */
    public String uploadToImgur() {
        try {
            // thanks stack overflow for the help with this
            URL url = URI.create("https://api.imgur.com/3/image").toURL();
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setDoInput(true);
            con.setDoOutput(true);
            con.setRequestMethod("POST");
            con.setRequestProperty("User-Agent", NetworkUtils.DEF_AGENT);
            con.setRequestProperty("Authorization", "Client-ID " + "6cfc432a9954f4d");
            con.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            con.connect();
            ByteArrayOutputStream byteOut = new ByteArrayOutputStream();
            ImageIO.write(image, "png", byteOut);
            String encoded = URLEncoder.encode("image", StandardCharsets.UTF_8) + "=" + URLEncoder.encode(Base64.getEncoder().encodeToString(byteOut.toByteArray()), StandardCharsets.UTF_8);
            try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(con.getOutputStream(), StandardCharsets.UTF_8))) {
                writer.write(encoded);
            }
            if (con.getResponseCode() != 200) {
                LOGGER.error("Error uploading image to Imgur: {}", con.getResponseCode());
                return null;
            }

            try (InputStream is = con.getInputStream()) {
                return parseImgurLink(new String(is.readAllBytes(), StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            LOGGER.error("Error uploading image to Imgur!", e);
            return null;
        }
    }

    static String parseImgurLink(String response) {
        return JsonUtils.parse(response).getAsJsonObject().getAsJsonObject("data").get("link").getAsString();
    }

    /**
     * Copy the image to the system clipboard and delete the graphics object
     */
    public void copyToClipboard() {
        ClipboardHelper.setImage(this.image);
        dispose();
    }

    public void setBrightness(float brightness) {
        maskColor(new Color(0f, 0f, 0f, brightness));
    }

    public void maskColor(Color color) {
        Graphics2D g2d = getG2D();
        g2d.setColor(color);
        g2d.fillRect(0, 0, width, height);
        dispose();
    }

    public void maskPaint(Paint paint) {
        Graphics2D g2d = getG2D();
        g2d.setPaint(paint);
        g2d.fillRect(0, 0, width, height);
        dispose();
    }

    /**
     * Return a new OneImage with the image scaled by the given factor
     * <p>
     * A factor of {@code 1.0} means no change. The result is at least 1 pixel in each dimension
     *
     * @throws IllegalArgumentException if either factor is not positive
     */
    public OneImage scale(double sx, double sy) {
        if (!(sx > 0 && sy > 0)) throw new IllegalArgumentException("Scale factors must be positive: " + sx + ", " + sy);
        return transform(Math.max(1, (int) (width * sx)), Math.max(1, (int) (height * sy)), AffineTransform.getScaleInstance(sx, sy));
    }

    /**
     * Return a copy of this OneImage with the image scaled to the specified width and height
     */
    public OneImage scaleToSize(int width, int height) {
        return scale(width / (double) this.width, height / (double) this.height);
    }

    /**
     * Return a copy of this OneImage with the image rotated clockwise about its centre by the specified number of degrees
     * <p>
     * The copy keeps the original dimensions, so anything rotated outside of them is cut off
     */
    public OneImage rotate(double degrees) {
        return transform(width, height, AffineTransform.getRotateInstance(Math.toRadians(degrees), width / 2.0, height / 2.0));
    }

    /**
     * Return a copy of this OneImage flipped horizontally
     */
    public OneImage flipHorizontal() {
        return transform(width, height, new AffineTransform(-1, 0, 0, 1, width, 0));
    }

    /**
     * Return a copy of this OneImage flipped vertically
     */
    public OneImage flipVertical() {
        return transform(width, height, new AffineTransform(1, 0, 0, -1, 0, height));
    }

    private OneImage transform(int outWidth, int outHeight, AffineTransform transform) {
        OneImage out = new OneImage(outWidth, outHeight);
        out.getG2D().drawImage(image, new AffineTransformOp(transform, AffineTransformOp.TYPE_BILINEAR), 0, 0);
        out.dispose();
        return out;
    }
}
