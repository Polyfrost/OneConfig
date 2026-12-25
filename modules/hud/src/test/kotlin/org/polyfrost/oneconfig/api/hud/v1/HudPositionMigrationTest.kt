package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import java.lang.reflect.Field
import java.nio.file.Files
import java.nio.file.Path
import java.util.stream.Collectors
import kotlin.Pair

class HudPositionMigrationTest {
    class MigHud : TextHud("mig-hud", "Mig Hud", Hud.Category.INFO, "", "") {
        override fun showByDefault(): Boolean = true
        public override fun getText(): String = "hi"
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
            if (t.startsWith("posSchema:") || t.startsWith("layoutRefW:") || t.startsWith("layoutRefH:")) continue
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

        assertEquals(1, hud.posSchema, "migration must stamp the current schema")
        assertEquals(200f, hud.relativeX, 0.001f, "0.5 of a 400px grid cell is 200px")
        assertEquals(50f, hud.relativeY, 0.001f, "0.25 of a 200px grid cell is 50px")
        assertTrue(HudManager.layoutRefWidth > 0f, "migration must record the window it converted at")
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
    fun anchoringKeepsAClampedHudWhereItShows() {
        HudManager.initialize()

        val hud = HudManager.getHudsOfType(MigHud::class.java)[0]
        val target = HudManager.getHudsOfType(AnchorHud::class.java)[0]
        target.setAbsolutePosition(300f, 200f)
        hud.clearAnchor()
        hud.section = Section.TopLeft
        HudManager.systemReposition = true
        try {
            hud.x = -20f
            hud.y = -20f
        } finally {
            HudManager.systemReposition = false
        }
        val x = hud.x
        val y = hud.y
        assertTrue(x > -20f && y > -20f, "the stored position must be clamped on screen")

        hud.anchorTo(target, HudAnchor.Right, HudAnchor.Left)
        assertEquals(x, hud.x, 0.001f, "anchoring must not move the HUD")
        assertEquals(y, hud.y, 0.001f, "anchoring must not move the HUD")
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

    private companion object {

        private var registered = false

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
