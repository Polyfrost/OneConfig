package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform
import org.polyfrost.oneconfig.api.platform.v1.Options
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import java.lang.reflect.Field
import java.lang.reflect.Proxy
import java.nio.file.Files
import java.nio.file.Path
import java.util.stream.Collectors
import kotlin.Pair

class HudPositionMigrationTest {
    class MigHud : TextHud("mig-hud", "Mig Hud", Hud.Category.INFO, "", "") {
        override fun showByDefault(): Boolean = true
        public override fun getText(): String = "hi"
        override fun defaultPosition(): Pair<Float, Float>? = default ?: super.defaultPosition()

        companion object {
            var default: Pair<Float, Float>? = null
        }
    }

    class AnchorHud : TextHud("anchor-hud", "Anchor Hud", Hud.Category.INFO, "", "") {
        override fun showByDefault(): Boolean = true
        public override fun getText(): String = "target"
        override fun minimumSize(): Pair<Float, Float> {
            val base = super.minimumSize()
            return Pair<Float, Float>(base.first + extraMinW, base.second)
        }

        companion object {
            var extraMinW: Float = 0f
        }
    }

    private var savedGuiOpen: Boolean = false

    @AfterEach
    fun restoreGuiOpen() {
        HudManager.isGuiScreenOpen = savedGuiOpen
    }

    @BeforeEach
    fun setUp() {
        savedGuiOpen = HudManager.isGuiScreenOpen
        ConfigManager.active()
        ConfigManager.openProfile("")
        if (!registered) {
            HudManager.register(MigHud())
            HudManager.register(AnchorHud())
            registered = true
        }
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        resetManager()
    }

    @Test
    fun oldSchemaPositionsAreDetectedAndConverted() {
        HudManager.initialize()
        ConfigManager.active().saveAll()

        val file = hudFile()
        val lines = Files.readAllLines(file)
        val out = ArrayList<String>()
        for (line in lines) {
            val t = line.trim { it <= ' ' }
            // emulate a config written before POS_SCHEMA existed
            if (t.startsWith("posSchema:") || t.startsWith("layoutRefW:") || t.startsWith("layoutRefH:") || t.startsWith("layoutRefGuiScale:")) continue
            if (t.startsWith("relativeX:")) { out.add("relativeX: 0.5"); continue }
            if (t.startsWith("relativeY:")) { out.add("relativeY: 0.25"); continue }
            out.add(line)
        }
        Files.write(file, out)
        System.out.println("=== rewritten old-schema file ===")
        System.out.println(out.joinToString("\n"))

        relaunch()

        val hud = HudManager.getHudsOfType(MigHud::class.java)[0]
        System.out.println("AFTER LOAD posSchema=" + hud.posSchema +
                " relativeX=" + hud.relativeX + " relativeY=" + hud.relativeY)

        assertEquals(0, hud.posSchema, "an old config must be detected as pre-schema")
        assertEquals(0.5f, hud.relativeX, 0.001f, "the raw fraction must survive load unconverted")

        val m = HudManager::class.java.getDeclaredMethod("migratePositions", Float::class.java, Float::class.java)
        m.isAccessible = true
        m.invoke(HudManager, 1200f, 600f)

        System.out.println("AFTER MIGRATE posSchema=" + hud.posSchema +
                " relativeX=" + hud.relativeX + " relativeY=" + hud.relativeY)

        assertEquals(2, hud.posSchema, "migration must stamp the current schema")
        assertEquals(200f, hud.relativeX, 0.001f, "0.5 of a 400px grid cell is 200px")
        assertEquals(50f, hud.relativeY, 0.001f, "0.25 of a 200px grid cell is 50px")
        assertTrue(HudManager.layoutRefWidth > 0f, "migration must record the window it converted at")
    }

