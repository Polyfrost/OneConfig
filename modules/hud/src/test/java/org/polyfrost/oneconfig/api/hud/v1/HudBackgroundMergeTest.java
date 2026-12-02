package org.polyfrost.oneconfig.api.hud.v1;

import androidx.compose.runtime.MutableState;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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

    private static PlainHud made(String id, float x, float y, float w, float h) {
        PlainHud hud = (PlainHud) new PlainHud(id).make(null);
        HudManager.addInstance(hud);
        hud.setHidden(false);
        hud.setRenderedW(w);
        hud.setRenderedH(h);
        hud.setGrowthAnchor(HudAnchor.TopLeft);
        hud.setAbsolutePosition(x, y);
        return hud;
    }

    private static void relink(List<Hud> huds) {
        link(huds);
        for (Hud hud : huds) hud.keepMergedPosition$hud();
    }

    @SuppressWarnings("unchecked")
    private static void forgetLinks(Hud hud) throws ReflectiveOperationException {
        for (String name : new String[]{"_mergeLinkX", "_mergeLinkY"}) {
            Field f = Hud.class.getDeclaredField(name);
            f.setAccessible(true);
            ((MutableState<Object>) f.get(hud)).setValue(null);
        }
    }

    @Test
    void savedLinkKeepsRowFlushWhenReloadedAtAnotherWidth() throws ReflectiveOperationException {
        screen();
        PlainHud cps = made("reload-cps", 200f, 100f, 80f, 20f);
        PlainHud fps = made("reload-fps", 120f, 100f, 80f, 20f);
        try {
            List<Hud> huds = List.of(cps, fps);
            relink(huds);
            fps.setRenderedW(68f);
            relink(huds);
            assertEquals(132f, fps.getX(), 0.01f);
            assertTrue(fps.getSavedMergeLinkX$hud().startsWith(cps.getTree().getID()));

            forgetLinks(cps);
            forgetLinks(fps);
            fps.setRenderedW(80f);
            invoke("restoreMergeLinks", huds);
            assertEquals(120f, fps.getX(), 0.01f);
            assertEquals(1, link(huds));
            assertEquals(120f, fps.getX(), 0.01f);
        } finally {
            HudManager.INSTANCE.removeHud(cps, true);
            HudManager.INSTANCE.removeHud(fps, true);
        }
    }

    @Test
    void movingAnUnlinkedHudForgetsItsSavedLink() {
        screen();
        PlainHud left = made("forget-left", 100f, 100f, 80f, 20f);
        PlainHud right = made("forget-right", 180f, 100f, 80f, 20f);
        try {
            List<Hud> huds = List.of(left, right);
            relink(huds);
            assertTrue(!right.getSavedMergeLinkX$hud().isEmpty());
            HudManager.INSTANCE.removeHud(left, false);
            assertTrue(!right.getSavedMergeLinkX$hud().isEmpty());
            right.setAbsolutePosition(400f, 300f);
            assertEquals("", right.getSavedMergeLinkX$hud());
        } finally {
            HudManager.INSTANCE.removeHud(left, true);
            HudManager.INSTANCE.removeHud(right, true);
        }
    }

    @Test
    void excludingAParentForgetsPendingSavedLinks() throws ReflectiveOperationException {
        screen();
        PlainHud left = made("exclude-left", 100f, 100f, 80f, 20f);
        PlainHud right = made("exclude-right", 180f, 100f, 80f, 20f);
        try {
            relink(List.of(left, right));
            forgetLinks(right);
            assertTrue(!right.getSavedMergeLinkX$hud().isEmpty());
            HudManager.setMergeExclusions(List.of(left));
            assertEquals("", right.getSavedMergeLinkX$hud());
        } finally {
            HudManager.setMergeExclusions(List.of());
            HudManager.INSTANCE.removeHud(left, true);
            HudManager.INSTANCE.removeHud(right, true);
        }
    }

    @Test
    void restoredLinkStaysFlushWhenReloadedInReverseOrder() throws ReflectiveOperationException {
        screen();
        PlainHud cps = made("reverse-cps", 200f, 100f, 80f, 20f);
        PlainHud fps = made("reverse-fps", 120f, 100f, 80f, 20f);
        try {
            relink(List.of(cps, fps));
            fps.setRenderedW(68f);
            relink(List.of(cps, fps));
            assertEquals(132f, fps.getX(), 0.01f);

            forgetLinks(cps);
            forgetLinks(fps);
            fps.setRenderedW(80f);
            List<Hud> reversed = List.of(fps, cps);
            Method restore = HudManager.class.getDeclaredMethod("restoreMergeLinks", List.class);
            restore.setAccessible(true);
            restore.invoke(HudManager.INSTANCE, reversed);
            assertEquals(120f, fps.getX(), 0.01f);
            Method release = HudManager.class.getDeclaredMethod("releaseStaleMergeLinks", List.class);
            release.setAccessible(true);
            release.invoke(HudManager.INSTANCE, HudBackgroundMerge.INSTANCE.computeGroups(reversed, 960f, 540f));
            assertEquals(120f, fps.getX(), 0.01f);
        } finally {
            HudManager.INSTANCE.removeHud(cps, true);
            HudManager.INSTANCE.removeHud(fps, true);
        }
    }

    private static void invoke(String name, Object arg) throws ReflectiveOperationException {
        Method m = HudManager.class.getDeclaredMethod(name, List.class);
        m.setAccessible(true);
        m.invoke(HudManager.INSTANCE, arg);
    }

    @Test
    void reverseOrderKeepsRestoredLinkDirection() throws ReflectiveOperationException {
        screen();
        PlainHud cps = made("direction-cps", 200f, 100f, 80f, 20f);
        PlainHud fps = made("direction-fps", 120f, 100f, 80f, 20f);
        try {
            relink(List.of(cps, fps));
            assertSame(cps, fps.getMergeLinkX$hud().getParent());
            forgetLinks(cps);
            forgetLinks(fps);
            List<Hud> reversed = List.of(fps, cps);
            invoke("restoreMergeLinks", reversed);
            invoke("updateMergeLinks", HudBackgroundMerge.INSTANCE.computeGroups(reversed, 960f, 540f));
            assertSame(cps, fps.getMergeLinkX$hud().getParent());
            assertNull(cps.getMergeLinkX$hud());
            fps.setRenderedW(68f);
            invoke("updateMergeLinks", HudBackgroundMerge.INSTANCE.computeGroups(reversed, 960f, 540f));
            assertEquals(200f, cps.getX(), 0.01f);
            assertEquals(132f, fps.getX(), 0.01f);
        } finally {
            HudManager.INSTANCE.removeHud(cps, true);
            HudManager.INSTANCE.removeHud(fps, true);
        }
    }

    @Test
    void restoreSkipsParentWhoseBackgroundNoLongerFuses() throws ReflectiveOperationException {
        screen();
        PlainHud cps = made("style-cps", 200f, 100f, 80f, 20f);
        PlainHud fps = made("style-fps", 120f, 100f, 80f, 20f);
        try {
            relink(List.of(cps, fps));
            fps.setRenderedW(68f);
            relink(List.of(cps, fps));
            forgetLinks(cps);
            forgetLinks(fps);
            fps.setRenderedW(80f);
            cps.setBgColor(cps.getBgColor() ^ 0xFF);
            cps.setMergeAcrossColours(false);
            invoke("restoreMergeLinks", List.of(cps, fps));
            assertNull(fps.getMergeLinkX$hud());
            assertEquals(132f, fps.getX(), 0.01f);
        } finally {
            HudManager.INSTANCE.removeHud(cps, true);
            HudManager.INSTANCE.removeHud(fps, true);
        }
    }

    @Test
    void unfusedRestoreForgetsSavedLink() throws ReflectiveOperationException {
        screen();
        PlainHud cps = made("unfused-cps", 200f, 100f, 80f, 20f);
        PlainHud fps = made("unfused-fps", 120f, 100f, 80f, 20f);
        try {
            List<Hud> huds = List.of(cps, fps);
            relink(huds);
            assertSame(cps, fps.getMergeLinkX$hud().getParent());
            forgetLinks(cps);
            forgetLinks(fps);
            int color = cps.getBgColor();
            cps.setBgColor(color ^ 0xFF);
            cps.setMergeAcrossColours(false);
            invoke("restoreMergeLinks", huds);
            assertEquals("", fps.getSavedMergeLinkX$hud());
            cps.setAbsolutePosition(400f, 100f);
            cps.setBgColor(color);
            invoke("restoreMergeLinks", huds);
            assertNull(fps.getMergeLinkX$hud());
            assertEquals(120f, fps.getX(), 0.01f);
        } finally {
            HudManager.INSTANCE.removeHud(cps, true);
            HudManager.INSTANCE.removeHud(fps, true);
        }
    }

    private static String savedLinks(List<PlainHud> huds) {
        StringBuilder out = new StringBuilder();
        for (PlainHud hud : huds) out.append(hud.getSavedMergeLinkX$hud()).append('|').append(hud.getSavedMergeLinkY$hud()).append('\n');
        return out.toString();
    }

    @Test
    void reversedGridKeepsRestoredLinks() throws ReflectiveOperationException {
        screen();
        List<PlainHud> grid = List.of(
            made("grid-a", 100f, 100f, 80f, 20f),
            made("grid-b", 180f, 100f, 80f, 20f),
            made("grid-c", 100f, 120f, 80f, 20f),
            made("grid-d", 180f, 120f, 80f, 20f)
        );
        try {
            invoke("updateMergeLinks", HudBackgroundMerge.INSTANCE.computeGroups(List.copyOf(grid), 960f, 540f));
            String before = savedLinks(grid);
            for (PlainHud hud : grid) forgetLinks(hud);
            List<Hud> reversed = List.of(grid.get(3), grid.get(2), grid.get(1), grid.get(0));
            invoke("restoreMergeLinks", reversed);
            invoke("updateMergeLinks", HudBackgroundMerge.INSTANCE.computeGroups(reversed, 960f, 540f));
            assertEquals(before, savedLinks(grid));
        } finally {
            for (PlainHud hud : grid) HudManager.INSTANCE.removeHud(hud, true);
        }
    }

    static class SingletonHud extends PlainHud {
        SingletonHud(String id) { super(id); }
        @Override public boolean multipleInstancesAllowed() { return false; }
    }

    @Test
    void remadeSingletonDropsLiveLinkBeforeLoading() throws ReflectiveOperationException {
        screen();
        SingletonHud parent = (SingletonHud) new SingletonHud("remade-parent").make(null);
        SingletonHud child = (SingletonHud) new SingletonHud("remade-child").make(null);
        PlainHud next = null;
        for (SingletonHud hud : List.of(parent, child)) {
            HudManager.addInstance(hud);
            hud.setHidden(false);
            hud.setRenderedW(80f);
            hud.setRenderedH(20f);
            hud.setGrowthAnchor(HudAnchor.TopLeft);
        }
        parent.setAbsolutePosition(100f, 100f);
        child.setAbsolutePosition(180f, 100f);
        try {
            child.applyMergeLink$hud(parent, HudAnchor.TopLeft, HudAnchor.TopRight, MergeAxis.X);
            HudManager.INSTANCE.removeHud(child, false);
            HudManager.INSTANCE.removeHud(parent, false);
            ConfigManager.active().unregister("huds/remade-child");
            child.make(null);
            assertNull(child.getMergeLinkX$hud());
            HudManager.addInstance(child);
            child.setAbsolutePosition(180f, 100f);
            next = made("remade-next", 500f, 100f, 80f, 20f);
            String saved = next.getTree().getID() + ";TopLeft;TopRight;0.0";
            child.setSavedMergeLinkX$hud(saved);
            List<Hud> current = List.of(child, next);
            invoke("restoreMergeLinks", current);
            invoke("releaseStaleMergeLinks", HudBackgroundMerge.INSTANCE.computeGroups(current, 960f, 540f));
            assertEquals(saved, child.getSavedMergeLinkX$hud());
            assertSame(next, child.getMergeLinkX$hud().getParent());
        } finally {
            HudManager.INSTANCE.removeHud(child, true);
            HudManager.INSTANCE.removeHud(parent, true);
            if (next != null) HudManager.INSTANCE.removeHud(next, true);
        }
    }

    @Test
    void excludingAHudForgetsItsOwnPendingSavedLinks() throws ReflectiveOperationException {
        screen();
        PlainHud left = made("exclude-own-left", 100f, 100f, 80f, 20f);
        PlainHud right = made("exclude-own-right", 180f, 100f, 80f, 20f);
        try {
            relink(List.of(left, right));
            forgetLinks(right);
            assertTrue(!right.getSavedMergeLinkX$hud().isEmpty());
            HudManager.setMergeExclusions(List.of(right));
            assertEquals("", right.getSavedMergeLinkX$hud());
            assertEquals("", right.getSavedMergeLinkY$hud());
        } finally {
            HudManager.setMergeExclusions(List.of());
            HudManager.INSTANCE.removeHud(left, true);
            HudManager.INSTANCE.removeHud(right, true);
        }
    }

    @Test
    void deletingAParentForgetsPendingSavedLinks() throws ReflectiveOperationException {
        screen();
        PlainHud left = made("delete-left", 100f, 100f, 80f, 20f);
        PlainHud right = made("delete-right", 180f, 100f, 80f, 20f);
        try {
            relink(List.of(left, right));
            forgetLinks(right);
            assertTrue(!right.getSavedMergeLinkX$hud().isEmpty());
            HudManager.INSTANCE.removeHud(left, true);
            assertEquals("", right.getSavedMergeLinkX$hud());
        } finally {
            HudManager.INSTANCE.removeHud(left, true);
            HudManager.INSTANCE.removeHud(right, true);
        }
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
}
