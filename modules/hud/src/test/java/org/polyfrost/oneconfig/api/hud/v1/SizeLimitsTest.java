package org.polyfrost.oneconfig.api.hud.v1;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SizeLimitsTest {
    private static SizeLimits limits(float min, float max) {
        return new SizeLimits(min, max, false);
    }

    private static void assertLimits(float min, float max, SizeLimits actual) {
        assertEquals(min, actual.getMin(), 0.001f);
        assertEquals(max, actual.getMax(), 0.001f);
    }

    @Test
    void aFixedAxisMovesAsAWhole() {
        assertLimits(90f, 90f, limits(60f, 60f).draggedTo(90f, () -> 60f));
    }

    @Test
    void anUnlimitedAxisBecomesFixed() {
        assertLimits(70f, 70f, limits(0f, 0f).draggedTo(70f, () -> 50f));
    }

    @Test
    void draggingAMaximumBelowTheMinimumRaisesTheMinimum() {
        assertLimits(40f, 40f, limits(60f, 100f).draggedTo(40f, () -> 80f));
    }

    @Test
    void draggingAMaximumAboveTheMinimumLeavesTheMinimum() {
        assertLimits(60f, 70f, limits(60f, 100f).draggedTo(70f, () -> 80f));
    }

    @Test
    void growingABoxBelowItsMaximumRaisesTheMinimum() {
        assertLimits(90f, 90f, limits(20f, 100f).draggedTo(90f, () -> 50f));
    }

    @Test
    void growingABoxThatIsAlreadyAtItsMaximumLeavesTheMinimum() {
        assertLimits(20f, 150f, limits(20f, 100f).draggedTo(150f, () -> 99.8f));
    }

    @Test
    void shrinkingABoxAboveItsMinimumCapsTheAxis() {
        assertLimits(60f, 60f, limits(40f, 0f).draggedTo(60f, () -> 90f));
    }

    @Test
    void growingABoxAboveItsMinimumLeavesTheAxisUncapped() {
        assertLimits(120f, 0f, limits(40f, 0f).draggedTo(120f, () -> 90f));
    }

    @Test
    void shrinkingABoxThatIsAtItsMinimumLeavesTheAxisUncapped() {
        assertLimits(30f, 0f, limits(40f, 0f).draggedTo(30f, () -> 40.3f));
    }
}
