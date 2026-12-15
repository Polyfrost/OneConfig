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

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Migrating with Config.loadFrom must load every option once, even when IDs repeat in different accordions */
public class TreeLoadFromTest {

    private static Tree tree(int value) {
        Tree t = Tree.tree("t");
        for (String id : new String[]{"a", "b"}) {
            t.put(Tree.tree(id).put(
                    Properties.simple("enabled", null, null, value, Integer.class),
                    Tree.tree("sub").put(Properties.simple("x", null, null, value, Integer.class))
            ));
        }
        return t;
    }

    // same arguments as Config.loadFrom
    private static void loadFrom(Tree into, Tree from) {
        into.overwrite(from, false, true, into);
    }

    @Test
    void equalIdsInDifferentTreesAllLoad() {
        Tree into = tree(1);
        loadFrom(into, tree(2));

        for (String id : new String[]{"a", "b"}) {
            assertEquals(2, into.getProp(id, "enabled").get());
            assertEquals(2, into.getProp(id, "sub", "x").get());
        }
    }

    @Test
    void loadedValuesAreNotLoadedAgain() {
        Tree into = tree(1);
        loadFrom(into, tree(2));
        into.getProp("b", "enabled").setAs(3);
        into.getProp("b", "sub", "x").setAs(3);
        loadFrom(into, tree(2));

        assertEquals(3, into.getProp("b", "enabled").get());
        assertEquals(3, into.getProp("b", "sub", "x").get());
    }
}
