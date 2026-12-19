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
import org.polyfrost.compose.render.PolyColor;
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression test for issue #706 where an incompatible value stored where a {@link PolyColor}
 * is expected used to crash the whole config load
 */
// the stored value must not be a number or string: those get coerced by PolyColorAdapter once
// ConfigManager has registered it, which depends on test class execution order
public class CorruptOptionLoadTest {

    static class Holder {
        public PolyColor col = PolyColor.Companion.rgba(255, 0, 100, 255);
        public boolean flag = false;
    }

    // every NightConfig serializer writes strings
    @SuppressWarnings("unchecked")
    private static FileBackend backend(Path dir) {
        return new FileBackend(dir, (FileSerializer<String>[]) NightConfigSerializer.ALL);
    }

    private static Tree codeTree(Holder h) throws Exception {
        Tree t = Tree.tree("706test.json");
        t.put(Properties.field("col", null, Holder.class.getDeclaredField("col"), h));
        t.put(Properties.field("flag", null, Holder.class.getDeclaredField("flag"), h));
        return t;
    }

    @Test
    void barePreFixLoadCrashes() throws Exception {
        Path dir = Files.createTempDirectory("oc706-crash");
        Files.write(dir.resolve("706test.json"),
                "{ \"col\": true, \"flag\": true }".getBytes(StandardCharsets.UTF_8));

        Holder h = new Holder();
        Tree code = codeTree(h);
        // with no failure collection active the incompatible value propagates and aborts the load
        assertThrows(RuntimeException.class, () -> backend(dir).register(code));
    }

    @Test
    void withCollectionOnlyTheColorResets() throws Exception {
        Path dir = Files.createTempDirectory("oc706-fix");
        Files.write(dir.resolve("706test.json"),
                "{ \"col\": true, \"flag\": true }".getBytes(StandardCharsets.UTF_8));

        Holder h = new Holder();
        PolyColor defaultColor = h.col;
        Tree code = codeTree(h);

        Tree.beginFailureCollection();
        assertDoesNotThrow(() -> backend(dir).register(code));
        List<String> failures = Tree.endFailureCollection();

        assertEquals(List.of("col"), failures);
        assertSame(defaultColor, h.col, "color must be left untouched at its default");
        assertEquals(0xFFFF0064, h.col.getRawArgb());
        assertTrue(h.flag, "the valid sibling option must still load from disk");
    }

    @Test
    void savingResetsAStoredValueThatIsNotAScalar() throws Exception {
        for (String stored : List.of("{ \"on\": true }", "[{ \"on\": true }]")) {
            Path dir = Files.createTempDirectory("oc706-reset");
            Files.write(dir.resolve("706test.json"), ("{ \"flag\": " + stored + " }").getBytes(StandardCharsets.UTF_8));

            Holder h = new Holder();
            Tree code = codeTree(h);
            FileBackend backend = backend(dir);

            Tree.beginFailureCollection();
            backend.register(code);
            assertEquals(List.of("flag"), Tree.endFailureCollection());
            assertNull(code.getProp("flag").getUnappliedStoredValue(), stored);

            assertDoesNotThrow(() -> backend.save(code), stored);
            assertEquals(false, backend.load("706test.json").getProp("flag").get(), stored);
        }
    }

    enum Mode { A, B }

    static class ModeHolder {
        public Mode mode = Mode.A;
    }

    @Test
    void savingKeepsAnUnknownEnumValueUntilItIsChanged() throws Exception {
        Path dir = Files.createTempDirectory("oc706-enum");
        Files.write(dir.resolve("706enum.json"), "{ \"mode\": \"FUTURE\" }".getBytes(StandardCharsets.UTF_8));

        ModeHolder h = new ModeHolder();
        Tree code = Tree.tree("706enum.json");
        code.put(Properties.field("mode", null, ModeHolder.class.getDeclaredField("mode"), h));
        // the option's value type is only known at runtime
        @SuppressWarnings("unchecked")
        Property<Mode> mode = (Property<Mode>) code.getProp("mode");
        AtomicBoolean cancel = new AtomicBoolean(true);
        mode.addCallback(v -> cancel.get());
        FileBackend backend = backend(dir);

        Tree.beginFailureCollection();
        backend.register(code);
        assertTrue(Tree.endFailureCollection().isEmpty(), "a kept value is not a reset");
        assertEquals(Mode.A, h.mode);

        backend.save(code);
        assertEquals("FUTURE", String.valueOf(backend.load("706enum.json").getProp("mode").get()));

        assertTrue(mode.set(Mode.B));
        assertEquals(Mode.A, h.mode);
        backend.save(code);
        assertEquals("FUTURE", String.valueOf(backend.load("706enum.json").getProp("mode").get()), "a cancelled set must keep the stored value");

        cancel.set(false);
        assertFalse(mode.set(Mode.B));
        backend.save(code);
        assertEquals("B", String.valueOf(backend.load("706enum.json").getProp("mode").get()));
    }
}
