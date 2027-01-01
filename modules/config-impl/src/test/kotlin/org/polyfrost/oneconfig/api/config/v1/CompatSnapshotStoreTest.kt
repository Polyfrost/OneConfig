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
 *   OneConfig is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License. If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Collections
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.function.BooleanSupplier

class CompatSnapshotStoreTest {

    private var profile: String = ""
    private var profileDirectory: Path = Path.of("")

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        ConfigManager.openProfile("")
        profile = "oc_snapshot_store_" + UUID.randomUUID().toString().replace("-", "")
        ConfigManager.createProfile(profile)
        profileDirectory = ConfigManager.profileDir(profile)
    }

    @AfterEach
    fun tearDown() {
        if (ConfigManager.activeProfile().isNotEmpty()) ConfigManager.openProfile("")
        if (Files.isDirectory(profileDirectory)) ConfigManager.deleteProfile(profile)
    }

    @Test
    fun aBurstOfWritesCoalescesIntoOneScheduledFlushAndLosesNothing() {
        val store = CompatSnapshotStore(FILE_NAME)
        for (i in 0 until 200) {
            store.putValue(profile, "controls", "key." + i, "key.keyboard." + i)
        }

        val file = profileDirectory.resolve(FILE_NAME)
        assertTrue(
                waitUntil { Files.isRegularFile(file) },
                "the debounced flush never wrote " + file
        )

        val reloaded = CompatSnapshotStore(FILE_NAME)
        for (i in 0 until 200) {
            assertEquals("key.keyboard." + i, reloaded.getValue(profile, "controls", "key." + i))
        }
    }

    @Test
    fun flushOrThrowWritesAReadableSnapshot() {
        val store = CompatSnapshotStore(FILE_NAME)
        store.putValue(profile, "controls", "key.jump", "key.keyboard.space")

        store.flushOrThrow(profile)

        val file = profileDirectory.resolve(FILE_NAME)
        assertTrue(Files.isRegularFile(file))
        val reloaded = CompatSnapshotStore(FILE_NAME)
        assertEquals("key.keyboard.space", reloaded.getValue(profile, "controls", "key.jump"))
    }

    @Test
    fun flushOrThrowPropagatesWriteFailure() {
        val blockedParent = profileDirectory.resolve("blocked")
        Files.writeString(blockedParent, "not a directory", StandardCharsets.UTF_8)
        val store = CompatSnapshotStore("blocked/snapshot.json")
        store.putValue(profile, "controls", "key.jump", "key.keyboard.space")

        assertThrows(IOException::class.java) { store.flushOrThrow(profile) }
        assertEquals("not a directory", Files.readString(blockedParent, StandardCharsets.UTF_8))
    }

    @Test
    fun corruptSnapshotIsMovedAsideAndTheProfileStartsOver() {
        val file = profileDirectory.resolve(FILE_NAME)
        val quarantined = profileDirectory.resolve(FILE_NAME + ".corrupt")
        val corrupt = "{ definitely-not-json".toByteArray(StandardCharsets.UTF_8)
        Files.write(file, corrupt)
        val store = CompatSnapshotStore(FILE_NAME)

        assertTrue(store.load(profile).isEmpty())
        assertFalse(store.hasLoadFailure(profile))
        assertArrayEquals(corrupt, Files.readAllBytes(quarantined))
        assertFalse(Files.exists(file))

        assertDoesNotThrow { store.putValue(profile, "controls", "key.jump", "key.keyboard.space") }
        assertDoesNotThrow { store.flushOrThrow(profile) }
        assertEquals("key.keyboard.space",
                CompatSnapshotStore(FILE_NAME).getValue(profile, "controls", "key.jump"))
    }

    @Test
    fun snapshotWhichCouldNotBeReadAtAllStaysPoisonedAndUntouched() {
        val file = profileDirectory.resolve(FILE_NAME)
        Files.createDirectories(file.resolve("occupied"))
        val store = CompatSnapshotStore(FILE_NAME)

        assertThrows(IllegalStateException::class.java) { store.load(profile) }
        assertTrue(store.hasLoadFailure(profile))
        assertThrows(IllegalStateException::class.java) { store.putValue(profile, "controls", "key.jump", "key.keyboard.space") }
        assertDoesNotThrow { store.flush(profile) }
        assertThrows(IllegalStateException::class.java) { store.flushOrThrow(profile) }
        assertTrue(Files.isDirectory(file))
        assertFalse(Files.exists(profileDirectory.resolve(FILE_NAME + ".corrupt")))
    }

    @Test
    fun aSecondCorruptSnapshotDoesNotOverwriteTheFirstQuarantinedCopy() {
        val file = profileDirectory.resolve(FILE_NAME)
        val first = "{ definitely-not-json".toByteArray(StandardCharsets.UTF_8)
        Files.write(file, first)
        assertTrue(CompatSnapshotStore(FILE_NAME).load(profile).isEmpty())

        val second = "{ also-not-json".toByteArray(StandardCharsets.UTF_8)
        Files.write(file, second)
        assertTrue(CompatSnapshotStore(FILE_NAME).load(profile).isEmpty())

        assertArrayEquals(first, Files.readAllBytes(profileDirectory.resolve(FILE_NAME + ".corrupt")))
        assertArrayEquals(second, Files.readAllBytes(profileDirectory.resolve(FILE_NAME + ".corrupt.2")))
    }

    @Test
    fun quarantinedCopiesStopAtTheCapAndReuseTheLastSlot() {
        val file = profileDirectory.resolve(FILE_NAME)
        var last: ByteArray? = null
        for (i in 1..CompatSnapshotStore.MAX_QUARANTINED + 2) {
            last = ("{ not-json-" + i).toByteArray(StandardCharsets.UTF_8)
            Files.write(file, last)
            assertTrue(CompatSnapshotStore(FILE_NAME).load(profile).isEmpty())
        }

        assertArrayEquals("{ not-json-1".toByteArray(StandardCharsets.UTF_8),
                Files.readAllBytes(profileDirectory.resolve(FILE_NAME + ".corrupt")))
        assertArrayEquals(last,
                Files.readAllBytes(profileDirectory.resolve(FILE_NAME + ".corrupt." + CompatSnapshotStore.MAX_QUARANTINED)))
        assertFalse(Files.exists(profileDirectory.resolve(FILE_NAME + ".corrupt." + (CompatSnapshotStore.MAX_QUARANTINED + 1))))
    }

    @Test
    fun hasLoadFailureRepairsACorruptSnapshotBeforeAnythingHasLoadedIt() {
        val file = profileDirectory.resolve(FILE_NAME)
        val quarantined = profileDirectory.resolve(FILE_NAME + ".corrupt")
        val corrupt = "{ definitely-not-json".toByteArray(StandardCharsets.UTF_8)
        Files.write(file, corrupt)
        val store = CompatSnapshotStore(FILE_NAME)

        assertFalse(store.hasLoadFailure(profile))
        assertArrayEquals(corrupt, Files.readAllBytes(quarantined))
        assertFalse(Files.exists(file))
    }

    @Test
    fun blankSnapshotIsTreatedAsEmptyRatherThanCorrupt() {
        val file = profileDirectory.resolve(FILE_NAME)
        Files.write(file, ByteArray(0))
        val store = CompatSnapshotStore(FILE_NAME)

        assertFalse(store.hasLoadFailure(profile))
        assertTrue(store.load(profile).isEmpty())
        assertDoesNotThrow { store.putValue(profile, "controls", "key.jump", "key.keyboard.space") }
        assertDoesNotThrow { store.flushOrThrow(profile) }
        assertEquals("key.keyboard.space", store.getValue(profile, "controls", "key.jump"))

        val reopened = CompatSnapshotStore(FILE_NAME)
        assertEquals("key.keyboard.space", reopened.getValue(profile, "controls", "key.jump"))
    }

    @Test
    fun hasLoadFailureDoesNotCacheOrCreateAReadableSnapshot() {
        val store = CompatSnapshotStore(FILE_NAME)

        assertFalse(store.hasLoadFailure(profile))

        assertFalse(Files.exists(profileDirectory.resolve(FILE_NAME)))
        assertDoesNotThrow { store.flushOrThrow(profile) }
        assertFalse(Files.exists(profileDirectory.resolve(FILE_NAME)))
    }

    @Test
    fun structurallyInvalidSnapshotIsAlsoMovedAside() {
        val file = profileDirectory.resolve(FILE_NAME)
        val quarantined = profileDirectory.resolve(FILE_NAME + ".corrupt")
        val corrupt = "{\"controls\":\"not-an-object\"}".toByteArray(StandardCharsets.UTF_8)
        Files.write(file, corrupt)
        val store = CompatSnapshotStore(FILE_NAME)

        assertTrue(store.load(profile).isEmpty())
        assertArrayEquals(corrupt, Files.readAllBytes(quarantined))
        assertFalse(Files.exists(file))
    }

    @Test
    fun snapshotOfAnArrayOfObjectsIsWrittenAndReadBackAsAList() {
        val store = CompatSnapshotStore(FILE_NAME)
        val entry = HashMap<String, Any>()
        entry["class"] = "java.awt.Dimension"
        entry["width"] = 10
        store.putValue(profile, "widgets", "sizes", arrayOf<Any>(entry))

        store.flushOrThrow(profile)

        val reloaded = CompatSnapshotStore(FILE_NAME)
        val read = reloaded.getValue(profile, "widgets", "sizes")
        assertEquals(Collections.singletonList(entry), read)
    }

    @Test
    fun failedSnapshotWriteDoesNotAdvanceItsBaseline() {
        val snapshotName = "snapshot-order-" + UUID.randomUUID() + ".json"
        val baselineName = "baseline-order-" + UUID.randomUUID() + ".json"
        val snapshot = CompatSnapshotStore(snapshotName)
        val baseline = CompatSnapshotStore(baselineName)
        val baselineFile = ConfigManager.profileDir("").resolve(baselineName)

        try {
            baseline.putValueWithoutScheduling("", "tree", "value", "old")
            baseline.flushOrThrow("")
            baseline.putValueWithoutScheduling("", "tree", "value", "new")

            snapshot.putValueWithoutScheduling(profile, "tree", "value", "new")
            Files.createDirectory(profileDirectory.resolve(snapshotName))

            assertThrows(IllegalStateException::class.java) {
                    CompatSnapshots.flushSnapshotThenBaseline(snapshot, profile, baseline, "") }

            val reloadedBaseline = CompatSnapshotStore(baselineName)
            assertEquals("old", reloadedBaseline.getValue("", "tree", "value"))
        } finally {
            Files.deleteIfExists(baselineFile)
        }
    }

    @Test
    fun valuesCanChangeWhileAWriteIsStuck() {
        val snapshotName = "snapshot-stuck-" + UUID.randomUUID() + ".json"
        val baselineName = "baseline-stuck-" + UUID.randomUUID() + ".json"
        val snapshot = CompatSnapshotStore(snapshotName)
        val baseline = CompatSnapshotStore(baselineName)
        val writing = CountDownLatch(1)
        val release = CountDownLatch(1)
        try {
            baseline.putValueWithoutScheduling("", "tree", "value", "old")
            snapshot.putValueWithoutScheduling(profile, "tree", "value", "old")
            val flush = CompletableFuture.runAsync {
                baseline.flushOrThrow("") {
                    snapshot.flushOrThrow(profile) {
                        writing.countDown()
                        release.await(10, TimeUnit.SECONDS)
                    }
                }
            }
            assertTrue(writing.await(10, TimeUnit.SECONDS))
            CompletableFuture.runAsync {
                snapshot.putValueWithoutScheduling(profile, "tree", "value", "new")
                baseline.putValueWithoutScheduling("", "tree", "value", "new")
            }.get(5, TimeUnit.SECONDS)
            release.countDown()
            flush.get(10, TimeUnit.SECONDS)
            assertEquals("old", CompatSnapshotStore(baselineName).getValue("", "tree", "value"))

            CompatSnapshots.flushSnapshotThenBaseline(snapshot, profile, baseline, "")
            assertEquals("new", CompatSnapshotStore(snapshotName).getValue(profile, "tree", "value"))
            assertEquals("new", CompatSnapshotStore(baselineName).getValue("", "tree", "value"))
        } finally {
            release.countDown()
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(baselineName))
        }
    }

    @Test
    fun aBackgroundSaveIsWrittenBeforeAProfileOperation() {
        val treeId = "compat_background_save_test"
        val option = Properties.simple("enabled", "Enabled", "", true)
        CompatSnapshots.register(Tree.tree(treeId).put(option))
        try {
            option.setAs(false)
            CompatSnapshots.INSTANCE.saveInBackground(profile)
            ConfigManager.openProfile("")
            assertEquals(false, CompatSnapshotStore().getValue(profile, treeId, "path:enabled"))
        } finally {
            CompatSnapshots.untrack(treeId)
            ConfigManager.active().unregister(treeId)
        }
    }

    private companion object {
        private const val FILE_NAME = "snapshot-store-test.json"

        private fun waitUntil(condition: BooleanSupplier): Boolean {
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
            while (System.nanoTime() < deadline) {
                if (condition.asBoolean) return true
                try {
                    Thread.sleep(20)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return false
                }
            }
            return condition.asBoolean
        }
    }
}
