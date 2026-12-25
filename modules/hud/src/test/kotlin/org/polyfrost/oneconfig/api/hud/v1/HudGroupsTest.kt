package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import java.lang.reflect.Field
import java.util.Arrays
import java.util.Collections
import kotlin.Pair
import kotlin.properties.Delegates

class HudGroupsTest {
    open class BoxHud(id: String) : TextHud(id, id, Hud.Category.INFO, "", "") {
        override fun showByDefault(): Boolean = true
        public override fun getText(): String = "box"
        override fun minimumSize(): Pair<Float, Float> = Pair<Float, Float>(40f, 10f)
    }

    class HudA : BoxHud("group-a")
    class HudB : BoxHud("group-b")
    class HudC : BoxHud("group-c")
    class DefaultOne : BoxHud("group-default-one")
    class DefaultTwo : BoxHud("group-default-two")
    class NoMergeHud : BoxHud("group-no-merge") {
        override fun showByDefault(): Boolean = false
        override fun canMergeBackground(): Boolean = false
    }

    class CollapsingHud : BoxHud("group-collapsing") {
        override fun collapsesWhenNotShown(): Boolean = true
    }

    class PresetSingle : BoxHud("group-preset-single") {
        override fun showByDefault(): Boolean = false
        override fun multipleInstancesAllowed(): Boolean = false
        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(100f, 50f)
        override fun setup() { super.setup(); textScaleInSetup = textScale }

        companion object {
            var textScaleInSetup: Float = 0f
        }
    }

    class PresetMulti : BoxHud("group-preset-multi") {
        override fun showByDefault(): Boolean = false
        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(200f, 50f)
    }

    class PresetMultiB : BoxHud("group-preset-multi-b") {
        override fun showByDefault(): Boolean = false
        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(100f, 50f)
    }

    class Undeletable : BoxHud("group-undeletable") {
        override fun showByDefault(): Boolean = false
        override fun multipleInstancesAllowed(): Boolean = false
        override fun deletable(): Boolean = false
        override fun remove() { removals++; }

        companion object {
            var removals: Int = 0
        }
    }

    class BrokenSetup : BoxHud("group-broken-setup") {
        override fun showByDefault(): Boolean = false
        override fun setup() = error("setup")
    }

    class OffOne : BoxHud("group-off-one") {
        override fun showByDefault(): Boolean = false
        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(2000f, 50f)
    }

    class OffTwo : BoxHud("group-off-two") {
        override fun showByDefault(): Boolean = false
        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(2100f, 50f)
    }

    class NeverRegistered : BoxHud("group-never-registered")

    class ArrangeOne : BoxHud("group-arrange-one") {
        override fun showByDefault(): Boolean = false
    }

    class ArrangeTwo : BoxHud("group-arrange-two") {
        override fun showByDefault(): Boolean = false
    }

    open class SlotBase : BoxHud {
        constructor(id: String) : super(id)
        constructor() : this("group-slot-base")
        override fun showByDefault(): Boolean = false
    }

    class SlotDerived : SlotBase("group-slot-derived")

    private val a: Hud by lazy { only(HudA::class.java) }
    private val b: Hud by lazy { only(HudB::class.java) }
    private val c: Hud by lazy { only(HudC::class.java) }

