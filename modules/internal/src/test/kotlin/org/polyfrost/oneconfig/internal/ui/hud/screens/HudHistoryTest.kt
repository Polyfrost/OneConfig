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

package org.polyfrost.oneconfig.internal.ui.hud.screens

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudAnchor
import org.polyfrost.oneconfig.api.hud.v1.HudEditorVisibility
import org.polyfrost.oneconfig.api.hud.v1.HudGroups
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.HudPresetAction
import org.polyfrost.oneconfig.api.hud.v1.TextHud
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedAmount
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedColor
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedOptions
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedProperty
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedToggle
import java.util.Arrays
import java.util.Collections
import kotlin.Pair

class HudHistoryTest {
    private val provider = TestHud()
    private val history = HudHistory()

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        HudManager.activeInstances.clear()
        HudManager.register(provider)
    }

    @AfterEach
    fun tearDown() {
        HudManager.unregister(provider, true, true)
        HudManager.activeInstances.clear()
    }

    @Test
    fun nothingToUndoOnAFreshLayout() {
        place()
        history.poll(false)

        assertNull(history.undo())
        assertNull(history.redo())
    }

    @Test
    fun moveIsUndoneAndRedone() {
        val hud = place()
        history.poll(false)

        hud.setAbsolutePosition(200f, 120f)
        settle()

        assertNotNull(history.undo())
        assertEquals(10f, hud.x, 0.01f)
        assertEquals(10f, hud.y, 0.01f)

        assertNotNull(history.redo())
        assertEquals(200f, hud.x, 0.01f)
        assertEquals(120f, hud.y, 0.01f)
    }

    @Test
    fun optionChangeIsUndone() {
        val hud = place()
        history.poll(false)

        hud.textColor = 0xFF112233.toInt()
        hud.hidden = true
        settle()

        assertNotNull(history.undo())
        assertEquals(0xFFFFFFFF.toInt(), hud.textColor)
        assertEquals(false, hud.hidden)
    }

    @Test
    fun changeNotYetSettledIsStillUndone() {
        val hud = place()
        history.poll(false)

        hud.setAbsolutePosition(200f, 120f)

        assertNotNull(history.undo())
        assertEquals(10f, hud.x, 0.01f)
    }

    @OptIn(ExperimentalOneConfigUiApi::class)
    @Test
    fun hudPlacingItselfAsItComesIntoViewIsNoStep() {
        val hud = place()
        setEditorOpen(true)
        try {
            HudEditorVisibility.hideInactive = true
            HudEditorVisibility.select(emptySet())
            history.poll(false)
            HudEditorVisibility.hideInactive = false
            hud.withSystemPosition { hud.setAbsolutePosition(200f, 120f) }
            settle()
            assertNull(history.undo(), "it was not in view, so nobody moved it")

            hud.setAbsolutePosition(50f, 60f)
            settle()
            assertNotNull(history.undo())
            assertEquals(200f, hud.x, 0.01f)
        } finally {
            HudEditorVisibility.hideInactive = false
            setEditorOpen(false)
        }
    }

    @OptIn(ExperimentalOneConfigUiApi::class)
    @Test
    fun aHudLeavingTheViewMidDragKeepsWhereTheDragStarted() {
        val dragged = place()
        val other = place()
        setEditorOpen(true)
        try {
            HudEditorVisibility.hideInactive = false
            HudEditorVisibility.select(setOf(dragged))
            history.poll(false)

            dragged.setAbsolutePosition(100f, 60f)
            history.poll(true)
            HudEditorVisibility.hideInactive = true
            HudEditorVisibility.select(setOf(dragged))
            assertFalse(HudEditorVisibility.isInView(other))
            history.poll(true)
            dragged.setAbsolutePosition(200f, 120f)
            history.poll(true)
            settle()

            assertNotNull(history.undo())
            assertEquals(10f, dragged.x, 0.01f)
            assertEquals(10f, dragged.y, 0.01f)
        } finally {
            HudEditorVisibility.hideInactive = false
            setEditorOpen(false)
        }
    }

    @OptIn(ExperimentalOneConfigUiApi::class)
    @Test
    fun aMoveIsKeptWhenTheHudLeavesWithTheSelection() {
        val hud = place()
        val inWorld = HudManager.inWorld
        HudManager.inWorld = true
        setEditorOpen(true)
        try {
            HudEditorVisibility.select(setOf(hud))
            HudEditorVisibility.hideInactive = true
            history.poll(false)
            hud.setAbsolutePosition(200f, 120f)
            history.checkpoint()
            HudEditorVisibility.select(emptySet())
            assertFalse(HudEditorVisibility.isInView(hud))
            settle()
            assertNotNull(history.undo())
            assertEquals(10f, hud.x, 0.01f)

            HudEditorVisibility.select(emptySet())
            assertFalse(HudEditorVisibility.isInView(hud))
            assertNotNull(history.redo())
            assertEquals(200f, hud.x, 0.01f)
        } finally {
            HudEditorVisibility.hideInactive = false
            HudManager.inWorld = inWorld
            setEditorOpen(false)
        }
    }

    @OptIn(ExperimentalOneConfigUiApi::class)
    @Test
    fun aMoveRightAfterTheHudComesBackIsUndone() {
        val hud = place()
        val inWorld = HudManager.inWorld
        HudManager.inWorld = true
        setEditorOpen(true)
        try {
            HudEditorVisibility.hideInactive = true
            HudEditorVisibility.select(emptySet())
            assertFalse(HudEditorVisibility.isInView(hud))
            history.poll(false)

            HudEditorVisibility.select(setOf(hud))
            history.noteView()
            hud.setAbsolutePosition(11f, 10f)
            settle()
            assertNotNull(history.undo())
            assertEquals(10f, hud.x, 0.01f)
        } finally {
            HudEditorVisibility.hideInactive = false
            HudManager.inWorld = inWorld
            setEditorOpen(false)
        }
    }

    @OptIn(ExperimentalOneConfigUiApi::class)
    @Test
    fun draggingAGroupUndoesItsMemberOutOfViewToo() {
        val hidden = place()
        val shown = place()
        val inWorld = HudManager.inWorld
        HudManager.inWorld = true
        setEditorOpen(true)
        try {
            HudEditorVisibility.hideInactive = true
            setLive(setOf(shown))
            HudEditorVisibility.select(emptySet())
            history.poll(false)

            HudEditorVisibility.select(setOf(shown, hidden))
            assertFalse(HudEditorVisibility.isInView(hidden))
            history.noteView()
            hidden.setAbsolutePosition(200f, 120f)
            settle()
            assertNotNull(history.undo())
            assertEquals(10f, hidden.x, 0.01f)
        } finally {
            HudEditorVisibility.hideInactive = false
            HudManager.inWorld = inWorld
            setEditorOpen(false)
        }
    }

    // which HUDs show in game is only checked as a frame is drawn
    private fun setLive(huds: Set<Hud>) {
        HudEditorVisibility::class.java.getDeclaredMethod("setLive", Set::class.java).apply { isAccessible = true }.invoke(HudEditorVisibility, huds)
    }

    // opening it for real posts an event, which needs a running game
    private fun setEditorOpen(open: Boolean) {
        HudManager::class.java.getDeclaredField("isEditorOpen").apply { isAccessible = true }.setBoolean(HudManager, open)
    }

    @Test
    fun gestureInProgressIsOneStep() {
        val hud = place()
        history.poll(false)

        hud.setAbsolutePosition(100f, 60f)
        history.poll(true)
        history.poll(true)
        hud.setAbsolutePosition(200f, 120f)
        history.poll(true)
        settle()

        assertNotNull(history.undo())
        assertEquals(10f, hud.x, 0.01f)
        assertNull(history.undo())
    }

    @Test
    fun newChangeDropsTheRedoStack() {
        val hud = place()
        history.poll(false)

        hud.setAbsolutePosition(200f, 120f)
        settle()
        assertNotNull(history.undo())

        hud.setAbsolutePosition(300f, 200f)
        settle()

        assertNull(history.redo())
        assertEquals(300f, hud.x, 0.01f)
    }

    @Test
    fun deletedHudComesBackWithItsStateAndIsDeletedAgainOnRedo() {
        val hud = place()
        hud.setAbsolutePosition(200f, 120f)
        hud.textColor = 0xFF112233.toInt()
        val id = requireNotNull(hud.tree.id)
        history.poll(false)

        HudManager.removeHud(hud, true)
        settle()
        assertNull(HudManager.instanceById(id))

        assertEquals(1, history.undo()?.size)
        val revived = requireNotNull(HudManager.instanceById(id))
        assertTrue(HudManager.activeInstances.contains(revived))
        assertEquals(200f, revived.x, 0.01f)
        assertEquals(120f, revived.y, 0.01f)
        assertEquals(0xFF112233.toInt(), revived.textColor)

        assertNotNull(history.redo())
        assertNull(HudManager.instanceById(id))
    }

    @Test
    fun addedHudIsRemovedOnUndoAndComesBackOnRedo() {
        history.poll(false)

        val id = requireNotNull(place().tree.id)
        settle()

        assertNotNull(history.undo())
        assertNull(HudManager.instanceById(id))

        assertEquals(1, history.redo()?.size)
        assertNotNull(HudManager.instanceById(id))
    }

    @Test
    fun gestureStartedBeforeTheLastSettledIsItsOwnStep() {
        val hud = place()
        history.poll(false)

        hud.setAbsolutePosition(100f, 60f)
        history.poll(true)
        history.poll(false)
        hud.setAbsolutePosition(200f, 120f)
        history.poll(true)
        history.poll(true)
        settle()

        assertNotNull(history.undo())
        assertEquals(100f, hud.x, 0.01f)
        assertNotNull(history.undo())
        assertEquals(10f, hud.x, 0.01f)
    }

    @Test
    fun oneEditToSeveralHudsIsOneStep() {
        val first = place()
        val second = place()
        val both = Arrays.asList(first, second)
        val padding = first.padLeft
        val background = first.showBackground
        history.poll(false)

        (SharedOptions.find("showBackground") as SharedToggle).apply(both, !background)
        (SharedOptions.find("padLeft") as SharedAmount).apply(both, 6f)
        (SharedOptions.find("textColor") as SharedColor).apply(both, 0xFF112233.toInt())
        settle()

        assertNotNull(history.undo())
        for (hud in both) {
            assertEquals(background, hud.showBackground)
            assertEquals(padding, hud.padLeft, 0.001f)
            assertEquals(0xFFFFFFFF.toInt(), hud.textColor)
        }
        assertNull(history.undo(), "every HUD went back in the one step")

        assertNotNull(history.redo())
        for (hud in both) {
            assertEquals(!background, hud.showBackground)
            assertEquals(6f, hud.padLeft, 0.001f)
            assertEquals(0xFF112233.toInt(), hud.textColor)
        }
        assertNull(history.redo())
    }

    @Test
    fun oneEditThroughASharedPropertyIsOneStep() {
        val first = place()
        val second = place()
        val both = Arrays.asList(first, second)
        history.poll(false)
        val props = listOf(first, second).map { requireNotNull(it.tree.getProp("brackets")) }
        val proxy = SharedProperty("brackets", props).proxy()

        proxy.set(true)
        settle()

        for (hud in both) assertEquals(true, (hud as TextHud).brackets)
        assertNotNull(history.undo())
        for (hud in both) assertEquals(false, (hud as TextHud).brackets)
        assertNull(history.undo(), "both HUDs went back in the one step")
    }

    @Test
    fun undoAllCanBeRedoneOneStepAtATime() {
        val hud = place()
        history.poll(false)

        hud.setAbsolutePosition(100f, 60f)
        settle()
        hud.setAbsolutePosition(200f, 120f)
        settle()

        assertNotNull(history.undoAll())
        assertEquals(10f, hud.x, 0.01f)
        assertNull(history.undo())

        assertNotNull(history.redo())
        assertEquals(100f, hud.x, 0.01f)
        assertNotNull(history.redo())
        assertEquals(200f, hud.x, 0.01f)
        assertNull(history.redo())
    }

    @Test
    fun aPresetActionOverSeveralHudsIsOneStep() {
        val secondProvider = SecondHud()
        val thirdProvider = ThirdHud()
        HudManager.register(secondProvider, thirdProvider)
        HudGroups.registerPreset("test.history.preset", "History", Arrays.asList(TestHud::class.java, SecondHud::class.java, ThirdHud::class.java), null, null, null,
            Collections.singletonList(HudPresetAction("chain", "Chain", { huds ->
                for ((above, below) in huds.filterNotNull().zipWithNext()) below.anchorTo(above, HudAnchor.BottomLeft, HudAnchor.TopLeft)
            })), null)
        try {
            val huds = Arrays.asList(place(provider), place(secondProvider), place(thirdProvider))
            for (hud in huds) hud.groupPath = "test.history.preset#one"
            history.poll(false)

            val group = requireNotNull(huds[0].group)
            HudGroups.runPresetAction(group, requireNotNull(HudGroups.presetOf(group)).actions[0])
            settle()

            assertSame(huds[0], huds[1].anchorParent)
            assertSame(huds[1], huds[2].anchorParent)
            assertNotNull(history.undo())
            assertNull(huds[1].anchorParent)
            assertNull(huds[2].anchorParent)
            assertNull(history.undo(), "the whole arrangement went back in the one step")
        } finally {
            HudGroups.unregisterPreset("test.history.preset")
            HudManager.unregister(secondProvider, true, true)
            HudManager.unregister(thirdProvider, true, true)
        }
    }

    private fun settle() {
        history.poll(false)
        history.poll(false)
    }

    private fun place(): Hud = place(provider)

    private fun place(from: Hud): Hud {
        val hud = from.make(null)
        hud.setAbsolutePosition(10f, 10f)
        HudManager.activeInstances.add(hud)
        return hud
    }

    class SecondHud : BaseHud("test-history-second")

    class ThirdHud : BaseHud("test-history-third")

    class TestHud : BaseHud("test-history")

    open class BaseHud(id: String) : TextHud(id, "Test History HUD", Hud.Category.INFO, "", "") {

        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(10f, 10f)

        public override fun getText(): String = "test"
    }
}