    @OptIn(ExperimentalOneConfigUiApi::class) // checking for the default position is still experimental
    @Test
    fun schemaOneFixedSizeHudIsConvertedToFixedUnits() {
        HudManager.initialize()
        val hud = HudManager.getHudsOfType(MigHud::class.java)[0]
        val compat = Platform::class.java.getDeclaredField("compatibilityPlatform")
        compat.isAccessible = true
        val saved = compat.get(null)
        var gui = 2f
        val options = object : Options {
            override val guiScale: Float get() = gui
        }
        compat.set(
            null,
            Proxy.newProxyInstance(CompatibilityPlatform::class.java.classLoader, arrayOf(CompatibilityPlatform::class.java)) { _, method, _ ->
                if (method.name == "options") options else null
            },
        )
        try {
            hud.clearAnchor()
            hud.posSchema = 1
            hud.useGuiScale = false
            hud.fixedGuiScale = 3f
            hud.section = Section.TopLeft
            hud.relativeX = 150f
            hud.relativeY = 60f
            hud.anchorOffsetX = 30f
            val treeField = findField(hud.javaClass, "tree")
            treeField.isAccessible = true
            val tree = treeField.get(hud) as Tree
            MigHud.default = Pair(150f, 60f)

            val m = HudManager::class.java.getDeclaredMethod("migratePositions", Float::class.java, Float::class.java)
            m.isAccessible = true
            m.invoke(HudManager, 960f, 540f)

            assertEquals(2, hud.posSchema)
            assertEquals(100f, hud.relativeX, 0.001f)
            assertEquals(20f, hud.anchorOffsetX, 0.001f)

            hud.changeGuiScaleMode { hud.useGuiScale = true }
            assertEquals(150f, hud.relativeX, 0.001f)
            assertTrue(hud.isAtDefaultPosition, "stored defaults must follow a change of units")

            fun migrated(fixed: Float, refW: Float, refH: Float, atGui: Float, screenW: Float, screenH: Float): Float {
                gui = atGui
                hud.posSchema = 1
                hud.useGuiScale = false
                hud.fixedGuiScale = fixed
                hud.relativeX = 150f
                HudManager.layoutRefWidth = refW
                HudManager.layoutRefHeight = refH
                m.invoke(HudManager, screenW, screenH)
                assertEquals(2, hud.posSchema)
                return hud.relativeX
            }
            assertEquals(450f, migrated(1f, 640f, 360f, 3f, 480f, 270f), 0.001f, "another window at the same GUI scale must not move the HUD")
            assertEquals(450f, migrated(1f, 640f, 360f, 2f, 960f, 540f), 0.001f, "the same window was arranged at GUI scale 3")
            assertEquals(100f, migrated(3f, 960f, 540f, 3f, 640f, 360f), 0.001f, "the same window was arranged at GUI scale 2")
            assertEquals(2f, HudManager.layoutRefGuiScale)
            gui = 2f
            hud.useGuiScale = true
            hud.relativeX = 150f

            setFollowGuiScale(hud, false)
            gui = 1f
            setFollowGuiScale(hud, true)
            assertEquals(150f, defaultX(tree), 0.001f, "defaults must not compound across toggles")

            gui = 3f
            hud.relativeX = 150f
            hud.fixedGuiScale = 1f
            hud.configId = "scale-test"
            HudStyles.applyToAll("scale-test") { it.useGuiScale = false }
            assertEquals(150f, hud.relativeX * hud.positionScale, 0.001f, "a mod that switches the mode itself must not move the HUD")
            HudStyles.applyToAll("scale-test") { it.useGuiScale = true }
            assertEquals(150f, hud.relativeX, 0.001f)
        } finally {
            MigHud.default = null
            hud.useGuiScale = true
            hud.anchorOffsetX = 0f
            ConfigManager.active().saveAll()
            compat.set(null, saved)
        }
    }