    // a varargs list of HUD classes makes a generic array
    @Suppress("UNCHECKED_CAST")
    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        ConfigManager.openProfile("")
        if (!registered) {
            HudManager.register(HudA(), HudB(), HudC(), DefaultOne(), DefaultTwo(), PresetSingle(), PresetMulti(), PresetMultiB(), ArrangeOne(), ArrangeTwo(), SlotBase(), SlotDerived(), OffOne(), OffTwo(), Undeletable(), BrokenSetup(), CollapsingHud(), NoMergeHud())
            HudGroups.registerPreset("test.recording", "Recording", Arrays.asList(HudB::class.java, HudA::class.java), null, null, null,
                    Collections.singletonList(HudPresetAction("record", "Record", { huds ->
                        received.clear()
                        received.addAll(huds)
                    })), null)
            HudGroups.registerPreset("test.arranged", "Arranged", Arrays.asList(ArrangeTwo::class.java, ArrangeOne::class.java), null, null, null,
                    Collections.singletonList(STACK), "stack")
            HudGroups.registerPreset("test.throwing", "Throwing", Arrays.asList(ArrangeTwo::class.java, ArrangeOne::class.java), null, null, null,
                    Collections.singletonList(HudPresetAction("boom", "Boom", { _ -> throw IllegalStateException("boom") })), "boom")
            HudGroups.registerPreset("test.slots", "Slots", Arrays.asList(SlotBase::class.java, SlotDerived::class.java), null, null, null,
                    Collections.singletonList(HudPresetAction("record", "Record", { huds ->
                        received.clear()
                        received.addAll(huds)
                    })), null)
            HudGroups.registerPreset(DEFAULT_ID, "Defaults", Arrays.asList(DefaultOne::class.java, DefaultTwo::class.java), null, null, null,
                    Collections.singletonList(STACK), "stack")
            multiPreset = HudGroups.registerPreset("test.preset.multi", "Multi", Arrays.asList(PresetMultiB::class.java, PresetMulti::class.java))
            offPreset = HudGroups.registerPreset("test.offscreen", "Off", Arrays.asList(OffOne::class.java, OffTwo::class.java))
            partialPreset = HudGroups.registerPreset("test.partial", "Partial", Arrays.asList(HudA::class.java, HudB::class.java, NeverRegistered::class.java))
            brokenPreset = HudGroups.registerPreset("test.broken", "Broken", Arrays.asList(Undeletable::class.java, BrokenSetup::class.java))
            preset = HudGroups.registerPreset(PRESET_ID, "Preset", Arrays.asList(PresetSingle::class.java, PresetMulti::class.java))
            HudGroups.registerDefault(DEFAULT_ID, "Defaults", DefaultOne::class.java, DefaultTwo::class.java)
            registered = true
        }
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        relaunch()
        for (hud in Arrays.asList(a, b, c)) {
            hud.groupPath = ""
            hud.clearAnchor()
            hud.customScale = 1f
            hud.customScale = 1f
            hud.locked = false
            hud.renderedW = 40f
            hud.renderedH = 10f
        }
        a.setAbsolutePosition(100f, 100f)
        b.setAbsolutePosition(140f, 100f)
        c.setAbsolutePosition(300f, 300f)
    }

    @Test
    fun groupingAndUngroupingTwoHuds() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        assertEquals(group, a.group)
        assertEquals(group, b.group)
        assertNull(c.group)
        assertEquals(2, group.huds.size)
        assertTrue(group.contains(a))
        assertFalse(group.contains(c))

        val box = requireNotNull(HudGroups.bounds(group.huds))
        assertEquals(100f, box[0], 0.001f, "the box starts at the leftmost HUD")
        assertEquals(80f, box[2], 0.001f, "the box spans both 40 wide HUDs sitting side by side")
        assertEquals(10f, box[3], 0.001f)

        HudGroups.ungroup(group)
        assertNull(a.group)
        assertNull(b.group)
        assertTrue(HudGroups.all().isEmpty() || !HudGroups.all().contains(group))
    }

    @Test
    fun groupingAGroupWithAHudNestsIt() {
        val inner = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        val outer = requireNotNull(HudGroups.group(Collections.singletonList(c), Collections.singletonList(inner)))
        assertNotNull(inner)
        assertNotNull(outer)

        val nested = requireNotNull(a.group)
        assertEquals(outer, nested.parent, "the old group now sits inside the new one")
        assertEquals(inner.id, nested.id, "a nested group keeps its id")
        assertEquals(outer, c.group)
        assertEquals(3, outer.huds.size)
        assertEquals(Collections.singletonList(nested), outer.subGroups)
        assertEquals(Collections.singletonList(c), outer.directHuds)
        assertEquals(outer, HudGroups.outermostOf(a))
        assertEquals(Arrays.asList(outer, nested), HudGroups.chainOf(a))

        HudGroups.ungroup(outer)
        assertEquals(inner, a.group, "ungrouping the outer group leaves the inner one intact")
        assertNull(c.group)
    }

    @Test
    fun groupingHudsInsideAGroupMakesASubGroup() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b, c)))
        val sub = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        assertEquals(group, sub.parent)
        assertEquals(group, c.group)
        assertEquals(3, group.huds.size)
    }

    @Test
    fun addingToAndRemovingFromAGroup() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        assertTrue(HudGroups.addTo(group, Collections.singletonList(c)))
        assertEquals(group, c.group)

        HudGroups.removeFromGroup(c)
        assertNull(c.group)

        val sub = requireNotNull(HudGroups.group(Collections.singletonList(a)))
        assertFalse(HudGroups.addTo(sub, Collections.emptyList<Hud>(), Collections.singletonList(group)),
                "a group cannot be put inside its own sub-group")
        assertEquals(group, sub.parent)
    }

    @Test
    fun movingAGroupOnlyMovesItsRoots() {
        b.anchorTo(a, HudAnchor.Right, HudAnchor.Left)
        val offsetX = b.anchorOffsetX
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))

        val roots = HudGroups.roots(group.huds)
        assertEquals(Collections.singletonList(a), roots, "the anchored HUD follows its parent")

        val starts = HashMap<Hud, Pair<Float, Float>>()
        for (hud in group.huds) starts[hud] = Pair<Float, Float>(hud.x, hud.y)
        HudGroups.moveFrom(group.huds, starts, 50f, 20f)

        assertEquals(150f, a.x, 0.001f)
        assertEquals(120f, a.y, 0.001f)
        assertEquals(190f, b.x, 0.001f, "the anchored HUD moves exactly once")
        assertEquals(120f, b.y, 0.001f)
        assertEquals(offsetX, b.anchorOffsetX, 0.001f, "moving the group keeps the anchor offset")
    }

    @Test
    fun movingAGroupAnchoredThroughAnOutsideHud() {
        c.setAbsolutePosition(100f, 120f)
        b.setAbsolutePosition(100f, 140f)
        c.anchorTo(a, HudAnchor.BottomLeft, HudAnchor.TopLeft)
        b.anchorTo(c, HudAnchor.BottomLeft, HudAnchor.TopLeft)
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))

        assertEquals(2, HudGroups.roots(group.huds).size, "b follows c, which is not being moved with the group")

        val starts = HashMap<Hud, Pair<Float, Float>>()
        for (hud in group.huds) starts[hud] = Pair<Float, Float>(hud.x, hud.y)
        HudGroups.moveFrom(group.huds, starts, 30f, 0f)

        assertEquals(130f, a.x, 0.001f)
        assertEquals(130f, c.x, 0.001f, "the outside HUD follows its anchor")
        assertEquals(130f, b.x, 0.001f, "b ends up moved once even though its parent moved too")
        assertEquals(140f, b.y, 0.001f)
    }

    @Test
    fun scalingAGroupScalesSizesAndGaps() {
        c.setAbsolutePosition(100f, 130f)
        b.anchorTo(a, HudAnchor.Right, HudAnchor.Left)
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b, c)))

        val scaling = HudGroups.scaling(group.huds, 100f, 100f)
        val used = scaling.apply(2f)
        assertEquals(2f, used, 0.001f)

        for (hud in group.huds) {
            assertEquals(2f, hud.customScale, 0.001f, "the group scales the value the corner handles change")
        }
        assertEquals(100f, a.x, 0.001f, "the pivot stays put")
        assertEquals(100f, a.y, 0.001f)
        assertEquals(80f, a.scaledWidth, 0.001f)
        assertEquals(180f, b.x, 0.001f, "the anchored HUD is still flush against the grown one")
        assertEquals(100f, c.x, 0.001f)
        assertEquals(160f, c.y, 0.001f, "the gap below the pivot doubles")

        val box = requireNotNull(HudGroups.bounds(group.huds))
        assertEquals(160f, box[2], 0.001f)
        assertEquals(80f, box[3], 0.001f)

        scaling.apply(1f)
        assertEquals(140f, b.x, 0.001f, "scaling back restores the starting layout")
        assertEquals(130f, c.y, 0.001f)
    }

    @Test
    fun scalingStopsAtTheScaleLimits() {
        val max = 4f
        val min = 0.25f
        a.customScale = 2f
        val scaling = HudGroups.scaling(Arrays.asList(a, b), 100f, 100f)
        assertEquals(max / 2f, scaling.maxFactor, 0.001f, "a is already at 2x so it reaches the limit first")
        assertEquals(max / 2f, scaling.apply(10f), 0.001f)
        assertEquals(max, a.customScale, 0.001f)
        assertEquals(max / 2f, b.customScale, 0.001f, "the group keeps its proportions at the limit")
        assertEquals(min, scaling.minFactor, 0.001f, "b at 1x reaches the lower limit first")
    }

    @Test
    fun groupScaleKeepsProportionsAndMatchEnforcesOne() {
        a.customScale = 4f
        b.customScale = 2f
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        assertEquals(4f, group.scale, 0.001f)
        assertFalse(group.uniformScale)

        HudGroups.setScale(group, 2f)
        assertEquals(2f, a.customScale, 0.001f)
        assertEquals(1f, b.customScale, 0.001f, "the ratio between them survives")

        HudGroups.matchScale(group, 2f)
        assertEquals(2f, b.customScale, 0.001f)
        assertTrue(group.uniformScale)
    }

    @Test
    fun groupScaleHoldsTheEdgeTheGroupSitsNearest() {
        a.setAbsolutePosition(460f, 500f)
        b.setAbsolutePosition(500f, 500f)
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))

        HudGroups.setScale(group, 2f)
        val box = requireNotNull(HudGroups.bounds(group.huds))
        assertEquals(510f, box[1] + box[3], 0.001f, "a group along the bottom keeps its bottom edge")
        assertEquals(500f, box[0] + box[2] / 2f, 0.001f, "and stays centred")
    }

    @Test
    fun aGroupIsOnlyLockedWhenEveryHudIs() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        a.locked = true
        assertFalse(group.locked, "one locked HUD does not hold the group")

        val starts = HashMap<Hud, Pair<Float, Float>>()
        for (hud in group.huds) starts[hud] = Pair<Float, Float>(hud.x, hud.y)
        HudGroups.moveFrom(group.huds, starts, 10f, 0f)
        assertEquals(110f, a.x, 0.001f, "the locked HUD moves with its group")

        HudGroups.setLocked(group, true)
        assertTrue(group.locked)
        HudGroups.setLocked(group, false)
        assertFalse(a.locked, "unlocking the group frees the HUD locked on its own too")
    }

    @Test
    fun looseHudsScaleThroughTheSameCodeAsAGroup() {
        a.customScale = 4f
        b.customScale = 2f
        val loose = Arrays.asList(a, b)
        assertEquals(4f, HudGroups.scaleOf(loose), 0.001f, "the biggest scale stands for the selection")
        assertFalse(HudGroups.hasUniformScale(loose))

        HudGroups.setScale(loose, 2f)
        assertEquals(2f, a.customScale, 0.001f)
        assertEquals(1f, b.customScale, 0.001f, "the ratio between them survives")

        HudGroups.matchScale(loose, 2f)
        assertEquals(2f, b.customScale, 0.001f)
        assertTrue(HudGroups.hasUniformScale(loose))
        assertEquals(1f, c.customScale, 0.001f, "a HUD outside the selection is left alone")
    }

    @Test
    fun groupScaleCodeDelegatesToTheLooseOverloads() {
        a.customScale = 4f
        b.customScale = 2f
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))

        assertEquals(HudGroups.scaleOf(group.huds), group.scale, 0.001f)
        assertEquals(HudGroups.hasUniformScale(group.huds), group.uniformScale)
        assertEquals(HudGroups.scaleRange(group.huds), HudGroups.scaleRange(group))
    }

    @Test
    fun looseScaleRangeStopsAtTheFirstHudToReachALimit() {
        val max = 4f
        a.customScale = 2f
        val loose = Arrays.asList(a, b)
        assertEquals(max, HudGroups.scaleRange(loose).endInclusive, 0.001f, "the biggest HUD reaches the limit first")
        assertEquals(2f, HudGroups.scaleOf(loose), 0.001f)
        assertTrue(HudGroups.scaleRange(loose).start < 2f)
    }

    @Test
    fun looseHudsLockTogether() {
        val loose = Arrays.asList(a, b)
        HudGroups.setLocked(loose, true)
        assertTrue(a.locked)
        assertTrue(b.locked)
        assertFalse(c.locked, "a HUD outside the selection stays free")
        HudGroups.setLocked(loose, false)
        assertFalse(a.locked)
        assertFalse(b.locked)
    }

    @Test
    fun hudsThatKeepTheirOwnStateStayOutOfGroups() {
        val wrapper = HudCompatRegressionTest.FakeBarWrapper()
        wrapper.register()
        val compat = HudManager.activeInstances.first { it is LegacyHudMarker }
        try {
            assertFalse(HudGroups.groupable(compat))
            assertTrue(HudGroups.groupable(a))
            assertNull(HudGroups.group(Arrays.asList(compat)), "nothing to group")
            val group = requireNotNull(HudGroups.group(Arrays.asList(a, compat)))
            assertEquals("", compat.groupPath, "its group could not be saved")
            assertEquals(Arrays.asList(a), group.huds)
            assertFalse(HudGroups.addTo(group, Arrays.asList(compat)))
            assertEquals("", compat.groupPath)
        } finally {
            HudManager.activeInstances.remove(compat)
        }
    }

    @Test
    fun copiesOfAWholeGroupFormANewGroup() {
        val inner = HudGroups.group(Arrays.asList(a, b))
        val outer = requireNotNull(HudGroups.group(Collections.singletonList(c), Collections.singletonList(inner)))
        val innerPath = a.groupPath

        val whole = HudGroups.pathsForCopies(Arrays.asList(a, b, c))
        assertNotEquals(innerPath, whole[0], "a fully copied group gets a fresh id")
        assertEquals(whole[0], whole[1], "the copies stay together")
        assertTrue(whole[0].startsWith(whole[2] + HudGroups.SEPARATOR), "and keep their nesting")
        assertFalse(whole[2] == outer.path)

        val partial = HudGroups.pathsForCopies(Collections.singletonList(a))
        assertEquals(innerPath, partial[0], "a single copy stays in its original group")

        val innerOnly = HudGroups.pathsForCopies(Arrays.asList(a, b))
        assertTrue(innerOnly[0].startsWith(outer.path + HudGroups.SEPARATOR))
        assertNotEquals(innerPath, innerOnly[0], "the copied sub-group is new but stays inside the outer group")
    }

    @Test
    fun groupsSurviveARelaunch() {
        val group = HudGroups.group(Arrays.asList(a, b))
        assertNotNull(group)
        ConfigManager.active().saveAll()

        relaunch()

        assertEquals(group, only(HudA::class.java).group)
        assertEquals(group, only(HudB::class.java).group)
        assertNull(only(HudC::class.java).group)
    }

    @Test
    fun defaultGroupsApplyOnceAndUngroupingSticks() {
        relaunchBeforeDefaultsApplied()

        assertEquals(DEFAULT_ID, only(DefaultOne::class.java).groupPath, "the default group is applied on load")
        assertEquals(DEFAULT_ID, only(DefaultTwo::class.java).groupPath)
        assertEquals("Defaults", only(DefaultOne::class.java).group?.name)

        HudGroups.ungroup(requireNotNull(only(DefaultOne::class.java).group))
        ConfigManager.active().saveAll()
        relaunch()

        assertEquals("", only(DefaultOne::class.java).groupPath, "an ungrouped default group stays ungrouped")
        assertEquals("", only(DefaultTwo::class.java).groupPath)
    }

    @Test
    fun arrangingADefaultGroupWithTheMenuOpenIsNotAPlayerMove() {
        HudGroups.registerPreset(DEFAULT_ID, "Defaults", Arrays.asList(DefaultOne::class.java, DefaultTwo::class.java), null, null, null,
                Collections.singletonList(HudPresetAction("place", "Place", { huds -> requireNotNull(huds[1]).setAbsolutePosition(200f, 200f) })), "place")
        for (hud in listOf(only(DefaultOne::class.java), only(DefaultTwo::class.java))) {
            hud.clearAnchor()
            hud.tree.getProp("movedByPlayer")?.setAs(false)
        }
        relaunchBeforeDefaultsApplied()
        (get("knownGroups") as MutableSet<*>).remove(DEFAULT_ID)
        for (hud in listOf(only(DefaultOne::class.java), only(DefaultTwo::class.java))) {
            hud.groupPath = ""
            hud.clearAnchor()
            hud.setAbsolutePosition(10f, 10f)
            hud.tree.getProp("movedByPlayer")?.setAs(false)
        }
        HudManager.isConfigUiOpen = true
        try {
            HudGroups.applyDefaults()
            val two = only(DefaultTwo::class.java)
            assertEquals(DEFAULT_ID, two.groupPath)
            assertEquals(200f, two.x, 0.001f, "the default action arranges the group")
            assertEquals(false, two.tree.getProp("movedByPlayer")?.get(),
                    "arranging a default group must not count as a move by the player")
        } finally {
            HudManager.isConfigUiOpen = false
            HudGroups.registerPreset(DEFAULT_ID, "Defaults", Arrays.asList(DefaultOne::class.java, DefaultTwo::class.java), null, null, null,
                    Collections.singletonList(STACK), "stack")
        }
    }

    @Test
    fun aCollapsedHudMeasuresNothingAndItsChildSitsAtItsEdge() {
        val parent = only(CollapsingHud::class.java)
        parent.renderedW = 40f
        parent.renderedH = 10f
        parent.setAbsolutePosition(100f, 100f)
        a.anchorTo(parent, HudAnchor.TopRight, HudAnchor.TopLeft)
        a.anchorOffsetX = 10f
        a.anchorOffsetY = 5f
        try {
            assertEquals(150f, a.x, 0.001f)
            assertEquals(105f, a.y, 0.001f)

            setCollapsed(parent, true)
            assertTrue(parent.isCollapsed)
            assertEquals(0f, parent.scaledWidth, 0f)
            assertEquals(0f, parent.scaledHeight, 0f)
            assertEquals(parent.x, a.x, 0.001f, "the offset is dropped so no gap is left")
            assertEquals(parent.y + 5f, a.y, 0.001f, "the offset across the stack is kept")

            setCollapsed(parent, false)
            assertEquals(150f, a.x, 0.001f)
            assertEquals(105f, a.y, 0.001f)
        } finally {
            setCollapsed(parent, false)
        }
    }

    @Test
    fun aPresetAddsOneNamedGroupAtTheDefaultPositions() {
        try {
            val group = requireNotNull(HudGroups.addPreset(preset))
            assertTrue(group.path.startsWith(PRESET_ID + "#"))
            assertEquals("Preset", group.name)
            assertEquals(2, group.huds.size)
            val single = only(PresetSingle::class.java)
            val multi = only(PresetMulti::class.java)
            assertEquals(100f, single.x, 0.001f)
            assertEquals(50f, single.y, 0.001f)
            assertEquals(200f, multi.x, 0.001f)

            ConfigManager.active().saveAll()
            relaunch()

            val restored = requireNotNull(only(PresetSingle::class.java).group)
            assertEquals(group, restored)
            assertEquals(group, only(PresetMulti::class.java).group)
            assertEquals("Preset", restored.name, "the name comes back from the preset after a restart")
        } finally {
            removeAll(PresetSingle::class.java)
            removeAll(PresetMulti::class.java)
        }
    }

    @Test
    fun addingAPresetRepeatedlyMakesSeparateGroupsThatDoNotOverlap() {
        try {
            val groups = ArrayList<HudGroup>()
            val boxes = ArrayList<FloatArray>()
            repeat(3) {
                val group = requireNotNull(HudGroups.addPreset(multiPreset))
                assertFalse(groups.contains(group))
                groups.add(group)
                val box = requireNotNull(HudGroups.bounds(group.huds))
                boxes.add(box)
            }
            for (i in boxes.indices) {
                for (j in i + 1 until boxes.size) {
                    val a = boxes[i]
                    val b = boxes[j]
                    val overlap = a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3]
                    assertFalse(overlap, "copy " + j + " covers copy " + i)
                }
            }
        } finally {
            removeAll(PresetMulti::class.java)
            removeAll(PresetMultiB::class.java)
        }
    }

    @Test
    fun offScreenPresetCopiesAreClampedWithoutOverlapping() {
        try {
            val first = requireNotNull(HudGroups.addPreset(offPreset)?.let { HudGroups.bounds(it.huds) })
            val second = requireNotNull(HudGroups.addPreset(offPreset)?.let { HudGroups.bounds(it.huds) })
            assertTrue(first[0] + first[2] <= 960f && second[0] + second[2] <= 960f, "both copies are on screen")
            val overlap = first[0] < second[0] + second[2] && second[0] < first[0] + first[2] &&
                    first[1] < second[1] + second[3] && second[1] < first[1] + first[3]
            assertFalse(overlap, "the second copy covers the first")
        } finally {
            removeAll(OffOne::class.java)
            removeAll(OffTwo::class.java)
        }
    }

    @Test
    fun aPresetCopyInsideAnotherGroupIsNotCovered() {
        try {
            val first = requireNotNull(HudGroups.addPreset(multiPreset))
            val parent = requireNotNull(HudGroups.group(Collections.emptyList<Hud>(), Collections.singletonList(first)))
            val nested = requireNotNull(HudGroups.bounds(parent.huds))
            val second = requireNotNull(HudGroups.addPreset(multiPreset)?.let { HudGroups.bounds(it.huds) })
            val overlap = nested[0] < second[0] + second[2] && second[0] < nested[0] + nested[2] &&
                    nested[1] < second[1] + second[3] && second[1] < nested[1] + nested[3]
            assertFalse(overlap, "the second copy covers the nested one")
        } finally {
            removeAll(PresetMulti::class.java)
            removeAll(PresetMultiB::class.java)
        }
    }

    @Test
    fun aPresetWhoseMemberFailsSetupLeavesNothingBehind() {
        val treeId = "huds/group-undeletable"
        val removals = Undeletable.removals
        assertNull(HudGroups.addPreset(brokenPreset))
        assertEquals(removals + 1, Undeletable.removals, "a member that was set up is removed again")
        assertFalse(HudManager.hasHudOfType(Undeletable::class.java))
        assertFalse(HudManager.hasHudOfType(BrokenSetup::class.java))
        assertEquals(false, HudManager.getProvider(Undeletable::class.java)?.isReal)
        assertFalse(ConfigManager.active().exists(treeId))
        assertNull(ConfigManager.active().load(treeId), "no config file is written")
        assertFalse((get("knownProviders") as Set<*>).contains(Undeletable::class.java.name))
        assertTrue(HudGroups.canAdd(brokenPreset))
    }

    @Test
    fun aPresetWithAMissingMemberCannotBeAdded() {
        assertFalse(HudGroups.canAdd(partialPreset))
        assertNull(HudGroups.addPreset(partialPreset))
    }

    @Test
    fun aFailedPresetKeepsTheStoredConfigOfASingleInstanceMember() {
        val single = requireNotNull(HudManager.getProvider(PresetSingle::class.java)?.make(null))
        val treeId = requireNotNull(single.tree.id)
        try {
            HudManager.addInstance(single)
            ConfigManager.active().save(treeId)
            ConfigManager.active().unregister(treeId)
            HudManager.removeHud(single, false)
            assertNotNull(ConfigManager.active().load(treeId))

            assertNull(HudGroups.addPreset(preset) { _ -> throw IllegalStateException("measure") })
            assertNotNull(ConfigManager.active().load(treeId), "the stored config survives the rollback")
            assertFalse(HudManager.hasHudOfType(PresetSingle::class.java))
            assertFalse(HudManager.hasHudOfType(PresetMulti::class.java))
        } finally {
            removeAll(PresetSingle::class.java)
            removeAll(PresetMulti::class.java)
            ConfigManager.active().get(treeId)
            ConfigManager.active().delete(treeId)
        }
    }

    @Test
    fun aPresetMemberWithStoredConfigIsSetUpWithItsStoredValues() {
        val single = requireNotNull(HudManager.getProvider(PresetSingle::class.java)?.make(null))
        val treeId = single.tree.id
        try {
            HudManager.addInstance(single)
            single.textScale = 2f
            ConfigManager.active().save(treeId)
            ConfigManager.active().unregister(treeId)
            HudManager.removeHud(single, false)
            single.textScale = 1f

            assertNotNull(HudGroups.addPreset(preset))
            assertEquals(2f, PresetSingle.textScaleInSetup)
            assertEquals(2f, only(PresetSingle::class.java).textScale)
        } finally {
            removeAll(PresetSingle::class.java)
            removeAll(PresetMulti::class.java)
            ConfigManager.active().get(treeId)
            ConfigManager.active().delete(treeId)
        }
    }

    @Test
    fun copiesOfADefaultGroupKeepItsPreset() {
        val one = only(DefaultOne::class.java)
        val two = only(DefaultTwo::class.java)
        one.groupPath = DEFAULT_ID
        two.groupPath = DEFAULT_ID
        val paths = HudGroups.pathsForCopies(Arrays.asList(one, two))
        assertTrue(paths[0].startsWith(DEFAULT_ID + HudGroups.PRESET_SEPARATOR), paths[0])
        assertEquals("Defaults", HudGroup(paths[0]).name)
    }

    @Test
    fun aPresetIsUnavailableWhileASingleInstanceMemberIsPlaced() {
        try {
            assertTrue(HudGroups.canAdd(preset))
            val single = requireNotNull(HudManager.getProvider(PresetSingle::class.java)?.make(null))
            HudManager.addInstance(single)

            assertFalse(HudGroups.canAdd(preset))
            val before = HudManager.activeInstances.size
            assertNull(HudGroups.addPreset(preset))
            assertEquals(before, HudManager.activeInstances.size)
            assertEquals("", single.groupPath, "a HUD already on screen is never pulled into the preset's group")

            HudManager.removeHud(single, true)
            assertTrue(HudGroups.canAdd(preset))
        } finally {
            removeAll(PresetSingle::class.java)
            removeAll(PresetMulti::class.java)
        }
    }

    @Test
    fun aGroupIsMadeFromAPresetByItsIdOrTheIdBeforeTheSeparator() {
        val recording = HudGroups.presets().stream().filter { p -> p.id == "test.recording" }.findFirst().get()
        assertEquals(recording, HudGroups.presetOf(HudGroup("test.recording")))
        assertEquals(recording, HudGroups.presetOf(HudGroup("outer/test.recording#x1")))
        assertNull(HudGroups.presetOf(HudGroup("test.recordingx")))
        assertNull(HudGroups.presetOf(HudGroup("other#test.recording")))
    }

    @Test
    fun aPresetActionOnlyReceivesThePresetMembersInMemberOrder() {
        a.groupPath = "test.recording#x1"
        b.groupPath = "test.recording#x1"
        c.groupPath = "test.recording#x1"
        val group = requireNotNull(a.group)
        val preset = requireNotNull(HudGroups.presetOf(group))
        assertEquals(Arrays.asList(b, a), HudGroups.presetMembers(group, preset))

        HudGroups.runPresetAction(group, preset.actions[0])

        assertEquals(Arrays.asList(b, a), received)
    }

    @Test
    fun aPresetActionGetsNullForAMissingMemberAndOnlyTheFirstHudOfEachClass() {
        val second = requireNotNull(HudManager.getProvider(HudA::class.java)?.make(null))
        HudManager.addInstance(second)
        try {
            a.groupPath = "test.recording#x1"
            second.groupPath = "test.recording#x1"
            val group = requireNotNull(a.group)
            val preset = requireNotNull(HudGroups.presetOf(group))

            HudGroups.runPresetAction(group, preset.actions[0])

            assertEquals(Arrays.asList(null, a), received)
            assertEquals(Collections.singletonList(a), HudGroups.presetMembers(group, preset))
        } finally {
            HudManager.removeHud(second, true)
        }
    }

    @Test
    fun aMemberTypeTakesItsExactClassBeforeASubclassInstance() {
        val base = requireNotNull(HudManager.getProvider(SlotBase::class.java)?.make(null))
        val derived = requireNotNull(HudManager.getProvider(SlotDerived::class.java)?.make(null))
        HudManager.addInstance(derived)
        HudManager.addInstance(base)
        try {
            derived.groupPath = "test.slots#x1"
            base.groupPath = "test.slots#x1"
            val group = requireNotNull(base.group)
            HudGroups.runPresetAction(group, requireNotNull(HudGroups.presetOf(group)).actions[0])

            assertEquals(Arrays.asList(base, derived), received)
        } finally {
            HudManager.removeHud(base, true)
            HudManager.removeHud(derived, true)
        }
    }

    @Test
    fun aPresetsDefaultActionRunsWhenItIsAdded() {
        try {
            val group = HudGroups.addPreset(HudGroups.presets().stream().filter { p -> p.id == "test.arranged" }.findFirst().get())
            assertNotNull(group)
            assertSame(only(ArrangeTwo::class.java), only(ArrangeOne::class.java).anchorParent)
        } finally {
            removeAll(ArrangeOne::class.java)
            removeAll(ArrangeTwo::class.java)
        }
    }

    @Test
    fun aFailingDefaultActionDoesNotStopThePresetBeingAdded() {
        try {
            val group = requireNotNull(HudGroups.addPreset(HudGroups.presets().stream().filter { p -> p.id == "test.throwing" }.findFirst().get()))
            assertEquals(2, group.huds.size)
            assertNull(only(ArrangeOne::class.java).anchorParent)
        } finally {
            removeAll(ArrangeOne::class.java)
            removeAll(ArrangeTwo::class.java)
        }
    }

    @Test
    fun aDefaultGroupsPresetActionRunsOnceUnlessTheMembersAreAlreadyAnchored() {
        val one = only(DefaultOne::class.java)
        val two = only(DefaultTwo::class.java)
        one.clearAnchor()
        two.clearAnchor()
        relaunchBeforeDefaultsApplied()
        assertSame(only(DefaultOne::class.java), only(DefaultTwo::class.java).anchorParent)

        only(DefaultOne::class.java).groupPath = ""
        only(DefaultTwo::class.java).groupPath = ""
        only(DefaultTwo::class.java).clearAnchor()
        only(DefaultOne::class.java).anchorTo(only(DefaultTwo::class.java), HudAnchor.Right, HudAnchor.Left)
        relaunchBeforeDefaultsApplied()

        assertSame(only(DefaultTwo::class.java), only(DefaultOne::class.java).anchorParent, "the user's own anchor is kept")
        assertNull(only(DefaultTwo::class.java).anchorParent)

        only(DefaultOne::class.java).groupPath = ""
        only(DefaultTwo::class.java).groupPath = ""
        only(DefaultOne::class.java).clearAnchor()
        only(DefaultTwo::class.java).clearAnchor()
        only(DefaultTwo::class.java).anchorTo(only(HudC::class.java), HudAnchor.Right, HudAnchor.Left)
        relaunchBeforeDefaultsApplied()

        assertSame(only(HudC::class.java), only(DefaultTwo::class.java).anchorParent, "an anchor to any other HUD also stops the action")
        assertNull(only(DefaultOne::class.java).anchorParent)
    }

    @Test
    fun aGroupsSingleBackgroundSurvivesARelaunchAndEndsWhenAHudLeaves() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        assertFalse(HudGroups.hasSingleBackground(group))
        HudGroups.setSingleBackground(group, true)
        assertTrue(HudGroups.hasSingleBackground(group))
        ConfigManager.active().saveAll()

        relaunch()

        val restored = requireNotNull(only(HudA::class.java).group)
        assertTrue(HudGroups.hasSingleBackground(restored))

        HudGroups.removeFromGroup(only(HudB::class.java))
        assertEquals("", only(HudB::class.java).groupBackground)
        assertEquals(group.id, only(HudA::class.java).groupBackground)

        HudGroups.ungroup(requireNotNull(only(HudA::class.java).group))
        assertEquals("", only(HudA::class.java).groupBackground)
    }

    @Test
    fun copiesOfAGroupKeepItsSingleBackgroundUnderTheNewId() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)
        val originals = Arrays.asList(a, b)
        val paths = HudGroups.pathsForCopies(originals)
        val copies = listOf(copyOf(a), copyOf(b))
        for (i in copies.indices) copies[i].groupPath = paths[i]

        HudGroups.remapCopies(originals, copies)

        val copied = requireNotNull(copies[0].group)
        assertNotEquals(group, copied)
        assertEquals(copied.id, copies[0].groupBackground)
        assertEquals(copied.id, copies[1].groupBackground)
        assertEquals(group.id, a.groupBackground)
    }

    @Test
    fun membersOfASingleBackgroundAreDrawnByOneConfigButNotFused() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)
        HudManager.isConfigUiOpen = true
        try {
            updateBackgroundGroups(a, b, c)

            assertTrue(a.bgMerged)
            assertTrue(b.bgMerged)
            assertFalse(a.bgFused)
            assertFalse(b.bgFused)
            assertFalse(c.bgMerged)
        } finally {
            HudManager.isConfigUiOpen = false
            forgetFrame()
        }
    }

    @Test
    fun theOutermostSingleBackgroundWinsAndTurningItOffLeavesTheInnerOneEmpty() {
        val outer = requireNotNull(HudGroups.group(Collections.singletonList(c), Collections.singletonList(HudGroups.group(Arrays.asList(a, b)))))
        val inner = requireNotNull(a.group)
        HudGroups.setSingleBackground(inner, true)
        assertTrue(HudGroups.hasSingleBackground(inner))
        assertFalse(HudGroups.isBackgroundTakenOver(inner))

        HudGroups.setSingleBackground(outer, true)

        assertEquals(outer.id, a.groupBackground)
        assertEquals(outer.id, c.groupBackground)
        assertTrue(HudGroups.isBackgroundTakenOver(inner))
        assertTrue(HudGroups.hasSingleBackground(inner))

        HudGroups.setSingleBackground(inner, true)
        HudGroups.setSingleBackground(inner, false)
        assertEquals(outer.id, a.groupBackground, "the inner group cannot change what the outer one draws")

        HudGroups.setSingleBackground(outer, false)
        assertEquals("", a.groupBackground)
        assertEquals("", c.groupBackground)
        assertFalse(HudGroups.hasSingleBackground(inner))
    }

    @Test
    fun turningAnOuterBackgroundOffKeepsAnInnerOneItDidNotOwn() {
        val outer = requireNotNull(HudGroups.group(Collections.singletonList(c), Collections.singletonList(HudGroups.group(Arrays.asList(a, b)))))
        val inner = requireNotNull(a.group)
        HudGroups.setSingleBackground(inner, true)
        c.groupBackground = outer.id

        HudGroups.setSingleBackground(outer, false)

        assertEquals(inner.id, a.groupBackground)
        assertEquals("", c.groupBackground)
    }

    @Test
    fun aHudJoiningAGroupWithASingleBackgroundDrawsOnIt() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)

        assertTrue(HudGroups.addTo(group, Collections.singletonList(c)))

        assertEquals(group.id, c.groupBackground)
        assertTrue(HudGroups.hasSingleBackground(group))

        HudGroups.removeFromGroup(c)
        assertEquals("", c.groupBackground)
    }

    @Test
    fun aHudGroupedIntoAGroupWithASingleBackgroundTakesItOver() {
        val outer = requireNotNull(HudGroups.group(Collections.singletonList(c), Collections.singletonList(HudGroups.group(Arrays.asList(a, b)))))
        val inner = requireNotNull(a.group)
        HudGroups.setSingleBackground(outer, true)
        val extra = requireNotNull(HudManager.getProvider(HudA::class.java)?.make(null))
        HudManager.activeInstances.add(extra)
        HudManager.instancesRevision.intValue = HudManager.instancesRevision.intValue + 1
        try {
            assertTrue(HudGroups.addTo(inner, Collections.singletonList(extra)))
            assertEquals(outer.id, extra.groupBackground)
        } finally {
            HudManager.removeHud(extra, true)
        }
    }

    @Test
    fun aHiddenHudThatKeepsItsBackgroundStaysInTheGroupBackground() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)
        b.hidden = true
        b.keepBgWhenHidden = true
        HudManager.isConfigUiOpen = true
        try {
            updateBackgroundGroups(a, b)
            assertTrue(b.bgMerged)

            b.keepBgWhenHidden = false
            forgetFrame()
            updateBackgroundGroups(a, b)
            assertFalse(b.bgMerged)
        } finally {
            b.hidden = false
            b.keepBgWhenHidden = false
            HudManager.isConfigUiOpen = false
            forgetFrame()
        }
    }

    @OptIn(ExperimentalOneConfigUiApi::class) // borders are still experimental
    @Test
    fun aBorderedHudStaysOutOfTheGroupBackgroundAndDrawsItsOwn() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)
        a.borderEnabled = true
        HudManager.isConfigUiOpen = true
        try {
            updateBackgroundGroups(a, b)

            assertFalse(a.bgMerged)
            assertTrue(b.bgMerged)
        } finally {
            a.borderEnabled = false
            HudManager.isConfigUiOpen = false
            forgetFrame()
        }
    }

    @Test
    fun aHiddenHudKeepsItsPlaceInTheGroupBackgroundWithoutMerging() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)
        a.mergeBackground = false
        a.keepBgWhenHidden = true
        a.hidden = true
        try {
            assertTrue(keepsHiddenBackground(a))
            HudGroups.setSingleBackground(group, false)
            assertFalse(keepsHiddenBackground(a))
        } finally {
            a.hidden = false
            a.keepBgWhenHidden = false
            a.mergeBackground = true
        }
    }

    @Test
    fun aHudThatCannotMergeJoiningAGroupEndsItsSingleBackground() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)
        val extra = spawn(NoMergeHud::class.java)
        try {
            assertTrue(HudGroups.addTo(group, Collections.singletonList(extra)))
            assertEquals("", extra.groupBackground)
            assertEquals("", a.groupBackground)
            assertEquals("", b.groupBackground)
            assertFalse(HudGroups.hasSingleBackground(requireNotNull(extra.group)))
        } finally {
            HudManager.removeHud(extra, true)
        }
    }

    @Test
    fun deletingAHudForgetsItsGroupBackground() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)
        val extra = spawn(HudA::class.java)
        assertTrue(HudGroups.addTo(group, Collections.singletonList(extra)))
        assertEquals(group.id, extra.groupBackground)

        HudManager.removeHud(extra, true)

        assertEquals("", extra.groupPath)
        assertEquals("", extra.groupBackground)
    }

    @Test
    fun theGroupBackgroundStyleDoesNotFollowWhichMembersAreShown() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)
        a.bgColor = 0xFFFF0000.toInt()
        b.bgColor = 0xFF0000FF.toInt()
        HudManager.isConfigUiOpen = true
        var styleSource: Hud? = null
        try {
            updateBackgroundGroups(a, b)
            val shown = groupField((get("frameGroups") as List<*>)[0], "bgColor")
            styleSource = if (shown == a.bgColor) a else b

            styleSource.hidden = true
            forgetFrame()
            updateBackgroundGroups(a, b)
            assertEquals(shown, groupField((get("frameGroups") as List<*>)[0], "bgColor"))
        } finally {
            styleSource?.hidden = false
            HudManager.isConfigUiOpen = false
            forgetFrame()
        }
    }

    @Test
    @Suppress("UNCHECKED_CAST") // reflection only hands out Any
    fun inGameTheGroupBackgroundKeepsTheStyleOfAHiddenMember() {
        val group = requireNotNull(HudGroups.group(Arrays.asList(a, b)))
        HudGroups.setSingleBackground(group, true)
        a.bgColor = 0xFFFF0000.toInt()
        b.bgColor = 0xFF0000FF.toInt()
        val drawn = get("frameDrawn") as MutableMap<Hud, Boolean>
        var styleSource: Hud? = null
        try {
            forgetFrame()
            drawn[a] = true
            drawn[b] = true
            updateBackgroundGroups(a, b)
            val shown = groupField((get("frameGroups") as List<*>)[0], "bgColor")
            styleSource = if (shown == a.bgColor) a else b
            val other = if (styleSource === a) b else a

            styleSource.hidden = true
            forgetFrame()
            drawn[other] = true
            updateBackgroundGroups(other)
            assertEquals(shown, groupField((get("frameGroups") as List<*>)[0], "bgColor"))
        } finally {
            styleSource?.hidden = false
            forgetFrame()
        }
    }

    @Test
    fun aZeroSizedMemberDoesNotStretchTheGroupBackground() {
        c.renderedW = 0f
        c.renderedH = 0f
        val without = groupField(HudBackgroundMerge.wholeGroup(Arrays.asList(a, b), Arrays.asList(a, b)), "loops") as List<*>
        val with = groupField(HudBackgroundMerge.wholeGroup(Arrays.asList(a, b, c), Arrays.asList(a, b, c)), "loops") as List<*>
        assertEquals(without.size, with.size)
        for (i in with.indices) {
            assertArrayEquals((without[i] as HudBackgroundMerge.Loop).points, (with[i] as HudBackgroundMerge.Loop).points)
        }
    }

    private companion object {

        private val received = ArrayList<Hud?>()
        private val STACK = HudPresetAction("stack", "Stack", { huds -> requireNotNull(huds[1]).anchorTo(requireNotNull(huds[0]), HudAnchor.BottomLeft, HudAnchor.TopLeft) })
        private const val DEFAULT_ID = "test.defaults"
        private var multiPreset: HudPreset by Delegates.notNull()
        private var offPreset: HudPreset by Delegates.notNull()
        private var partialPreset: HudPreset by Delegates.notNull()
        private const val PRESET_ID = "test.preset"
        private var preset: HudPreset by Delegates.notNull()
        private var brokenPreset: HudPreset by Delegates.notNull()
        private var registered = false

        private fun only(cls: Class<out Hud>): Hud {
            val huds = HudManager.getHudsOfType(cls)
            assertEquals(1, huds.size, "expected one " + cls.simpleName)
            return huds[0]
        }

        private fun relaunch() {
            HudManager.activeInstances.clear()
            set("registryTree", null)
            set("init", false)
            for (p in ArrayList<Hud>(HudManager.providers())) {
                val f = findField(p.javaClass, "tree")
                f.isAccessible = true
                f.set(p, null)
            }
            HudManager.initialize()
        }

        private fun set(name: String, v: Any?) {
            val f = HudManager::class.java.getDeclaredField(name)
            f.isAccessible = true
            f.set(HudManager, v)
        }

        private fun get(name: String): Any {
            val f = HudManager::class.java.getDeclaredField(name)
            f.isAccessible = true
            return f.get(HudManager)
        }

        // clone is protected, as only HUDs copy themselves
        private fun copyOf(hud: Hud): Hud = Hud::class.java.getDeclaredMethod("clone").invoke(hud) as Hud

        private fun findField(cls: Class<*>, name: String): Field {
            var k: Class<*>? = cls
            while (k != null) {
                try {
                    return k.getDeclaredField(name)
                } catch (_: NoSuchFieldException) {
                    // keep looking in the superclass
                }
                k = k.superclass
            }
            throw NoSuchFieldException(name + " not found on " + cls)
        }

        private fun setCollapsed(hud: Hud, collapsed: Boolean) {
            for (m in Hud::class.java.declaredMethods) {
                if (m.name.startsWith("setCollapsed")) {
                    m.invoke(hud, collapsed)
                    return
                }
            }
            throw NoSuchMethodException("setCollapsed")
        }

        private fun relaunchBeforeDefaultsApplied() {
            (get("knownGroups") as MutableSet<*>).remove(DEFAULT_ID)
            only(DefaultOne::class.java).groupPath = ""
            only(DefaultTwo::class.java).groupPath = ""
            val save = HudManager::class.java.getDeclaredMethod("saveRegistry")
            save.isAccessible = true
            save.invoke(HudManager)
            ConfigManager.active().saveAll()
            relaunch()
        }

        private fun removeAll(cls: Class<out Hud>) {
            for (hud in HudManager.getHudsOfType(cls)) HudManager.removeHud(hud, true)
        }

        private fun updateBackgroundGroups(vararg huds: Hud) {
            val update = HudManager::class.java.getDeclaredMethod("updateBackgroundGroups", List::class.java, Float::class.java, Float::class.java, Float::class.java)
            update.isAccessible = true
            update.invoke(HudManager, huds.asList(), 960f, 540f, 1f)
        }

        private fun forgetFrame() {
            set("lastMergeKey", null)
            set("frameGroups", Collections.emptyList<Any?>())
            set("mergeCheckHuds", emptyArray<Hud>())
            set("mergeCheckStamps", IntArray(0))
            (get("frameDrawn") as MutableMap<*, *>).clear()
        }

        private fun keepsHiddenBackground(hud: Hud): Boolean {
            for (m in Hud::class.java.declaredMethods) {
                if (m.name.startsWith("getKeepsHiddenBackground")) {
                    m.isAccessible = true
                    return m.invoke(hud) as Boolean
                }
            }
            throw NoSuchMethodException("getKeepsHiddenBackground")
        }

        private fun spawn(cls: Class<out Hud>): Hud {
            val hud = requireNotNull(HudManager.getProvider(cls)?.make(null))
            HudManager.activeInstances.add(hud)
            HudManager.instancesRevision.intValue = HudManager.instancesRevision.intValue + 1
            return hud
        }

        private fun groupField(group: Any?, name: String): Any {
            val f = HudBackgroundMerge.Group::class.java.getDeclaredField(name)
            f.isAccessible = true
            return f.get(group)
        }
    }
}
