/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by Polyfrost, AND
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

package org.polyfrost.oneconfig.api.hud.v1;

import org.junit.jupiter.api.Test;
import org.polyfrost.compose.layout.PolyAlign;
import org.polyfrost.compose.node.PolyNode;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Tree;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TextHudTest {
    @Test
    void invalidDateTimeTemplateDoesNotThrowAndCanRecover() {
        TestDateTimeHud hud = new TestDateTimeHud("yyyy-MM-dd");

        assertNotNull(hud.text());

        hud.setTemplate("yyyy-MM-ddd");
        assertDoesNotThrow(hud::update);
        assertNull(hud.text());

        hud.setTemplate("yyyy-MM-dd");
        assertDoesNotThrow(hud::update);
        assertNotNull(hud.text());
    }

    @Test
    void aFixedSizeRequestedBeforeAnySizeIsKnownReadsAsNoLimit() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setStaticWidth(true);
        assertTrue(hud.getStaticWidth());
        assertFalse(hud.isFixedW());
        assertEquals(0f, hud.getMinW(), 0.001f);
        assertEquals(0f, hud.getMaxW(), 0.001f);
    }

    @Test
    void aPendingFixedSizeSettlesAtTheFirstRenderedSize() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setCustomScale(2f);
        hud.setStaticWidth(true);
        hud.setRenderedW(100f);
        hud.setRenderedH(40f);
        hud.settlePendingPins$hud();
        assertTrue(hud.isFixedW());
        assertTrue(hud.isFixedH());
        assertEquals(50f, hud.getMinW(), 0.001f);
        assertEquals(50f, hud.getMaxW(), 0.001f);
        assertEquals(20f, hud.getMinH(), 0.001f);
        assertEquals(20f, hud.getMaxH(), 0.001f);
    }

    @Test
    void fixingAHudPinsItAtItsRenderedSize() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setCustomScale(2f);
        hud.setRenderedW(100f);
        hud.setRenderedH(40f);
        hud.setStaticWidth(true);
        assertEquals(50f, hud.getMinW(), 0.001f);
        assertEquals(50f, hud.getMaxW(), 0.001f);
        assertEquals(20f, hud.getMinH(), 0.001f);
        assertEquals(20f, hud.getMaxH(), 0.001f);
    }

    @Test
    void unfixingAFixedHudRemovesItsLimits() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setMinW(100f);
        hud.setMaxW(100f);
        hud.setMinH(40f);
        hud.setMaxH(40f);
        hud.setStaticWidth(false);
        assertFalse(hud.getHasSizeLimits());
        assertFalse(hud.getStaticWidth());
    }

    @Test
    void reseedingAFixedHudPinsItAtTheNewNaturalWidth() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.update();
        hud.getRuntime().frame(2000f, 2000f, System.nanoTime());
        hud.setStaticWidth(true);
        float fixedWidth = hud.getMinW();
        hud.setText("A much longer line of text");
        hud.update();
        hud.reseedStaticWidth();
        assertTrue(hud.getMinW() > fixedWidth);
        assertEquals(hud.getMinW(), hud.getMaxW(), 0.001f);
    }

    @Test
    void settingALimitCancelsAPendingFixedSize() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setStaticWidth(true);
        hud.setMaxH(30f);
        hud.setRenderedH(20f);
        hud.settlePendingPins$hud();
        assertEquals(0f, hud.getMinH(), 0.001f);
        assertEquals(30f, hud.getMaxH(), 0.001f);
    }

    @Test
    void limitsLoadInAnyOrder() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setMinW(200f);
        hud.setMaxW(100f);
        hud.setMinW(50f);
        assertEquals(50f, hud.getMinW(), 0.001f);
        assertEquals(100f, hud.getMaxW(), 0.001f);
    }

    @Test
    void aMaximumBelowTheMinimumReadsAsTheMinimum() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setMinW(100f);
        hud.setMaxW(60f);
        assertEquals(100f, hud.getMaxW(), 0.001f);
    }

    @Test
    void anOldUnfixedSizeLoadsWithoutLimits() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setMinW(10f);
        hud.setMaxH(40f);
        assertTrue(hud.migrateLegacySize$hud(savedSize(false, 120f, 30f)));
        assertFalse(hud.getHasSizeLimits());
    }

    @Test
    void savedLimitsAreNotReplacedByTheOldFixedSize() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        Tree saved = savedSize(true, 120f, 30f);
        saved.put(Properties.simple("minW", null, null, 5f, Float.class));
        assertFalse(hud.migrateLegacySize$hud(saved));
        assertEquals(0f, hud.getMinW(), 0.001f);
    }

    @Test
    void aHudThatDoesNotSupportLimitsKeepsTheSingleFixedSize() {
        LegacySizedHud hud = new LegacySizedHud();
        hud.setRenderedW(50f);
        hud.setRenderedH(20f);
        hud.setStaticWidth(true);
        assertTrue(hud.isFixedW());
        assertEquals(50f, hud.getStaticW(), 0.001f);
        assertEquals(20f, hud.getStaticH(), 0.001f);
    }

    @Test
    void anOldFixedSizeIsNotMigratedOntoAHudThatDoesNotSupportLimits() {
        LegacySizedHud hud = new LegacySizedHud();
        assertFalse(hud.migrateLegacySize$hud(savedSize(true, 120f, 30f)));
        assertEquals(0f, hud.getMinW(), 0.001f);
    }

    @Test
    void aWidthDragOnAHudThatDoesNotSupportLimitsSetsTheStaticWidth() {
        LegacySizedHud hud = new LegacySizedHud();
        hud.applyEditorWidth(80f);
        assertTrue(hud.getStaticWidth());
        assertEquals(80f, hud.getStaticW(), 0.001f);
    }

    @Test
    void aWidthDragKeepsTheRangeOfAHudWithLimits() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setMinW(50f);
        hud.setMaxW(200f);
        hud.setRenderedW(120f);
        hud.applyEditorWidth(100f);
        assertEquals(50f, hud.getMinW(), 0.001f);
        assertEquals(100f, hud.getMaxW(), 0.001f);
    }

    @Test
    void anOldFixedSizeThatWasNeverMeasuredIsNotReportedAsMigrated() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        assertFalse(hud.migrateLegacySize$hud(savedSize(true, -1f, -1f)));
        assertTrue(hud.getStaticWidth());
    }

    @Test
    void staticSizeSetBeforeTheFirstRenderFixesTheLimits() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setStaticWidth(true);
        hud.setStaticW(100f);
        hud.setStaticH(20f);
        assertEquals(100f, hud.getMinW(), 0.001f);
        assertEquals(100f, hud.getMaxW(), 0.001f);
        assertEquals(20f, hud.getMinH(), 0.001f);
        assertEquals(20f, hud.getMaxH(), 0.001f);
    }

    @Test
    void writingTheStaticSizeOfAFixedHudResizesIt() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setMinW(80f);
        hud.setMaxW(80f);
        hud.setStaticW(120f);
        assertEquals(120f, hud.getMinW(), 0.001f);
        assertEquals(120f, hud.getMaxW(), 0.001f);
    }

    @Test
    void writingTheStaticSizeOfAnUnfixedHudLeavesItsLimits() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setMinW(30f);
        hud.setStaticW(100f);
        assertEquals(30f, hud.getMinW(), 0.001f);
        assertEquals(0f, hud.getMaxW(), 0.001f);
    }

    @Test
    void aFixedHudReadsItsLimitAsTheStaticSize() {
        TestMutableTextHud hud = new TestMutableTextHud("Text");
        hud.setMinH(40f);
        hud.setMaxH(40f);
        assertEquals(40f, hud.getStaticH(), 0.001f);
    }

    @Test
    void plainTextOfAHudThatDoesNotSupportLimitsIsAlignedInItsStaticBox() {
        assertTextSitsBottomRightOfBox(new LegacySizedHud(), TextHudTest::fixLegacySize);
    }

    @Test
    void runTextOfAHudThatDoesNotSupportLimitsIsAlignedInItsStaticBox() {
        assertTextSitsBottomRightOfBox(new LegacyRunTextHud(), TextHudTest::fixLegacySize);
    }

    @Test
    void plainTextOfAHudWithSizeLimitsIsAlignedInItsBox() {
        assertTextSitsBottomRightOfBox(new TestMutableTextHud("Text"), hud -> {
            hud.setMinW(100f);
            hud.setMaxW(100f);
            hud.setMinH(40f);
            hud.setMaxH(40f);
        });
    }

    @Test
    void contentLargerThanTheMaximumWidthIsScaledDownToFitIt() {
        TestMutableTextHud hud = new TestMutableTextHud("A line of text far wider than the maximum width");
        hud.update();
        hud.setMaxW(60f);
        hud.setFitContent(true);
        hud.getRuntime().frame(2000f, 2000f, System.nanoTime());
        PolyNode box = hud.getRuntime().getRoot().getChildren().get(0);
        assertEquals(60f, box.getWidth(), 0.001f);
        assertTrue(box.getContentScale() < 1f);
    }

    private static void fixLegacySize(TestMutableTextHud hud) {
        hud.setStaticWidth(true);
        hud.setStaticW(100f);
        hud.setStaticH(40f);
    }

    private static void assertTextSitsBottomRightOfBox(TestMutableTextHud hud, Consumer<TestMutableTextHud> size) {
        hud.update();
        size.accept(hud);
        hud.setAlignment(PolyAlign.BottomRight);
        hud.getRuntime().frame(2000f, 2000f, System.nanoTime());
        PolyNode box = hud.getRuntime().getRoot().getChildren().get(0);
        PolyNode text = box.getChildren().get(0);
        assertEquals(100f, box.getWidth(), 0.001f);
        assertEquals(40f, box.getHeight(), 0.001f);
        assertEquals(box.getWidth() - hud.getPadRight(), text.getX() + text.getWidth(), 0.001f);
        assertEquals(box.getHeight() - hud.getPadBottom(), text.getY() + text.getHeight(), 0.001f);
    }

    private static Tree savedSize(boolean fixed, float width, float height) {
        Tree saved = Tree.tree();
        saved.put(Properties.simple("staticWidth", null, null, fixed, Boolean.class));
        saved.put(Properties.simple("staticW", null, null, width, Float.class));
        saved.put(Properties.simple("staticH", null, null, height, Float.class));
        return saved;
    }

    private static class LegacyRunTextHud extends LegacySizedHud {
        @Override
        protected List<TextRun> getTextRuns() {
            return Collections.singletonList(new TextRun("static", null, false, false, false));
        }
    }

    private static class LegacySizedHud extends TestMutableTextHud {
        LegacySizedHud() {
            super("Text");
        }

        @Override
        public boolean getSupportsSizeLimits() {
            return false;
        }
    }

    @Test
    void cloneDoesNotShareDisplayState() throws Exception {
        TestMutableTextHud provider = new TestMutableTextHud("Provider");
        provider.update();

        TestMutableTextHud clone = (TestMutableTextHud) provider.clone();
        clone.setText("Clone");
        clone.update();

        assertEquals("LabelProvider", displayText(provider));
        assertEquals("LabelClone", displayText(clone));
    }

    @Test
    void unchangedInputsKeepTextAndChangedInputsRebuildIt() throws Exception {
        TestMutableTextHud hud = new TestMutableTextHud("Value");
        hud.update();
        hud.update();
        assertEquals("LabelValue", displayText(hud));

        TestMutableTextHud clone = (TestMutableTextHud) hud.clone();
        clone.update();
        assertEquals("LabelValue", displayText(clone));

        hud.setPrefix("Other");
        hud.update();
        assertEquals("OtherValue", displayText(hud));

        hud.setText("Next");
        hud.update();
        assertEquals("OtherNext", displayText(hud));
    }

    @Test
    void bracketsWrapTheWholeLine() throws Exception {
        TestMutableTextHud hud = new TestMutableTextHud("Value");
        hud.update();
        assertEquals("LabelValue", displayText(hud));

        hud.setBrackets(true);
        hud.update();
        assertEquals("[LabelValue]", displayText(hud));
    }

    @Test
    void bracketsLeaveAnEmptyLineEmpty() throws Exception {
        TestDateTimeHud hud = new TestDateTimeHud("yyyy-MM-ddd");
        hud.setPrefix("");
        hud.setBrackets(true);
        hud.update();

        assertEquals("", displayText(hud));
    }

    @Test
    void editorWidthIsInScreenUnits() {
        TestMutableTextHud hud = new TestMutableTextHud("Value");
        hud.setCustomScale(2f);
        hud.applyEditorWidth(100f);

        assertEquals(100f, hud.getScaledWidth(), 0.001f);
    }

    private static String displayText(TextHud hud) throws Exception {
        Field field = TextHud.class.getDeclaredField("displayText");
        field.setAccessible(true);
        return (String) field.get(hud);
    }

    private static class TestDateTimeHud extends TextHud.DateTime {
        TestDateTimeHud(String template) {
            super("Date:", template, "");
        }

        String text() {
            return getText();
        }
    }

    private static class TestMutableTextHud extends TextHud {
        private String text;

        TestMutableTextHud(String text) {
            super("test_text_hud.yml", "Test Text Hud", Hud.Category.Companion.getINFO(), "Label", "");
            this.text = text;
        }

        void setText(String text) {
            this.text = text;
        }

        @Override
        protected String getText() {
            return text;
        }
    }
}
