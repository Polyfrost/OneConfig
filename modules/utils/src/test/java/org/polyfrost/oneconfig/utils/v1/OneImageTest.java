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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class OneImageTest {
    private static final int TL = 0xFFFF0000, TR = 0xFF00FF00, BL = 0xFF0000FF, BR = 0xFFFFFFFF;

    private static OneImage quad() {
        OneImage img = new OneImage(2, 2);
        img.setColorAtPos(0, 0, TL);
        img.setColorAtPos(1, 0, TR);
        img.setColorAtPos(0, 1, BL);
        img.setColorAtPos(1, 1, BR);
        return img;
    }

    private static void assertPixels(OneImage img, int tl, int tr, int bl, int br) {
        assertEquals(2, img.width);
        assertEquals(2, img.height);
        assertEquals(tl, img.getColorAtPos(0, 0));
        assertEquals(tr, img.getColorAtPos(1, 0));
        assertEquals(bl, img.getColorAtPos(0, 1));
        assertEquals(br, img.getColorAtPos(1, 1));
    }

    @Test
    void scalesToAtLeastOnePixel() {
        OneImage scaled = new OneImage(2, 2).scale(0.4, 0.4);
        assertEquals(1, scaled.width);
        assertEquals(1, scaled.height);
        assertThrows(IllegalArgumentException.class, () -> new OneImage(2, 2).scale(-1, 1));
    }

    @Test
    void flips() {
        assertPixels(quad().flipHorizontal(), TR, TL, BR, BL);
        assertPixels(quad().flipVertical(), BL, BR, TL, TR);
    }

    @Test
    void rotatesAboutCentre() {
        assertPixels(quad().rotate(90), BL, TL, BR, TR);
        assertPixels(quad().rotate(180), BR, BL, TR, TL);
    }

    @Test
    void savesAndLoads(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("img.png");
        quad().save(file);
        assertPixels(new OneImage(file), TL, TR, BL, BR);
    }

    @Test
    void parsesImgurLink() {
        String link = "https://i.imgur.com/abc123.png";
        assertEquals(link, OneImage.parseImgurLink("{\"data\":{\"id\":\"abc123\",\"link\":\"" + link + "\"},\"success\":true,\"status\":200}"));
        assertEquals(link, OneImage.parseImgurLink("{\n  \"data\": {\n    \"link\": \"" + link + "\"\n  }\n}"));
    }

    @Test
    void rejectsNonImages() {
        assertThrows(IOException.class, () -> new OneImage(new ByteArrayInputStream("not an image".getBytes(StandardCharsets.UTF_8))));
    }
}
