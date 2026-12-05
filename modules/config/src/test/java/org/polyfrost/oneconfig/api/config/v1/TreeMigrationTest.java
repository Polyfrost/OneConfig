/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2024 Polyfrost.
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** A config with renamed options must still load every saved value into its field-backed properties */
public class TreeMigrationTest {

    static class Bean {
        public int speed = 1;
        public int renamed = 2;
    }

    static class NestedBean {
        public int inner = 3;
    }

    private final Bean bean = new Bean();
    private final NestedBean nestedBean = new NestedBean();
    private final Tree code = codeTree();

    private Tree codeTree() {
        try {
            Tree nested = Tree.tree("nested");
            nested.put(Properties.field(null, null, NestedBean.class.getDeclaredField("inner"), nestedBean));
            nested.addMetadata("migrationMap", new HashMap<>(Map.of("oldInner", "inner")));
            Tree t = Tree.tree("t");
            t.put(Properties.field(null, null, Bean.class.getDeclaredField("speed"), bean));
            t.put(Properties.field(null, null, Bean.class.getDeclaredField("renamed"), bean));
            t.put(nested);
            t.addMetadata("migrationMap", new HashMap<>(Map.of("oldName", "renamed")));
            return t;
        } catch (NoSuchFieldException e) {
            throw new AssertionError(e);
        }
    }

    private static Tree stored(String renamedKey, String innerKey) {
        Tree nested = Tree.tree("nested");
        nested.put(Properties.simple(innerKey, null, null, 30, Integer.class));
        Tree t = Tree.tree("t");
        t.put(Properties.simple("speed", null, null, 10, Integer.class));
        t.put(Properties.simple(renamedKey, null, null, 20, Integer.class));
        t.put(nested);
        return t;
    }

    private void assertLoaded(Tree stored) {
        Property<?> speed = code.getProp("speed");
        Property<?> renamed = code.getProp("renamed");
        Property<?> inner = code.getProp("nested", "inner");

        assertEquals(List.of(), Tree.collectFailures(() -> code.overwrite(stored, true)));

        assertEquals(10, bean.speed);
        assertEquals(20, bean.renamed);
        assertEquals(30, nestedBean.inner);
        assertSame(speed, code.getProp("speed"));
        assertSame(renamed, code.getProp("renamed"));
        assertSame(inner, code.getProp("nested", "inner"));
    }

    @Test
    void valuesSavedUnderCurrentNamesLoad() {
        assertLoaded(stored("renamed", "inner"));
    }

    @Test
    void valuesSavedUnderPreviousNamesMigrate() {
        assertLoaded(stored("oldName", "oldInner"));
        assertNull(code.get("oldName"));
        assertNull(code.get("nested", "oldInner"));
    }
}
