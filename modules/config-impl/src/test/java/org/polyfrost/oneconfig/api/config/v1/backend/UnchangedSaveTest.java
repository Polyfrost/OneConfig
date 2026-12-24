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
 *   OneConfig is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License. If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnchangedSaveTest {
    private static final FileTime OLD = FileTime.fromMillis(1_000_000_000_000L);

    @TempDir
    Path tempDir;

    @Test
    void onlyChangedContentIsRewritten() throws Exception {
        FileBackend backend = new FileBackend(tempDir, NightConfigSerializer.JSON);
        Tree tree = Tree.tree("same.json");
        Property<Boolean> flag = Properties.simple("flag", null, null, false);
        tree.put(flag);
        backend.register(tree);
        Path file = tempDir.resolve("same.json");

        Files.setLastModifiedTime(file, OLD);
        assertTrue(backend.save(tree));
        assertEquals(OLD, Files.getLastModifiedTime(file), "an unchanged config must not be rewritten");

        flag.set(true);
        assertTrue(backend.save(tree));
        assertNotEquals(OLD, Files.getLastModifiedTime(file), "a changed config must be written");
        assertTrue(Files.readString(file).contains("true"));
    }

    @Test
    void zeroedFileOfTheSameSizeIsRewritten() throws Exception {
        FileBackend backend = new FileBackend(tempDir, NightConfigSerializer.JSON);
        Tree tree = Tree.tree("zeroed.json");
        tree.put(Properties.simple("flag", null, null, false));
        backend.register(tree);
        Path file = tempDir.resolve("zeroed.json");
        String saved = Files.readString(file);

        Files.write(file, new byte[(int) Files.size(file)]);
        assertTrue(backend.save(tree));
        assertEquals(saved, Files.readString(file));
    }
}
