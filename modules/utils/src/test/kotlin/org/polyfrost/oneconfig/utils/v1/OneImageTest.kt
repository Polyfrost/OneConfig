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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Path

class OneImageTest {

    @Test
    fun scalesToAtLeastOnePixel() {
        val scaled = OneImage(2, 2).scale(0.4, 0.4)
        assertEquals(1, scaled.width)
        assertEquals(1, scaled.height)
        assertThrows(IllegalArgumentException::class.java) { OneImage(2, 2).scale(-1.0, 1.0) }
    }

    @Test
    fun flips() {
        assertPixels(quad().flipHorizontal(), TR, TL, BR, BL)
        assertPixels(quad().flipVertical(), BL, BR, TL, TR)
    }

    @Test
    fun rotatesAboutCentre() {
        assertPixels(quad().rotate(90.0), BL, TL, BR, TR)
        assertPixels(quad().rotate(180.0), BR, BL, TR, TL)
    }

    @Test
    fun savesAndLoads(@TempDir dir: Path) {
        val file = dir.resolve("img.png")
        quad().save(file)
        assertPixels(OneImage(file), TL, TR, BL, BR)
    }

    @Test
    fun parsesImgurLink() {
        val link = "https://i.imgur.com/abc123.png"
        assertEquals(link, OneImage.parseImgurLink("{\"data\":{\"id\":\"abc123\",\"link\":\"" + link + "\"},\"success\":true,\"status\":200}"))
        assertEquals(link, OneImage.parseImgurLink("{\n  \"data\": {\n    \"link\": \"" + link + "\"\n  }\n}"))
    }

    @Test
    fun rejectsNonImages() {
        assertThrows(IOException::class.java) { OneImage(ByteArrayInputStream("not an image".toByteArray(StandardCharsets.UTF_8))) }
    }

    private companion object {
        private const val TL = 0xFFFF0000.toInt()
        private const val TR = 0xFF00FF00.toInt()
        private const val BL = 0xFF0000FF.toInt()
        private const val BR = 0xFFFFFFFF.toInt()

        private fun quad(): OneImage {
            val img = OneImage(2, 2)
            img.setColorAtPos(0, 0, TL)
            img.setColorAtPos(1, 0, TR)
            img.setColorAtPos(0, 1, BL)
            img.setColorAtPos(1, 1, BR)
            return img
        }

        private fun assertPixels(img: OneImage, tl: Int, tr: Int, bl: Int, br: Int) {
            assertEquals(2, img.width)
            assertEquals(2, img.height)
            assertEquals(tl, img.getColorAtPos(0, 0))
            assertEquals(tr, img.getColorAtPos(1, 0))
            assertEquals(bl, img.getColorAtPos(0, 1))
            assertEquals(br, img.getColorAtPos(1, 1))
        }
    }
}
