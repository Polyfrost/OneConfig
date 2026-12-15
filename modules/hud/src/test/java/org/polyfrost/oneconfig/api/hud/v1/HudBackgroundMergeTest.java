package org.polyfrost.oneconfig.api.hud.v1;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform;
import org.polyfrost.oneconfig.api.platform.v1.Options;
import org.polyfrost.oneconfig.api.platform.v1.Platform;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudBackgroundMergeTest {
    static class PlainHud extends TextHud {
        PlainHud(String id) { super(id, "Merge Hud", Hud.Category.getINFO(), "", ""); }
        @Override public String getText() { return "hi"; }
    }

    private static Map<String, Float> corners(List<float[]> rects, float... radii) {
        List<HudBackgroundMerge.Loop> loops = HudBackgroundMerge.INSTANCE.outlines(rects, radii);
        assertEquals(1, loops.size());
        HudBackgroundMerge.Loop loop = loops.get(0);
        Map<String, Float> out = new HashMap<>();
        for (int k = 0; k < loop.getRadii().length; k++) {
            out.put((int) loop.getPoints()[k * 2] + "," + (int) loop.getPoints()[k * 2 + 1], loop.getRadii()[k]);
        }
        return out;
    }

    @Test
    void outerCornersKeepTheirOwnRadius() {
        Map<String, Float> corners = corners(
            List.of(new float[]{0, 0, 100, 20}, new float[]{0, 20, 100, 20}),
            4f, 10f
        );
        assertEquals(Map.of("0,0", 4f, "100,0", 4f, "100,40", 10f, "0,40", 10f), corners);
    }

    @Test
    void stepTakesTheSmallerRadius() {
        Map<String, Float> corners = corners(
            List.of(new float[]{0, 0, 100, 20}, new float[]{0, 20, 60, 20}),
            10f, 4f
        );
        assertEquals(
            Map.of("0,0", 10f, "100,0", 10f, "100,20", 10f, "60,20", 4f, "60,40", 4f, "0,40", 4f),
            corners
        );
    }

    @Test
    void steppedStackTracesOneClockwiseLoop() {
        List<HudBackgroundMerge.Loop> loops = HudBackgroundMerge.INSTANCE.outlines(
            List.of(new float[]{100, 100, 60, 20}, new float[]{100, 121, 40, 20}),
            new float[]{0f, 0f}
        );
        assertEquals(1, loops.size());
        // clockwise with y down from the top-left corner, collinear points dropped and the 1px gap snapped shut
        assertArrayEquals(
            new float[]{100, 100, 160, 100, 160, 120.5f, 140, 120.5f, 140, 141, 100, 141},
            fromTopLeft(loops.get(0).getPoints())
        );
    }

    private static float[] fromTopLeft(float[] loop) {
        int start = 0;
        for (int k = 2; k < loop.length; k += 2) {
            if (loop[k] + loop[k + 1] < loop[start] + loop[start + 1]) start = k;
        }
        float[] out = new float[loop.length];
        for (int k = 0; k < loop.length; k++) out[k] = loop[(start + k) % loop.length];
        return out;
    }

    private static PlainHud place(String id, HudAnchor growth, float x, float y, float w, float h) {
        PlainHud hud = new PlainHud(id);
        hud.setHidden(false);
        hud.setRenderedW(w);
        hud.setRenderedH(h);
        hud.setGrowthAnchor(growth);
        hud.setAbsolutePosition(x, y);
        return hud;
    }

    private static int link(List<Hud> huds) {
        List<HudBackgroundMerge.Group> groups = HudBackgroundMerge.INSTANCE.computeGroups(huds, 960f, 540f);
        for (HudBackgroundMerge.Group group : groups) {
            for (HudBackgroundMerge.Link l : group.getLinks()) {
                l.getChild().applyMergeLink$hud(l.getParent(), l.getChildPoint(), l.getParentPoint(), l.getAxis());
            }
        }
        return groups.size();
    }

    private static void screen() {
        ConfigManager.active();
        HudManager.guiScreenWidth = 960f;
        HudManager.guiScreenHeight = 540f;
    }

    @Test
    void stackedParentGrowingDoesNotShiftChild() {
        screen();
        PlainHud top = place("stack-top", HudAnchor.TopLeft, 100f, 100f, 100f, 20f);
        PlainHud bottom = place("stack-bottom", HudAnchor.TopLeft, 120f, 120f, 60f, 20f);
        List<Hud> huds = List.of(top, bottom);
        assertEquals(1, link(huds));
        top.setRenderedW(160f);
        assertEquals(120f, bottom.getX(), 0.01f);
        assertEquals(1, link(huds));
        top.setRenderedW(220f);
        assertEquals(120f, bottom.getX(), 0.01f);
    }

    @Test
    void stackedRightGrowingParentDoesNotShiftFlushChild() {
        screen();
        PlainHud top = place("flush-top", HudAnchor.TopRight, 100f, 100f, 100f, 20f);
        PlainHud bottom = place("flush-bottom", HudAnchor.TopLeft, 100f, 120f, 100f, 20f);
        List<Hud> huds = List.of(top, bottom);
        assertEquals(1, link(huds));
        top.setRenderedW(160f);
        assertEquals(40f, top.getX(), 0.01f);
        assertEquals(100f, bottom.getX(), 0.01f);
    }

    @Test
    void sideBySideGrowingDoesNotShiftNeighbour() {
        screen();
        PlainHud left = place("row-left", HudAnchor.TopLeft, 100f, 100f, 100f, 40f);
        PlainHud right = place("row-right", HudAnchor.TopLeft, 200f, 110f, 80f, 20f);
        List<Hud> huds = List.of(left, right);
        assertEquals(1, link(huds));
        right.setRenderedW(140f);
        assertEquals(100f, left.getX(), 0.01f);
        assertEquals(200f, right.getX(), 0.01f);
        assertEquals(110f, right.getY(), 0.01f);
        assertEquals(1, link(huds));
        left.setRenderedW(130f);
        assertEquals(230f, right.getX(), 0.01f);
        assertEquals(110f, right.getY(), 0.01f);
    }

    @Test
    void flushChildGrowingAgainstItsAnchorStaysMerged() {
        screen();
        PlainHud top = place("edge-top", HudAnchor.TopLeft, 100f, 100f, 100f, 20f);
        PlainHud bottom = place("edge-bottom", HudAnchor.TopRight, 100f, 120f, 50f, 20f);
        List<Hud> huds = List.of(top, bottom);
        assertEquals(1, link(huds));
        bottom.setRenderedW(100f);
        assertEquals(100f, bottom.getX(), 0.01f);
        assertEquals(1, link(huds));
    }

    @Test
    void growthAnchorChangeChangesLayoutKey() {
        screen();
        PlainHud a = place("key-a", HudAnchor.TopLeft, 100f, 100f, 100f, 20f);
        PlainHud b = place("key-b", HudAnchor.TopLeft, 100f, 120f, 100f, 20f);
        List<Hud> huds = List.of(a, b);
        int before = HudBackgroundMerge.INSTANCE.layoutKey(huds);
        b.setGrowthAnchorKeepingPosition(HudAnchor.TopRight);
        assertNotEquals(before, HudBackgroundMerge.INSTANCE.layoutKey(huds));
    }

    @Test
    void scaledHudsStillMerge() {
        ConfigManager.active();
        PlainHud a = new PlainHud("merge-a");
        PlainHud b = new PlainHud("merge-b");
        b.setCustomScale(1.35f);
        assertTrue(HudManager.backgroundStylesMatch(a, b));
    }

    private static float guiScale = 3f;

    private static Field compatField() throws Exception {
        Field f = Platform.class.getDeclaredField("compatibilityPlatform");
        f.setAccessible(true);
        return f;
    }

    private static Object fakeCompat() {
        Options options = () -> guiScale;
        return Proxy.newProxyInstance(CompatibilityPlatform.class.getClassLoader(), new Class<?>[]{CompatibilityPlatform.class}, (proxy, method, args) -> {
            if (method.getName().equals("options")) return options;
            throw new UnsupportedOperationException(method.getName());
        });
    }

    private static PlainHud fixed(String id, float x, float y, float w, float h) {
        PlainHud hud = place(id, HudAnchor.TopLeft, x, y, w, h);
        hud.setUseGuiScale(false);
        hud.setFixedGuiScale(3f);
        return hud;
    }

    private static void rescale(float gui, PlainHud... huds) {
        float old = guiScale;
        guiScale = gui;
        for (PlainHud hud : huds) {
            hud.setRenderedW(hud.getRenderedW() * old / gui);
            hud.setRenderedH(hud.getRenderedH() * old / gui);
        }
    }

    @Test
    void fixedSizeLinkedChildKeepsPixelsAcrossGuiScales() throws Exception {
        Field field = compatField();
        Object saved = field.get(null);
        field.set(null, fakeCompat());
        guiScale = 3f;
        try {
            screen();
            PlainHud top = fixed("fixed-top", 0f, 100f, 60f, 20f);
            PlainHud bottom = fixed("fixed-bottom", 15f, 120f, 30f, 20f);
            assertEquals(1, link(List.of(top, bottom)));
            for (float gui : new float[]{4f, 2f, 1f, 3f}) {
                rescale(gui, top, bottom);
                assertEquals(45f, bottom.getX() * gui, 0.01f, "child x in pixels at gui " + gui);
                assertEquals(360f, bottom.getY() * gui, 0.01f, "child y in pixels at gui " + gui);
                bottom.keepMergedPosition$hud();
            }
            rescale(4f, top, bottom);
            bottom.keepMergedPosition$hud();
            bottom.dropMergeLinks();
            assertEquals(45f, bottom.getX() * 4f, 0.01f, "unlinked child keeps its pixels");
        } finally {
            field.set(null, saved);
            guiScale = 3f;
        }
    }

    @Test
    void linkingClosesSmallGapBetweenFusedHuds() {
        screen();
        PlainHud left = place("seam-left", HudAnchor.TopLeft, 100f, 100f, 50f, 20f);
        PlainHud right = place("seam-right", HudAnchor.TopLeft, 151.5f, 101f, 50f, 20f);
        assertEquals(1, link(List.of(left, right)));
        assertEquals(150f, right.getX(), 0.001f);
        assertEquals(100f, right.getY(), 0.001f);
    }
}
