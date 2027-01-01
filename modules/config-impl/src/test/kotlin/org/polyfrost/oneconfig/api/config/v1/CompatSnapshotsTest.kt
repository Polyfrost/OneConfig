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

package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import java.awt.Color
import java.time.DayOfWeek
import java.util.Arrays
import java.util.concurrent.TimeUnit

class CompatSnapshotsTest {

    @Test
    fun blankProfileDefaultsPreferPropertyMetadataOverTheLiveValue() {
        val property = Properties.simple("enabled", "Enabled", "", true)
        property.addMetadata("default", false)
        val tree = Tree.tree(TREE_ID).put(property)

        val capture = CompatSnapshots::class.java.getDeclaredMethod("captureDefaults", Tree::class.java)
        val restore = CompatSnapshots::class.java.getDeclaredMethod("restoreDefaults", Tree::class.java)
        capture.isAccessible = true
        restore.isAccessible = true
        try {
            capture.invoke(CompatSnapshots.INSTANCE, tree)
            property.setAs(true)
            restore.invoke(CompatSnapshots.INSTANCE, tree)

            assertEquals(false, property.get(),
                    "a blank profile must use the compat adapter's declared default")
        } finally {
            defaults().remove(TREE_ID)
        }
    }

    @Test
    fun optionsThatCompareEqualAreEachWired() {
        val first = Properties.simple("enabled", "Enabled", "", true)
        val second = Properties.simple("enabled", "Enabled", "", true)
        val firstTree = Tree.tree(TREE_ID + "_a").put(first)
        val secondTree = Tree.tree(TREE_ID + "_b").put(second)
        assertEquals(first, second)

        val wire = CompatSnapshots::class.java.getDeclaredMethod("wire", Tree::class.java)
        wire.isAccessible = true
        wire.invoke(CompatSnapshots.INSTANCE, firstTree)
        wire.invoke(CompatSnapshots.INSTANCE, secondTree)
        try {
            second.set(false)
        } catch (_: Throwable) {
            // a callback may throw, and the dirty mark is checked either way
        }

        assertEquals(true, secondTree.getMetadata<Any>(Backend.CUSTOM_SAVE_DIRTY_METADATA),
                "an option equal to one already wired must still mark its own tree dirty")
    }

    @Test
    fun aValueTheModChangedIsShownWithoutMarkingTheTreeDirty() {
        val property = Properties.simple("enabled", "Enabled", "", true)
        val tree = Tree.tree(TREE_ID + "_live").put(property)
        val wire = CompatSnapshots::class.java.getDeclaredMethod("wire", Tree::class.java)
        wire.isAccessible = true
        wire.invoke(CompatSnapshots.INSTANCE, tree)

        CompatSnapshots.showLive(property, false)

        assertEquals(false, property.get())
        assertNull(tree.getMetadata<Any>(Backend.CUSTOM_SAVE_DIRTY_METADATA))
    }

    @Test
    fun aModsOwnResetHookWinsOverTheCapturedDefaults() {
        val property = Properties.simple("enabled", "Enabled", "", true)
        val tree = Tree.tree(TREE_ID).put(property)
        val reset: BooleanArray = booleanArrayOf(false)
        tree.addMetadata(CompatSnapshots.CUSTOM_RESET_METADATA, Runnable {
            reset[0] = true
            property.setAs(false)
        })

        val capture = CompatSnapshots::class.java.getDeclaredMethod("captureDefaults", Tree::class.java)
        val restore = CompatSnapshots::class.java.getDeclaredMethod("restoreDefaults", Tree::class.java)
        capture.isAccessible = true
        restore.isAccessible = true
        try {
            capture.invoke(CompatSnapshots.INSTANCE, tree)
            restore.invoke(CompatSnapshots.INSTANCE, tree)

            assertTrue(reset[0], "the mod's own reset hook must be used when it declares one")
            assertEquals(false, property.get(), "the captured default must not overwrite the mod's reset")
        } finally {
            defaults().remove(TREE_ID)
        }
    }

    @Test
    fun isApplyingOnlyReportsTrueWhileTheSnapshotIsWriting() {
        val property = Properties.simple("enabled", "Enabled", "", true)
        property.addMetadata("default", false)
        val tree = Tree.tree(TREE_ID).put(property)
        val applyingDuringWrite: BooleanArray = booleanArrayOf(false)
        property.addCallback { _ ->
            applyingDuringWrite[0] = CompatSnapshots.isApplying()
            false
        }

        val capture = CompatSnapshots::class.java.getDeclaredMethod("captureDefaults", Tree::class.java)
        val restore = CompatSnapshots::class.java.getDeclaredMethod("restoreDefaults", Tree::class.java)
        capture.isAccessible = true
        restore.isAccessible = true
        try {
            capture.invoke(CompatSnapshots.INSTANCE, tree)
            property.setAs(true)
            assertFalse(applyingDuringWrite[0], "a plain user edit is not a snapshot write")

            restore.invoke(CompatSnapshots.INSTANCE, tree)
            assertTrue(applyingDuringWrite[0], "restoring the profile defaults must report as a snapshot write")
            assertFalse(CompatSnapshots.isApplying(), "the flag must not leak past the write")
        } finally {
            defaults().remove(TREE_ID)
        }
    }

