package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import java.util.Arrays

class HudZOrderTest {
    open class BoxHud : TextHud("z-order-hud", "Z Order Hud", Hud.Category.INFO, "", "") {
        public override fun getText(): String = "box"
        override fun shouldShow(): Boolean = true
        public override fun clone(): Hud = super.clone()
    }

    class UnderChatHud : BoxHud() {
        override val drawsUnderChat: Boolean get() = true
    }

    class DrawsItselfHud : BoxHud(), LegacyHudMarker {
        var heldVisible = false
        override fun drawsWhileHidden(): Boolean = heldVisible
    }

    class ChatHud : BoxHud() {
        override val isChatWindow: Boolean get() = true
    }

    private val huds = ArrayList<Hud>()

    private fun <T : Hud> place(hud: T, x: Float, size: Float): T {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        hud.staticWidth = true
        hud.staticW = size
        hud.staticH = size
        hud.renderedW = size
        hud.renderedH = size
        hud.setAbsolutePosition(x, x)
        huds.add(hud)
        HudManager.activeInstances.add(hud)
        return hud
    }

    private fun collect() {
        HudManager.inWorld = true
        val collect = HudManager::class.java.getDeclaredMethod("collectFrameOrder")
        collect.isAccessible = true
        collect.invoke(HudManager)
    }

    private fun drawOrder(): List<Hud> {
        collect()
        val order = HudManager::class.java.getDeclaredField("frameOrder")
        order.isAccessible = true
        return (order.get(HudManager) as List<*>).filterIsInstance<Hud>().filter { it in huds }
    }

    @AfterEach
    fun removeHuds() {
        HudManager.activeInstances.removeAll(huds)
        val groups = HudManager::class.java.getDeclaredField("frameGroups")
        groups.isAccessible = true
        groups.set(HudManager, emptyList<HudBackgroundMerge.Group>())
        val key = HudManager::class.java.getDeclaredField("lastMergeKey")
        key.isAccessible = true
        key.set(HudManager, null)
        HudManager.inWorld = false
    }

    @Test
    fun higherValueIsDrawnOverTheAutomaticOrder() {
        val inner = place(BoxHud(), 20f, 20f)
        val outer = place(BoxHud(), 10f, 100f)
        assertEquals(Arrays.asList<Hud>(outer, inner), drawOrder(), "setup: a HUD inside another is drawn over it")

        outer.zOrder = 1
        assertEquals(Arrays.asList<Hud>(inner, outer), drawOrder())
        assertEquals(Arrays.asList<Hud>(inner, outer), HudManager.pointerOrder().filter { it in huds })
        assertEquals(Arrays.asList<Hud>(inner, outer), HudManager.zOrderedInstances().filter { it in huds })

        inner.zOrder = 1
        assertEquals(Arrays.asList<Hud>(outer, inner), drawOrder())
        assertEquals(Arrays.asList<Hud>(outer, inner), HudManager.pointerOrder().filter { it in huds })
    }

    @Test
    fun chatWindowDecidesWhichHudsAreBehindChat() {
        val plain = place(BoxHud(), 10f, 20f)
        val under = place(UnderChatHud(), 50f, 20f)
        collect()
        assertFalse(plain.frameUnderChat)
        assertTrue(under.frameUnderChat, "a HUD level with chat keeps its own choice")

        plain.zOrder = -1
        under.zOrder = 1
        collect()
        assertTrue(plain.frameUnderChat)
        assertFalse(under.frameUnderChat)

        val chat = place(ChatHud(), 100f, 20f)
        chat.zOrder = 2
        collect()
        assertTrue(under.frameUnderChat)
        chat.zOrder = -2
        collect()
        assertFalse(plain.frameUnderChat)
    }

    @Test
    fun hudWhichDrawsItselfGoesBehindChat() {
        val hud = place(DrawsItselfHud(), 10f, 20f)
        collect()
        assertFalse(hud.frameUnderChat)
        hud.zOrder = -1
        collect()
        assertTrue(hud.frameUnderChat)
        hud.hidden = true
        collect()
        assertFalse(hud.frameUnderChat)
        hud.heldVisible = true
        collect()
        assertTrue(hud.frameUnderChat, "a hidden HUD which is shown for now keeps its place")
    }

