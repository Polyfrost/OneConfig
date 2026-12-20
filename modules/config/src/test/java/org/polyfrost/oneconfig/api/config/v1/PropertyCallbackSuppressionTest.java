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

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PropertyCallbackSuppressionTest {
    @Test
    void unchangedValueSkipsCallbacksOnlyInsideScope() {
        Property<Integer> p = Properties.simple("n", null, null, 0, Integer.class);
        AtomicInteger calls = new AtomicInteger();
        p.addCallback(v -> {
            calls.incrementAndGet();
            return false;
        });

        Property.skipUnchangedCallbacks(() -> p.setReferential(0));
        assertEquals(0, calls.get());

        Property.skipUnchangedCallbacks(() -> p.setReferential(5));
        assertEquals(5, p.get());
        assertEquals(1, calls.get());

        p.setReferential(5);
        assertEquals(2, calls.get());
    }

    @Test
    void dependentDisplayRefreshesInsideScope() {
        Property<Boolean> toggle = Properties.simple("t", null, null, false, Boolean.class);
        Property<Integer> dependent = Properties.simple("d", null, null, 0, Integer.class);
        dependent.addDisplayCondition(toggle, false);
        assertEquals(Property.Display.DISABLED, dependent.getDisplay());

        Property.skipUnchangedCallbacks(() -> toggle.setReferential(true));
        assertEquals(Property.Display.SHOWN, dependent.getDisplay());
    }
}