    // snapshots stay on disk between test runs
    private val run = System.nanoTime()

    // applies [saved] to [property] the way a profile switch does, and returns what the profile holds afterwards
    private fun apply(property: Property<*>, saved: Any): Any? {
        val treeId = "compat_apply_test_" + property.id + run
        val field = CompatSnapshots::class.java.getDeclaredField("store").also { it.isAccessible = true }
        val store = field.get(CompatSnapshots.INSTANCE) as CompatSnapshotStore
        val profile = ConfigManager.activeProfile()
        store.putValueWithoutScheduling(profile, treeId, "path:" + property.id, saved)
        CompatSnapshots::class.java.getDeclaredMethod("applyProfile", Tree::class.java, String::class.java, Boolean::class.java)
            .also { it.isAccessible = true }.invoke(CompatSnapshots.INSTANCE, Tree.tree(treeId).put(property), profile, false)
        return store.load(profile)[treeId]?.get("path:" + property.id)
    }

    @Test
    fun restoringDefaultsReplacesAValueTheModChangedItself() {
        val property = Properties.simple("enabled", "Enabled", "", true)
        val tree = Tree.tree("compat_restore_test_$run").put(property)
        val snapshots = CompatSnapshots::class.java
        snapshots.getDeclaredMethod("captureDefaults", Tree::class.java).also { it.isAccessible = true }.invoke(CompatSnapshots.INSTANCE, tree)
        val seen = ArrayList<Any?>()
        property.addCallback {
            seen.add(it)
            false
        }
        tree.addMetadata(CompatSnapshots.REFRESH_METADATA, Runnable { CompatSnapshots.showLive(property, false) })

        snapshots.getDeclaredMethod("restoreDefaults", Tree::class.java).also { it.isAccessible = true }.invoke(CompatSnapshots.INSTANCE, tree)

        assertEquals(listOf<Any?>(false, true), seen)
    }

    @Test
    fun aProfileReadsTheValueTheModHoldsNow() {
        val field = CompatSnapshots::class.java.getDeclaredField("store").also { it.isAccessible = true }
        val store = field.get(CompatSnapshots.INSTANCE) as CompatSnapshotStore
        val profile = ConfigManager.activeProfile()
        for (method in listOf("applyProfile", "captureAll")) {
            val property = Properties.simple("enabled", "Enabled", "", true)
            val treeId = "compat_refresh_test_$method$run"
            val tree = Tree.tree(treeId).put(property)
            tree.addMetadata(CompatSnapshots.REFRESH_METADATA, Runnable { CompatSnapshots.showLive(property, false) })

            CompatSnapshots::class.java.getDeclaredMethod(method, Tree::class.java, String::class.java)
                .also { it.isAccessible = true }.invoke(CompatSnapshots.INSTANCE, tree, profile)

            assertEquals(false, store.load(profile)[treeId]?.get("path:enabled"), method)
        }
    }

    // as after an update of the mod, or in a profile from a player with another version of it
    @Test
    fun aValueSavedAsAnotherClassIsLeftAlone() {
        val unit = Properties.simple("unit", "Unit", "", TimeUnit.DAYS)
        val saved = mapOf("class" to DayOfWeek::class.java.name, "value" to "MONDAY")
        assertEquals(saved, apply(unit, saved))
        assertEquals(TimeUnit.DAYS, unit.get())

        unit.set(TimeUnit.HOURS)
        assertEquals(TimeUnit::class.java.name, (apply(unit, saved) as Map<*, *>)["class"], "a value changed since replaces it")
    }

    class Tint : Color(0)

    @Test
    fun aValueSavedAsASubclassIsAppliedIfItsAdapterMakesOneThatFits() {
        val color = Properties.simple("color", "Color", "", Color(0))
        apply(color, mapOf("class" to Tint::class.java.name, "value" to listOf(1, 2, 3, 4)))
        assertEquals(Color(1, 2, 3, 4), color.get())
    }

