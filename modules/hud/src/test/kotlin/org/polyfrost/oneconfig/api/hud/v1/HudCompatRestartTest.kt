package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshotStore
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import java.util.Collections

class HudCompatRestartTest {

    class ExternalBar {
        var fx: Float = 100f / 960f
        var fy: Float = 200f / 540f
        var w: Float = 80f
        var h: Float = 10f
        var savedFx: Float = fx
        var savedFy: Float = fy
        var saves: Int = 0

        fun save() { savedFx = fx; savedFy = fy; saves++ }
        fun restoreFromDisk() { fx = savedFx; fy = savedFy }
    }

    class BarWrapper(
        val bar: ExternalBar,
        override var id: String = "restart_compat_bar",
    ) : OneConfigHudWrapper {
        var ready: Boolean = true
        var positionWrites: Int = 0

        override val placementReady: Boolean
            get() = ready

        override var name: String
            get() = "Restart Bar"
            set(s) {}
        override val modId: String
            get() = "fakemod"

        override var x: Float
            get() = if (ready) bar.fx * HudManager.guiScreenWidth else 0f
            set(v) { positionWrites++; if (ready) bar.fx = v / HudManager.guiScreenWidth }
        override var y: Float
            get() = if (ready) bar.fy * HudManager.guiScreenHeight else 0f
            set(v) { positionWrites++; if (ready) bar.fy = v / HudManager.guiScreenHeight }

        override var scale: Float
            get() = 1f
            set(v) {}

        override var scaledWidth: Float
            get() = bar.w
            set(v) { bar.w = v }
        override var scaledHeight: Float
            get() = bar.h
            set(v) {}

        override var hidden: Boolean
            get() = false
            set(h) {}
        override val supportsScale: Boolean
            get() = false
        override val resizeAxes: HudResize
            get() = HudResize.Width
        override fun onDragStart() {}
        override fun onDragEnd() {}
        override fun linkedProperties(): List<Property<*>> = Collections.emptyList<Property<*>>()
        override fun save() { bar.save() }
    }

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        ConfigManager.openProfile("")
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
    }

    @Test
    fun droppingAHudInTheEditorCapturesItsPlacementIntoTheStore() {
        val bar = ExternalBar()
        BarWrapper(bar, "dragged_compat_bar").register()
        val hud = compatInstance()

        hud.setAbsolutePosition(320f, 180f)
        hud.onEditorDragEnd()

        val f = CompatSnapshots::class.java.getDeclaredField("store")
        f.isAccessible = true
        val store = f.get(CompatSnapshots.INSTANCE)
        val load = store.javaClass.getMethod("load", String::class.java)
        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST") val snap = load.invoke(store, ConfigManager.activeProfile()) as Map<String, Map<String, Any>>
        val values = requireNotNull(snap[hud.tree.id])

        assertEquals(320f, (values["oc_compat_x"] as Number).toFloat(), 0.5f,
                "dropping a compat hud must write its live position into the placement store")
        assertEquals(180f, (values["oc_compat_y"] as Number).toFloat(), 0.5f,
                "dropping a compat hud must write its live position into the placement store")

        removeCompatInstances()
    }

    @Test
    fun draggingAHudWhoseSavedPlacementWasNeverAppliedSavesTheNewOne() {
        val store = CompatSnapshots::class.java.getDeclaredField("store").also { it.isAccessible = true }.get(CompatSnapshots.INSTANCE) as CompatSnapshotStore
        // snapshots stay on disk between test runs
        val id = "unapplied_compat_bar_" + System.nanoTime()
        store.putValue(ConfigManager.activeProfile(), "huds/$id", "oc_compat_x", 320f)
        val wrapper = BarWrapper(ExternalBar(), id)
        wrapper.ready = false
        wrapper.register()
        wrapper.ready = true
        val hud = compatInstance()

        hud.setAbsolutePosition(420f, 180f)
        hud.onEditorDragEnd()

        val saved = store.getValue(ConfigManager.activeProfile(), "huds/$id", "oc_compat_x") as Number
        assertEquals(420f, saved.toFloat(), 0.5f)

        removeCompatInstances()
    }

    @Test
    fun wrappedHudPositionSurvivesRestart() {
        val bar = ExternalBar()

        BarWrapper(bar).register()
        val hud = compatInstance()

        hud.setAbsolutePosition(300f, 150f)
        assertEquals(300f, hud.x, 0.5f)
        bar.save()
        ConfigManager.active().saveAll()

        removeCompatInstances()
        ConfigManager.active().unregister("huds/restart_compat_bar")
        wipeCompatMemory()
        bar.restoreFromDisk()
        BarWrapper(bar).register()
        val again = compatInstance()

        assertEquals(300f, again.x, 0.5f, "compat hud X must survive a restart")
        assertEquals(150f, again.y, 0.5f, "compat hud Y must survive a restart")

        removeCompatInstances()
    }

    @Test
    fun unreadyWrapperIsNeitherCapturedNorApplied() {
        val bar = ExternalBar()

        val first = BarWrapper(bar, "unready_compat_bar")
        first.ready = false
        first.register()
        first.ready = true
        compatInstance().setAbsolutePosition(300f, 150f)
        bar.save()

        removeCompatInstances()
        ConfigManager.active().unregister("huds/unready_compat_bar")
        wipeCompatMemory()
        bar.restoreFromDisk()

        val boot = BarWrapper(bar, "unready_compat_bar")
        boot.ready = false
        boot.register()
        assertEquals(0, boot.positionWrites,
                "the snapshot must not push boot-time placeholder zeroes back into the mod (issue #985)")

        boot.ready = true
        assertEquals(300f, compatInstance().x, 0.5f,
                "the mod's own restored position must survive the unready registration")
        assertEquals(150f, compatInstance().y, 0.5f,
                "the mod's own restored position must survive the unready registration")

        removeCompatInstances()
    }

    private companion object {

        private fun compatInstance(): Hud {
            for (h in HudManager.activeInstances) {
                if (h is LegacyHudMarker) return h
            }
            throw AssertionError("compat hud missing from activeInstances")
        }

        private fun removeCompatInstances() {
            HudManager.activeInstances.removeIf { h -> h is LegacyHudMarker }
        }

        private fun wipeCompatMemory() {
            val inst = CompatSnapshots.INSTANCE
            for (name in arrayOf("known", "defaults", "seen")) {
                val f = CompatSnapshots::class.java.getDeclaredField(name)
                f.isAccessible = true
                val v = f.get(inst)
                if (v is MutableMap<*, *>) v.clear()
                else if (v is MutableSet<*>) v.clear()
            }
        }
    }
}