    @Test
    fun copyKeepsItsPlace() {
        val hud = place(BoxHud(), 10f, 20f)
        hud.zOrder = 3
        assertEquals(3, hud.clone().zOrder)
    }

    @Test
    fun hudWhichDrawsItselfIsClickedWhereItIsDrawn() {
        val low = place(BoxHud(), 10f, 100f)
        val high = place(BoxHud(), 10f, 100f)
        val legacy = place(DrawsItselfHud(), 10f, 100f)
        low.isVisible.value = true
        high.isVisible.value = true
        high.zOrder = 2
        legacy.zOrder = 1
        assertEquals(Arrays.asList<Hud>(legacy, low, high), HudManager.pointerOrder().filter { it in huds })
        legacy.zOrder = 3
        assertEquals(Arrays.asList<Hud>(low, high, legacy), HudManager.pointerOrder().filter { it in huds })
        high.zOrder = 4
        assertEquals(Arrays.asList<Hud>(legacy, low, high), HudManager.pointerOrder().filter { it in huds })
    }

    @Test
    fun hudsWhichDrawThemselvesAreClickedInTheOrderTheyWereAdded() {
        val inner = place(DrawsItselfHud(), 20f, 20f)
        val outer = place(DrawsItselfHud(), 10f, 100f)
        assertEquals(Arrays.asList<Hud>(inner, outer), HudManager.pointerOrder().filter { it in huds })
    }

    @Test
    fun leftoverBackgroundStaysOverLowerHudsWhichDrawThemselves() {
        val first = place(BoxHud(), 100f, 40f)
        val second = place(BoxHud(), 100f, 40f)
        second.setAbsolutePosition(100f, 140f)
        first.zOrder = 2
        second.zOrder = 2
        fusedHuds()
        val levels = HudManager::class.java.getDeclaredMethod("updateGroupLevels")
        levels.isAccessible = true
        levels.invoke(HudManager)
        first.isVisible.value = false
        second.isVisible.value = false
        assertEquals(2, HudManager.topComposeZOrder(HudManager.LAYER_ALL))
    }

    @Test
    fun orderDoesNotChangeWhichHudAFusedShapeFollows() {
        val first = place(BoxHud(), 100f, 40f)
        val second = place(BoxHud(), 100f, 40f)
        second.setAbsolutePosition(100f, 140f)
        assertEquals(Arrays.asList<Hud>(first, second), fusedHuds())
        first.zOrder = 1
        assertEquals(Arrays.asList<Hud>(second, first), drawOrder())
        assertEquals(Arrays.asList<Hud>(first, second), fusedHuds())
    }

    @Test
    fun fusedShapeFollowsAVisibleHudBeforeAHiddenOne() {
        val hidden = place(BoxHud(), 100f, 40f)
        val visible = place(BoxHud(), 100f, 40f)
        visible.setAbsolutePosition(100f, 140f)
        hidden.keepBgWhenHidden = true
        hidden.hidden = true
        assertEquals(Arrays.asList<Hud>(visible, hidden), fusedHuds())
        visible.zOrder = 1
        assertEquals(Arrays.asList<Hud>(visible, hidden), fusedHuds())
    }

    private fun fusedHuds(): List<Hud> {
        val float = Float::class.javaPrimitiveType
        val update = HudManager::class.java.getDeclaredMethod("updateBackgroundGroups", List::class.java, float, float, float)
        update.isAccessible = true
        collect()
        val order = HudManager::class.java.getDeclaredField("layoutOrder")
        order.isAccessible = true
        update.invoke(HudManager, (order.get(HudManager) as List<*>).filter { it in huds }, 960f, 540f, 1f)
        val groups = HudManager::class.java.getDeclaredField("frameGroups")
        groups.isAccessible = true
        return (groups.get(HudManager) as List<*>).filterIsInstance<HudBackgroundMerge.Group>().single().huds
    }

    @Test
    fun extremeValuesLeaveRoomToMoveOtherHuds() {
        val hud = place(BoxHud(), 10f, 20f)
        hud.zOrder = Int.MAX_VALUE
        assertEquals(MAX_Z_ORDER, hud.zOrder)
        hud.zOrder = Int.MIN_VALUE
        assertEquals(-MAX_Z_ORDER, hud.zOrder)
    }
}
