package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.size
import org.polyfrost.oneconfig.api.config.v1.ConfigManager

class HudEditorVisibilityTest {
    /** Fills in example content while editing, as the party and media HUDs do */
    private class ExampleHud(id: String) : TextHud(id, "Example Hud", Hud.Category.INFO, "", "") {
        var live = false
        private var content = ""
        var updates = 0

        override fun getText(): String = content
        override fun update(): Boolean {
            updates++
            content = if (live) "live" else if (HudManager.isEditing) "example" else ""
            return true
        }
        override fun shouldShow(): Boolean = content.isNotEmpty()
        val shownContent: String get() = content
    }

    private val hud: ExampleHud by lazy { ExampleHud("example-hud") }
    private var now = System.nanoTime()

    // opening it for real posts an event, which needs a running game
    private fun setEditorOpen(open: Boolean) {
        HudManager::class.java.getDeclaredField("isEditorOpen").apply { isAccessible = true }.setBoolean(HudManager, open)
    }

    private fun nextCheck() {
        now += 1_000_000_000L
        HudEditorVisibility.refresh(now)
    }

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        HudEditorVisibility.hideInactive = true
        HudManager.activeInstances.add(hud)
        setEditorOpen(true)
    }

    @AfterEach
    fun tearDown() {
        setEditorOpen(false)
        HudEditorVisibility.refresh()
        HudEditorVisibility.hideInactive = false
        HudManager.activeInstances.remove(hud)
    }

    @Test
    fun exampleContentDoesNotCountAsShowing() {
        hud.update()
        assertEquals("example", hud.shownContent)
        nextCheck()
        assertFalse(HudEditorVisibility.isInView(hud))
        assertFalse(HudManager.shouldDraw(hud))
        assertTrue(HudManager.isEditing, "asking must not leave the editor looking closed")
        assertFalse(HudManager.isSamplingVanilla)
        assertEquals(1, HudEditorVisibility.hiddenCount)
    }

    @Test
    fun activeHudShowsItsRealContentAndLeavesWithIt() {
        nextCheck()
        hud.live = true
        nextCheck()
        assertTrue(HudEditorVisibility.isInView(hud))
        assertFalse(HudManager.isPreviewing(hud), "it has real content to show")
        assertTrue(HudEditorVisibility.isLive(hud.id))
        HudManager.isGuiHidden = true
        assertTrue(HudManager.isPreviewing(hud))
        assertFalse(HudEditorVisibility.isLive(hud.id), "a mod drawing its own has to bring its example too")
        HudManager.isGuiHidden = false
        val updates = hud.updates
        nextCheck()
        assertEquals(updates, hud.updates, "it keeps updating at its own pace")
        hud.live = false
        hud.updateAndRecalculate()
        nextCheck()
        assertFalse(HudEditorVisibility.isInView(hud))
    }

    @Test
    fun pickingAGroupLeavesItsInactiveMembersOut() {
        val active = ExampleHud("active-hud").apply { live = true }
        HudManager.activeInstances.add(active)
        try {
            nextCheck()
            HudEditorVisibility.select(setOf(active, hud))
            assertFalse(HudEditorVisibility.isInView(hud))
            HudEditorVisibility.pick(hud)
            HudEditorVisibility.select(setOf(active, hud))
            assertTrue(HudEditorVisibility.isInView(hud), "it was picked by name")
            HudEditorVisibility.select(setOf(active))
            assertFalse(HudEditorVisibility.isInView(hud))
        } finally {
            HudManager.activeInstances.remove(active)
        }
    }

    @Test
    fun selectedHudsStayWhenTheyStopShowing() {
        val other = ExampleHud("other-hud").apply { live = true }
        HudManager.activeInstances.add(other)
        try {
            hud.live = true
            nextCheck()
            HudEditorVisibility.select(setOf(hud, other))
            hud.live = false
            hud.updateAndRecalculate()
            nextCheck()
            assertTrue(HudEditorVisibility.isInView(hud), "keys still move it")
            HudEditorVisibility.select(setOf(other))
            assertFalse(HudEditorVisibility.isInView(hud))
        } finally {
            HudManager.activeInstances.remove(other)
        }
    }

    @Test
    fun selectedGroupMemberStaysOnceItShowed() {
        val active = ExampleHud("active-hud").apply { live = true }
        HudManager.activeInstances.add(active)
        try {
            nextCheck()
            HudEditorVisibility.select(setOf(active, hud))
            assertFalse(HudEditorVisibility.isInView(hud))
            hud.live = true
            nextCheck()
            assertTrue(HudEditorVisibility.isInView(hud))
            hud.live = false
            hud.updateAndRecalculate()
            nextCheck()
            assertTrue(HudEditorVisibility.isInView(hud), "it must not vanish while it is selected")
            HudEditorVisibility.select(setOf(active))
            assertFalse(HudEditorVisibility.isInView(hud))
        } finally {
            HudManager.activeInstances.remove(active)
        }
    }

    @Test
    fun addedHudsStayWhileSelectedWithAnActiveOne() {
        val active = ExampleHud("active-hud").apply { live = true }
        HudManager.activeInstances.add(active)
        try {
            nextCheck()
            HudEditorVisibility.reveal(listOf(hud))
            HudEditorVisibility.select(setOf(active, hud))
            assertTrue(HudEditorVisibility.isInView(hud))
        } finally {
            HudManager.activeInstances.remove(active)
        }
    }

    @Test
    fun updatesFromAnotherThreadLeaveTheCheckAlone() {
        hud.live = true
        nextCheck()
        val asked = object : TextHud("asked-hud", "Asked Hud", Hud.Category.INFO, "", "") {
            var editing = true
            override fun getText(): String = "asked"
            override fun update(): Boolean {
                Thread(hud::updateAndRecalculate).apply { start() }.join()
                editing = HudManager.isEditing
                return true
            }
        }
        HudManager.activeInstances.add(asked)
        try {
            nextCheck()
            assertFalse(asked.editing)
        } finally {
            HudManager.activeInstances.remove(asked)
        }
    }

    @Test
    fun hudUpdatingItselfKeepsItsRealContent() {
        hud.live = true
        nextCheck()
        hud.live = false
        hud.updateAndRecalculate()
        assertEquals("", hud.shownContent, "it is still counted as showing, so it must not swap in its example")
    }

    @Test
    fun modDrawingItsOwnElementsIsToldWhichAreLeftOut() {
        nextCheck()
        assertTrue(HudEditorVisibility.isLeftOut(hud.id))
        HudEditorVisibility.select(setOf(hud))
        assertFalse(HudEditorVisibility.isLeftOut(hud.id))
        HudEditorVisibility.select(emptySet())
        assertTrue(HudEditorVisibility.isLeftOut(hud.id))
        setEditorOpen(false)
        assertFalse(HudEditorVisibility.isLeftOut(hud.id))
    }

    @Test
    fun hudBroughtBackWithoutContentIsAnExample() {
        nextCheck()
        HudEditorVisibility.hideInactive = false
        assertTrue(HudManager.isPreviewing(hud))
        hud.live = true
        nextCheck()
        assertTrue(HudManager.isPreviewing(hud), "every HUD is an example while none are hidden")
    }

    /** Claims to show while its content is an empty list, as the armor and potion HUDs do */
    private class EmptyHud : Hud("empty-hud", "Empty Hud", Category.INFO) {
        val rows = mutableIntStateOf(0)

        override fun update(): Boolean = true

        @Composable
        override fun Content() {
            if (rows.intValue > 0) NodeBox(modifier = PolyModifier.size(10f, 10f)) {}
        }
    }

    @Test
    fun hudThatDrawsNothingIsLeftOutUntilItDoes() {
        val empty = EmptyHud()
        HudManager.activeInstances.add(empty)
        try {
            nextCheck()
            assertFalse(HudEditorVisibility.isInView(empty))
            empty.rows.intValue = 1
            nextCheck()
            assertTrue(HudEditorVisibility.isInView(empty))
        } finally {
            HudManager.activeInstances.remove(empty)
        }
    }

    @Test
    fun showAllAndSelectionBringItBack() {
        nextCheck()
        HudEditorVisibility.hideInactive = false
        assertTrue(HudEditorVisibility.isInView(hud))
        HudEditorVisibility.hideInactive = true
        nextCheck()
        assertFalse(HudEditorVisibility.isInView(hud))
        HudEditorVisibility.select(setOf(hud))
        assertTrue(HudEditorVisibility.isInView(hud))
        HudEditorVisibility.select(emptySet())
        assertFalse(HudEditorVisibility.isInView(hud), "it leaves again once it was moved and let go")
    }

    @Test
    fun closingTheEditorLeavesTheGameAlone() {
        nextCheck()
        HudEditorVisibility.hideInactive = false
        setEditorOpen(false)
        nextCheck()
        hud.update()
        assertFalse(HudManager.shouldDraw(hud))
        assertFalse(hud.hidden)
        assertFalse(HudEditorVisibility.hideInactive, "the choice is kept for the next time")
        hud.live = true
        hud.update()
        assertTrue(HudManager.shouldDraw(hud))
    }

    @Test
    fun nothingIsCheckedWhileNoneAreHidden() {
        HudEditorVisibility.hideInactive = false
        val updates = hud.updates
        repeat(3) { nextCheck() }
        assertEquals(updates, hud.updates)
        assertEquals(0, HudEditorVisibility.hiddenCount)
    }

    @Test
    fun examplesComeBackOnceNoneAreHidden() {
        hud.live = true
        nextCheck()
        hud.live = false
        HudEditorVisibility.hideInactive = false
        HudManager.updateIfDue(hud)
        assertEquals("example", hud.shownContent)
    }

    @Test
    fun askingOneHudLeavesTheExampleOfAnotherAlone() {
        var previewing = false
        val asked = object : TextHud("asked-hud", "Asked Hud", Hud.Category.INFO, "", "") {
            override fun getText(): String = "asked"
            override fun update(): Boolean {
                previewing = HudManager.isPreviewing(hud)
                return true
            }
        }
        nextCheck()
        HudEditorVisibility.select(setOf(hud))
        assertTrue(HudManager.isPreviewing(hud))
        HudManager.activeInstances.add(asked)
        try {
            nextCheck()
            assertTrue(previewing)
        } finally {
            HudManager.activeInstances.remove(asked)
        }
    }

    @Test
    fun hudKeptOutOfF3IsLeftOutWhileItIsOpen() {
        hud.live = true
        hud.showInF3 = false
        nextCheck()
        assertTrue(HudEditorVisibility.isInView(hud))
        HudManager.isDebugScreenVisible = true
        try {
            nextCheck()
            assertFalse(HudEditorVisibility.isInView(hud))
        } finally {
            HudManager.isDebugScreenVisible = false
        }
    }

    @Test
    fun switchedOffHudIsLeftOutEvenWithContent() {
        hud.live = true
        hud.hidden = true
        nextCheck()
        assertFalse(HudEditorVisibility.isInView(hud))
    }
}