    @Test
    fun legacyIndexKeysSurviveARowInsertedAheadOfThem() {
        val profile = "legacy-key-migration-test"
        val treeId = "compat_legacy_key_test"
        val tree = Tree.tree(treeId)
                .put(Properties.simple("header", "Header", "", "new row"))
                .put(Properties.simple("first", "Enabled", "", false))
                .put(Properties.simple("speed", "Speed", "", 1))
                .put(Properties.simple("second", "Enabled", "", false))
        val store = CompatSnapshotStore("compat-legacy-key-test.json")
        store.putValueWithoutScheduling(profile, treeId, "0|Enabled", true)
        store.putValueWithoutScheduling(profile, treeId, "1|Speed", 5)
        store.putValueWithoutScheduling(profile, treeId, "2|Enabled", false)

        CompatSnapshots.ensureKeys(tree)
        CompatSnapshots.migrateLegacyKeys(tree, store, profile, treeId, false)

        val bucket = requireNotNull(store.load(profile)[treeId])
        assertEquals(true, bucket["path:first"])
        assertEquals(5, bucket["path:speed"])
        assertEquals(false, bucket["path:second"])
        assertFalse(bucket.containsKey("path:header"), "a row with no legacy value must not get one")
        assertFalse(bucket.keys.stream().anyMatch { k -> k.contains("|") }, "legacy keys must be dropped")
    }

    @Test
    fun legacyValuesForATitleWhoseCountChangedAreDroppedNotShifted() {
        val profile = "legacy-key-count-test"
        val treeId = "compat_legacy_count_test"
        val tree = Tree.tree(treeId)
                .put(Properties.simple("speed", "Speed", "", 1))
                .put(Properties.simple("added", "Enabled", "", false))
                .put(Properties.simple("first", "Enabled", "", false))
                .put(Properties.simple("second", "Enabled", "", false))
        val store = CompatSnapshotStore("compat-legacy-count-test.json")
        store.putValueWithoutScheduling(profile, treeId, "0|Speed", 7)
        store.putValueWithoutScheduling(profile, treeId, "1|Enabled", true)
        store.putValueWithoutScheduling(profile, treeId, "2|Enabled", true)

        CompatSnapshots.ensureKeys(tree)
        CompatSnapshots.migrateLegacyKeys(tree, store, profile, treeId, false)

        val bucket = requireNotNull(store.load(profile)[treeId])
        assertEquals(7, bucket["path:speed"], "titles whose count is unchanged still migrate")
        assertFalse(bucket.containsKey("path:added"), "values must not slide onto the new row")
        assertFalse(bucket.containsKey("path:first"))
        assertFalse(bucket.containsKey("path:second"))
        assertFalse(bucket.containsKey("0|Speed"), "migrated legacy keys must be dropped")
        assertTrue(bucket.containsKey("1|Enabled") && bucket.containsKey("2|Enabled"), "unmatched legacy keys are kept for a later pass")
    }

    @Test
    fun legacyKeysForRowsAddedLaterStillMigrate() {
        val profile = "legacy-key-growing-test"
        val treeId = "compat_legacy_growing_test"
        val tree = Tree.tree(treeId).put(Properties.simple("speed", "Speed", "", 1))
        val store = CompatSnapshotStore("compat-legacy-growing-test.json")
        store.putValueWithoutScheduling(profile, treeId, "0|Speed", 7)
        store.putValueWithoutScheduling(profile, treeId, "1|Enabled", true)

        CompatSnapshots.ensureKeys(tree)
        CompatSnapshots.migrateLegacyKeys(tree, store, profile, treeId, false)

        tree.put(Properties.simple("enabled", "Enabled", "", false))
        CompatSnapshots.ensureKeys(tree)
        CompatSnapshots.migrateLegacyKeys(tree, store, profile, treeId, false)

        val bucket = requireNotNull(store.load(profile)[treeId])
        assertEquals(7, bucket["path:speed"])
        assertEquals(true, bucket["path:enabled"], "a row registered after the first pass must still get its legacy value")
        assertFalse(bucket.keys.stream().anyMatch { k -> k.contains("|") }, "legacy keys must be dropped once migrated")
    }

    @Test
    fun storedValuesAdaptToTheLivePropertyType() {
        assertEquals(Arrays.asList(1, 2), CompatSnapshots.coerceStored(intArrayOf(0), Arrays.asList(1, 2)),
                "arrays are left to setAsReferential, which handles primitive element types")
        assertEquals(listOf("minecraft:apple"), CompatSnapshots.coerceStored(ArrayList<Any>(), "minecraft:apple"))
        assertNull(CompatSnapshots.coerceStored(ArrayList<Int>(listOf(1)), "x"), "text must not enter a list of numbers")
        assertEquals(0x80FF0000.toInt(), (CompatSnapshots.coerceStored(PolyColor.rgba(0, 0, 0, 255), 0x80FF0000.toInt()) as PolyColor).rawArgb)
        assertEquals(3, CompatSnapshots.coerceStored(1.0, 3))
        assertNull(CompatSnapshots.coerceStored(true, 5), "unrelated types must not be applied")
    }

    private companion object {
        private const val TREE_ID = "compat_metadata_default_test"

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        private fun defaults(): MutableMap<String, Map<String, Any>> {
            val field = CompatSnapshots::class.java.getDeclaredField("defaults")
            field.isAccessible = true
            return field.get(CompatSnapshots.INSTANCE) as MutableMap<String, Map<String, Any>>
        }
    }
}
