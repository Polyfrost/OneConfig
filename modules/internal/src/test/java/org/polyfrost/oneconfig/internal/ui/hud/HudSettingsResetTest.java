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

package org.polyfrost.oneconfig.internal.ui.hud;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.hud.v1.Hud;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;
import org.polyfrost.oneconfig.api.hud.v1.TextHud;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.polyfrost.oneconfig.internal.ui.hud.HudSettingsResetKt.bumpHudUiEpoch;
import static org.polyfrost.oneconfig.internal.ui.hud.HudSettingsResetKt.hudUiEpoch;

class HudSettingsResetTest {
    private final List<Hud> active = HudManager.INSTANCE.getActiveInstances();

    @AfterEach
    void tearDown() {
        active.clear();
    }

    @Test
    void removedHudEpochIsDroppedOnTheNextBump() {
        Hud kept = new TestHud();
        Hud removed = new TestHud();
        active.add(kept);
        active.add(removed);
        bumpHudUiEpoch(removed);
        active.remove(removed);

        bumpHudUiEpoch(kept);

        assertEquals(0, hudUiEpoch(removed));
        assertEquals(1, hudUiEpoch(kept));

        // a panel still showing a removed HUD must keep refreshing on its own resets
        bumpHudUiEpoch(removed);
        bumpHudUiEpoch(removed);
        assertEquals(2, hudUiEpoch(removed));
    }

    static class TestHud extends TextHud {
        TestHud() {
            super("test-epochs", "Test Epochs HUD", Hud.Category.getINFO(), "", "");
        }

        @Override
        public String getText() {
            return "test";
        }
    }
}
