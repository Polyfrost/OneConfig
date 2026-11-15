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
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.polyfrost.oneconfig.api.hud.v1.Hud;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;
import org.polyfrost.oneconfig.api.hud.v1.TextHud;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.polyfrost.oneconfig.internal.ui.hud.HudSettingsResetKt.bumpHudUiEpoch;
import static org.polyfrost.oneconfig.internal.ui.hud.HudSettingsResetKt.hudOptionsCanReset;
import static org.polyfrost.oneconfig.internal.ui.hud.HudSettingsResetKt.hudUiEpoch;
import static org.polyfrost.oneconfig.internal.ui.hud.HudSettingsResetKt.resetAllHudProperties;
import static org.polyfrost.oneconfig.internal.ui.hud.HudSettingsResetKt.resetHudOptions;

class HudSettingsResetTest {
    private static final List<String> SIZE_LIMITS = List.of("minW", "maxW", "minH", "maxH");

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

    @Test
    void cardResetGivesAFixedByDefaultHudItsNaturalSizeInsteadOfTheDraggedOne() {
        Hud hud = madeHudDraggedTo(new FixedByDefaultHud(), 300f, 200f);

        resetAllHudProperties(hud);

        assertNaturalSize(hud, 300f, 200f);
    }

    @Test
    void resettingOneLimitLeavesTheOtherSizeSettingsAlone() {
        Hud hud = madeHudDraggedTo(new FixedByDefaultHud(), 300f, 200f);

        resetHudOptions(hud, List.of("minW"), false);

        assertTrue(hud.getMinW() > 0f && hud.getMinW() < 300f);
        assertEquals(300f, hud.getMaxW(), 0.001f);
        assertEquals(200f, hud.getMinH(), 0.001f);
        assertEquals(200f, hud.getMaxH(), 0.001f);
    }

    @Test
    void sizeSettingsCanOnlyBeResetWhileTheyDifferFromTheNaturalSize() {
        Hud hud = madeHudDraggedTo(new FixedByDefaultHud(), 300f, 200f);
        assertTrue(hudOptionsCanReset(hud, SIZE_LIMITS, false));

        resetAllHudProperties(hud);

        assertFalse(hudOptionsCanReset(hud, SIZE_LIMITS, false));
    }

    @Test
    void aHudThatIsNotFixedByDefaultResetsToNoLimits() {
        Hud hud = madeHudDraggedTo(new TestHud(), 300f, 200f);

        resetAllHudProperties(hud);

        assertEquals(0f, hud.getMinW(), 0.001f);
        assertEquals(0f, hud.getMaxW(), 0.001f);
        assertEquals(0f, hud.getMinH(), 0.001f);
        assertEquals(0f, hud.getMaxH(), 0.001f);
    }

    private static Hud madeHudDraggedTo(TextHud template, float width, float height) {
        ConfigManager.active();
        ConfigManager.openProfile("");
        Hud hud = template.make(null);
        hud.getRuntime();
        hud.captureStaticSizeDefaults(false);
        hud.resizeWidth(width);
        hud.resizeHeight(height);
        return hud;
    }

    private static void assertNaturalSize(Hud hud, float draggedWidth, float draggedHeight) {
        assertTrue(hud.getMinW() > 0f && hud.getMinW() < draggedWidth);
        assertTrue(hud.getMinH() > 0f && hud.getMinH() < draggedHeight);
        assertEquals(hud.getMinW(), hud.getMaxW(), 0.001f);
        assertEquals(hud.getMinH(), hud.getMaxH(), 0.001f);
    }

    static class FixedByDefaultHud extends TextHud {
        FixedByDefaultHud() {
            super("test-fixed-default", "Test Fixed Default HUD", Hud.Category.getINFO(), "", "");
        }

        @Override
        public boolean getDefaultStaticWidth() {
            return true;
        }

        @Override
        public String getText() {
            return "test";
        }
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