    @Test
    fun schemaOneHudKeepsTheSizeItsLayoutWasArrangedAt() {
        HudManager.initialize()
        val hud = HudManager.getHudsOfType(MigHud::class.java)[0]
        for (active in HudManager.activeInstances) active.posSchema = 1
        hud.useGuiScale = true
        hud.relativeX = 150f
        hud.relativeY = 60f
        HudManager.layoutRefWidth = 960f
        HudManager.layoutRefHeight = 540f

        val m = HudManager::class.java.getDeclaredMethod("migratePositions", Float::class.java, Float::class.java)
        m.isAccessible = true
        m.invoke(HudManager, 480f, 270f)

        assertEquals(2, hud.posSchema)
        assertEquals(150f, hud.relativeX, 0.001f)
        assertEquals(60f, hud.relativeY, 0.001f)
        assertEquals(960f, HudManager.layoutRefWidth)
        assertEquals(540f, HudManager.layoutRefHeight)
    }

    @Test
    fun aTinyWindowDoesNotCrushStoredPositions() {
        HudManager.initialize()

        val hud = HudManager.getHudsOfType(MigHud::class.java)[0]
        hud.section = Section.TopLeft

        HudManager.guiScreenWidth = 200f
        HudManager.guiScreenHeight = 120f

        HudManager.systemReposition = true
        try {
            hud.x = 900f
            hud.y = 500f
        } finally {
            HudManager.systemReposition = false
        }
        assertEquals(900f, hud.relativeX, 0.001f,
                "a system reposition must not clamp the stored position to the shrunken window")
        assertEquals(500f, hud.relativeY, 0.001f,
                "a system reposition must not clamp the stored position to the shrunken window")

        hud.x = 900f
        assertEquals(400f, hud.relativeX, 0.001f,
                "a user drag must still be clamped to the live window")
    }

    @Test
    fun capturingDefaultsDoesNotMoveAnAnchoredHud() {
        HudManager.initialize()

        val hud = HudManager.getHudsOfType(MigHud::class.java)[0]
        val target = HudManager.getHudsOfType(AnchorHud::class.java)[0]

        target.setAbsolutePosition(300f, 200f)
        hud.setAbsolutePosition(500f, 250f)
        hud.anchorTo(target, HudAnchor.Right, HudAnchor.Left)

        val offX = hud.anchorOffsetX
        val offY = hud.anchorOffsetY
        val x = hud.x
        val y = hud.y

        hud.capturePositionDefaults()

        assertEquals(offX, hud.anchorOffsetX, 0.001f,
                "capturing defaults must not rewrite the anchor offset")
        assertEquals(offY, hud.anchorOffsetY, 0.001f,
                "capturing defaults must not rewrite the anchor offset")
        assertEquals(x, hud.x, 0.001f, "capturing defaults must not move the HUD")
        assertEquals(y, hud.y, 0.001f, "capturing defaults must not move the HUD")
    }

    @Test
    fun cachedPositionFollowsAnchorTarget() {
        HudManager.initialize()
        HudManager.isGuiScreenOpen = false

        val hud = HudManager.getHudsOfType(MigHud::class.java)[0]
        val target = HudManager.getHudsOfType(AnchorHud::class.java)[0]
        target.setAbsolutePosition(300f, 200f)
        hud.anchorTo(target, HudAnchor.Right, HudAnchor.Left)
        assertEquals(hud.x, hud.frameX, 0.001f)

        target.setAbsolutePosition(100f, 50f)
        assertEquals(hud.x, hud.frameX, 0.001f, "moving the target must refresh the anchored HUD's cached x")
        assertEquals(hud.y, hud.frameY, 0.001f, "moving the target must refresh the anchored HUD's cached y")
    }

