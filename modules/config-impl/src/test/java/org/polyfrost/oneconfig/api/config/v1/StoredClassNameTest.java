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

package org.polyfrost.oneconfig.api.config.v1;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer;

import java.awt.Dimension;
import java.awt.geom.Point2D;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A config file must not be able to pick an arbitrary class to load, initialize and instantiate
 */
public class StoredClassNameTest {
    static boolean canaryInitialized;
    static boolean canaryConstructed;

    static class Canary {
        static {
            canaryInitialized = true;
        }

        Canary() {
            canaryConstructed = true;
        }
    }

    static class Holder {
        public Dimension size = new Dimension(1, 2);
        public Point2D point = new Point2D.Float(3, 4);
        public boolean flag = false;
    }

    @SuppressWarnings("unchecked")
    private static FileBackend backend(Path dir) {
        return new FileBackend(dir, (FileSerializer<String>[]) NightConfigSerializer.ALL);
    }

    private static Tree codeTree(Holder h) throws Exception {
        Tree t = Tree.tree("classes.json");
        for (String name : new String[]{"size", "point", "flag"}) {
            t.put(Properties.field(name, null, Holder.class.getDeclaredField(name), h));
        }
        return t;
    }

    @Test
    void objectsRoundTripWithTheirStoredSubtype() throws Exception {
        Path dir = Files.createTempDirectory("oc-classes");
        Holder saved = new Holder();
        saved.size = new Dimension(10, 20);
        saved.point = new Point2D.Double(5.5, 6.5);
        saved.flag = true;
        Files.write(dir.resolve("classes.json"), NightConfigSerializer.JSON.serialize(codeTree(saved)).getBytes(StandardCharsets.UTF_8));

        Holder loaded = new Holder();
        backend(dir).register(codeTree(loaded));

        assertEquals(new Dimension(10, 20), loaded.size);
        assertInstanceOf(Point2D.Double.class, loaded.point);
        assertEquals(new Point2D.Double(5.5, 6.5), loaded.point);
        assertTrue(loaded.flag);
    }

    @Test
    void unrelatedOrMissingStoredClassOnlyResetsItsOption() throws Exception {
        Path dir = Files.createTempDirectory("oc-classes");
        String json = "{ \"size\": { \"class\": \"" + Canary.class.getName() + "\" },"
                + " \"point\": { \"class\": \"does.not.Exist\" }, \"flag\": true }";
        Files.write(dir.resolve("classes.json"), json.getBytes(StandardCharsets.UTF_8));

        Holder h = new Holder();
        Dimension defaultSize = h.size;
        Tree.beginFailureCollection();
        assertDoesNotThrow(() -> backend(dir).register(codeTree(h)));
        List<String> failures = Tree.endFailureCollection();

        assertFalse(canaryInitialized, "the stored class must not be initialized");
        assertFalse(canaryConstructed, "the stored class must not be instantiated");
        assertEquals(Set.of("size", "point"), new HashSet<>(failures));
        assertSame(defaultSize, h.size);
        assertEquals(new Dimension(1, 2), h.size);
        assertTrue(h.flag, "the valid sibling option must still load from disk");
    }
}
