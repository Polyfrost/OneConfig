package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.derivedStateOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import java.util.Collections

class HudCompatRegressionTest {

    open class FakeBarWrapper : OneConfigHudWrapper {
        var barX: Float = 100f
        var barY: Float = 200f
        var barW: Float = 80f
        var barH: Float = 10f
        var detaches: Int = 0

        override var id: String
            get() = "fake_compat_bar"
            set(s) { }
        override var name: String
            get() = "Fake Bar"
            set(s) { }
        override val modId: String
            get() = "fakemod"

        override var x: Float
            get() = barX
            set(v) { detaches++; barX = v }
        override var y: Float
            get() = barY
            set(v) { barY = v }

        override var scale: Float
            get() = 1f
            set(v) { }

        override var scaledWidth: Float
            get() = barW
            set(v) { barW = v }
        override var scaledHeight: Float
            get() = barH
            set(v) { }

        override var hidden: Boolean
            get() = false
            set(h) { }
        override val supportsScale: Boolean
            get() = false
        override val resizeAxes: HudResize
            get() = HudResize.Width
        override fun onDragStart() { }
        override fun onDragEnd() { }
        override fun linkedProperties(): List<Property<*>> = Collections.emptyList<Property<*>>()
        override fun save() { }
    }

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        ConfigManager.openProfile("")
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.layoutRefWidth = 0f
        HudManager.layoutRefHeight = 0f
    }

    @Test
    fun compatHudSurvivesRegistrationMigrationAndMoves() {
        val wrapper = FakeBarWrapper()
        wrapper.register()
        val hud = findCompat()

        assertEquals(100f, wrapper.barX, 0.001f, "registration must not move the external bar")
        assertEquals(200f, wrapper.barY, 0.001f, "registration must not move the external bar")
        assertEquals(100f, hud.x, 0.001f, "hud.x must read through to the wrapper")
        assertEquals(200f, hud.y, 0.001f, "hud.y must read through to the wrapper")

        migrate(960f, 540f)
        assertEquals(100f, wrapper.barX, 0.001f, "migratePositions must not touch a compat hud")
        assertEquals(200f, wrapper.barY, 0.001f, "migratePositions must not touch a compat hud")

        hud.setAbsolutePosition(300f, 150f)
        assertEquals(300f, wrapper.barX, 0.001f, "editor move must land on the external bar")
        assertEquals(150f, wrapper.barY, 0.001f, "editor move must land on the external bar")
        assertEquals(300f, hud.x, 0.001f)
        assertEquals(150f, hud.y, 0.001f)

        migrate(1200f, 600f)
        assertEquals(300f, wrapper.barX, 0.001f, "redimension migration must not touch a compat hud")
        assertEquals(150f, wrapper.barY, 0.001f, "redimension migration must not touch a compat hud")

        HudManager.activeInstances.remove(hud)
    }

    class CountingWrapper(override var id: String) : FakeBarWrapper() {
        var reads: Int = 0

        override var x: Float
            get() { reads++; return super.x }
            set(value) {
                super.x = value
            }
        override var y: Float
            get() { reads++; return super.y }
            set(value) {
                super.y = value
            }
        override var scaledWidth: Float
            get() { reads++; return super.scaledWidth }
            set(value) {
                super.scaledWidth = value
            }
        override var scaledHeight: Float
            get() { reads++; return super.scaledHeight }
            set(value) {
                super.scaledHeight = value
            }
        override var hidden: Boolean
            get() { reads++; return false }
            set(value) {
                super.hidden = value
            }
    }

    @Test
    fun framePassDoesNotReadCompatHuds() {
        // two of them so the z-order pass has something to sort
        val a = CountingWrapper("fake_compat_a")
        val b = CountingWrapper("fake_compat_b")
        a.register()
        b.register()
        a.reads = 0
        b.reads = 0
        try {
            val collect = HudManager::class.java.getDeclaredMethod("collectFrameOrder")
            collect.isAccessible = true
            collect.invoke(HudManager)
            assertEquals(0, a.reads + b.reads, "the per-frame HUD pass must not go through compat wrappers")
        } finally {
            HudManager.activeInstances.removeIf { h -> h is LegacyHudMarker }
        }
    }

    @Test
    fun composeSeesCompatHudsMoveAndResize() {
        val wrapper = FakeBarWrapper()
        wrapper.register()
        val hud = findCompat()
        try {
            val box = derivedStateOf { listOf(hud.x, hud.y, hud.scaledWidth) }
            val width = wrapper.barW
            assertEquals(listOf(100f, 200f, width), box.value)

            hud.x = 110f
            assertEquals(listOf(110f, 200f, width), box.value, "a nudge in the editor must reach Compose")
            hud.applyEditorWidth(width + 5f)
            assertEquals(listOf(110f, 200f, width + 5f), box.value, "a resize in the editor must reach Compose")

            wrapper.barY = 210f
            wrapper.barW = width + 20f
            HudManager.pollCompatGeometry()
            assertEquals(listOf(110f, 210f, width + 20f), box.value, "a change by the other mod must reach Compose")
        } finally {
            HudManager.activeInstances.remove(hud)
        }
    }

    private companion object {

        private fun findCompat(): Hud {
            for (h in HudManager.activeInstances) {
                if (h is LegacyHudMarker) return h
            }
            throw AssertionError("compat hud not registered into activeInstances")
        }

        private fun migrate(w: Float, h: Float) {
            val m = HudManager::class.java.getDeclaredMethod("migratePositions", Float::class.java, Float::class.java)
            m.isAccessible = true
            m.invoke(HudManager, w, h)
        }
    }
}