    @Test
    fun cachedPositionFollowsSwappedAnchorTarget() {
        HudManager.initialize()
        HudManager.isGuiScreenOpen = false
        val stranger = MigHud()

        val hud = HudManager.getHudsOfType(MigHud::class.java)[0]
        val target = HudManager.getHudsOfType(AnchorHud::class.java)[0]
        target.setAbsolutePosition(300f, 200f)
        hud.anchorTo(target, HudAnchor.Right, HudAnchor.Left)
        target.setAbsolutePosition(100f, 50f)
        val anchored = hud.frameX

        val active = HudManager.activeInstances
        active.remove(target)
        active.add(stranger)
        HudManager.instancesRevision.intValue = HudManager.instancesRevision.intValue + 1

        assertNotEquals(anchored, hud.x, 0.001f, "losing the target must move the HUD")
        assertEquals(hud.x, hud.frameX, 0.001f, "swapping a HUD out must refresh the cached x")
    }

    @Test
    fun cachedPositionFollowsAnchorTargetMinimumSize() {
        HudManager.initialize()
        HudManager.isGuiScreenOpen = false

        val hud = HudManager.getHudsOfType(MigHud::class.java)[0]
        val target = HudManager.getHudsOfType(AnchorHud::class.java)[0]
        target.setAbsolutePosition(100f, 200f)
        hud.anchorTo(target, HudAnchor.Right, HudAnchor.Left)
        val before = hud.frameX
        assertEquals(hud.x, before, 0.001f)

        val frameId = HudManager::class.java.getDeclaredField("frameId")
        frameId.isAccessible = true
        try {
            AnchorHud.extraMinW = 400f
            frameId.setLong(HudManager, frameId.getLong(HudManager) + 1)
            val framed = hud.frameX
            assertNotEquals(before, framed, 0.001f, "the target grew so the anchored HUD must move")
            assertEquals(hud.x, framed, 0.001f, "a target's minimum size change must refresh the cached x")
        } finally {
            AnchorHud.extraMinW = 0f
        }
    }

    @Test
    fun fixedSizeOffsetKeepsPixelsAtEveryGuiScale() {
        val fixed = 3f
        for (i in 0..400) {
            val relative = i * 0.25f
            val pixels = Math.round(relative * fixed).toFloat()
            for (gui in 1..4) {
                assertEquals(pixels, fixedSectionOffset(relative, fixed, gui.toFloat()) * gui, 0.001f, "relative $relative at gui $gui")
            }
        }
    }

    private companion object {

        private var registered = false

        private fun setFollowGuiScale(hud: Hud, follow: Boolean) {
            hud.changeGuiScaleMode {
                if (!follow) hud.fixedGuiScale = Platform.compatibility().options().guiScale
                hud.useGuiScale = follow
            }
        }

        private fun defaultX(tree: Tree): Float = (tree.getProp("relativeX")?.getMetadata<Any?>("default") as Number).toFloat()

        private fun resetManager() {
            HudManager.activeInstances.clear()
            set("registryTree", null)
            set("init", false)
            for (p in ArrayList<Hud>(HudManager.providers())) {
                val f = findField(p.javaClass, "tree")
                f.isAccessible = true
                f.set(p, null)
            }
        }

        private fun set(name: String, v: Any?) {
            val f = HudManager::class.java.getDeclaredField(name)
            f.isAccessible = true
            f.set(HudManager, v)
        }

        private fun relaunch() {
            resetManager()
            HudManager.initialize()
        }

        private fun findField(cls: Class<*>, name: String): Field {
            var c: Class<*>? = cls
            while (c != null) {
                try {
                    return c.getDeclaredField(name)
                } catch (_: NoSuchFieldException) {
                    // keep looking in the superclass
                }
                c = c.superclass
            }
            throw NoSuchFieldException(name + " not found on " + cls)
        }

        private fun hudFile(): Path {
            val folder = ConfigManager.active().folder.resolve("huds")
            Files.walk(folder).use { s ->
                val hits = s.filter(Files::isRegularFile)
                        .filter { p -> p.fileName.toString().contains("mig-hud") }
                        .collect(Collectors.toList<Path>())
                assertEquals(1, hits.size, "expected exactly one saved mig-hud config")
                return hits[0]
            }
        }
    }
}
