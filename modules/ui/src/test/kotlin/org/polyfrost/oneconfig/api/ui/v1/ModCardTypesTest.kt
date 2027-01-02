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

package org.polyfrost.oneconfig.api.ui.v1

import androidx.compose.runtime.snapshots.Snapshot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Arrays
import java.util.function.IntConsumer
import java.util.function.IntSupplier
import kotlin.concurrent.thread

class ModCardTypesTest {
    @Test
    fun assignmentSurvivesUntilTheTypeRegisters() {
        ModCardTypes.assign("mct-pending-mod", "mct.pending")
        assertNull(ModCardTypes.typeFor("mct-pending-mod"))

        val type = ModCardType("mct.pending", "Pending")
        ModCardTypes.register(type)

        assertSame(type, ModCardTypes.typeFor("mct-pending-mod"))
    }

    @Test
    fun registeringTheSameIdReplacesTheType() {
        ModCardTypes.register(ModCardType("mct.replaced", "First"))
        val second = ModCardType("mct.replaced", "Second", "star", 5)
        ModCardTypes.register(second)

        assertSame(second, ModCardTypes.byId("mct.replaced"))
        assertEquals(1, ModCardTypes.types().stream().filter { t -> t.id == "mct.replaced" }.count())
    }

    @Test
    fun assignmentsToleratePathAndJsonSuffixedCardIds() {
        ModCardTypes.register(ModCardType("mct.lenient", "Lenient"))
        ModCardTypes.assign("MCT-Lenient-Mod", "mct.lenient")

        assertNotNull(ModCardTypes.typeFor("mct-lenient-mod"))
        assertNotNull(ModCardTypes.typeFor("mct-lenient-mod.json"))
        assertNotNull(ModCardTypes.typeFor("mct-lenient-mod/main.json"))
        assertNull(ModCardTypes.typeFor("mct-lenient-mod-other"))
    }

    @Test
    fun assignAllTypesEveryGivenMod() {
        ModCardTypes.register(ModCardType("mct.bulk", "Bulk"))
        ModCardTypes.assignAll("mct.bulk", "mct-bulk-a", "mct-bulk-b")

        assertNotNull(ModCardTypes.typeFor("mct-bulk-a"))
        assertNotNull(ModCardTypes.typeFor("mct-bulk-b"))
    }

    @Test
    fun explicitAssignmentBeatsAResolver() {
        ModCardTypes.register(ModCardType("mct.explicit", "Explicit"))
        ModCardTypes.register(ModCardType("mct.resolved", "Resolved"))
        ModCardTypes.registerResolver { id -> if (id.startsWith("mct-precedence")) "mct.resolved" else null }
        ModCardTypes.assign("mct-precedence-mod", "mct.explicit")

        assertEquals("mct.explicit", ModCardTypes.typeFor("mct-precedence-mod")?.id)
        assertEquals("mct.resolved", ModCardTypes.typeFor("mct-precedence-other")?.id)
    }

    @Test
    fun aThrowingResolverIsDroppedRatherThanPropagated() {
        ModCardTypes.register(ModCardType("mct.throwing", "Throwing"))
        ModCardTypes.registerResolver { id ->
            if (id.startsWith("mct-throwing")) error("boom")
            null
        }

        assertNull(ModCardTypes.typeFor("mct-throwing-mod"))
        assertNull(ModCardTypes.typeFor("mct-throwing-mod"))
    }

    @Test
    fun typesSortByPriorityThenTitle() {
        ModCardTypes.register(ModCardType("mct.order.low", "Zebra", null, 1))
        ModCardTypes.register(ModCardType("mct.order.high", "Apple", null, 9))
        ModCardTypes.register(ModCardType("mct.order.mid", "Beetle", null, 9))

        val ordered = ModCardTypes.types().stream()
                .map(ModCardType::id)
                .filter { id -> id.startsWith("mct.order.") }
                .toList()

        assertEquals(listOf("mct.order.high", "mct.order.mid", "mct.order.low"), ordered)
    }

    @OptIn(ExperimentalOneConfigUiApi::class) // covers resolvers too
    @Test
    fun everyMutationInvalidatesRevisionReaders() {
        val resolver = ModCardTypeResolver { _ -> null }
        assertTrue(invalidates(ModCardTypes::revision) { ModCardTypes.register(ModCardType("mct.inv", "Inv")) })
        assertTrue(invalidates(ModCardTypes::revision) { ModCardTypes.assign("mct-inv", "mct.inv") })
        assertTrue(invalidates(ModCardTypes::revision) { ModCardTypes.assignAll("mct.inv", "mct-inv-b") })
        assertTrue(invalidates(ModCardTypes::revision) { ModCardTypes.registerResolver(resolver) })
        assertTrue(invalidates(ModCardTypes::revision) { ModCardTypes.unassign("mct-inv") })
        assertTrue(invalidates(ModCardTypes::revision) { ModCardTypes.unregisterResolver(resolver) })
        assertTrue(invalidates(ModCardTypes::revision) { ModCardTypes.unregister("mct.inv") })
    }

    @Test
    fun concurrentMutationsAreAllPublished() {
        ModCardTypes.register(ModCardType("mct.race", "Race"))
        val before = ModCardTypes.revision
        assertTrue(invalidates(ModCardTypes::revision) { race { i -> ModCardTypes.assign("mct-race-" + i, "mct.race") } })
        assertEquals(before + RACE_THREADS * RACE_ITERATIONS, ModCardTypes.revision)
        for (i in 0 until RACE_THREADS * RACE_ITERATIONS) assertNotNull(ModCardTypes.typeFor("mct-race-" + i))
    }

    @Test
    fun bumpsFromOverlappingCallerSnapshotsAreNotLost() {
        val a = Snapshot.takeMutableSnapshot(null, null)
        val b = Snapshot.takeMutableSnapshot(null, null)
        try {
            val before = ModCardTypes.revision
            a.enter {
                ModCardTypes.assign("mct-snap-a", "mct.snap")
                null
            }
            b.enter {
                ModCardTypes.assign("mct-snap-b", "mct.snap")
                null
            }
            a.apply().check()
            b.apply().check()
            assertEquals(before + 2, ModCardTypes.revision)
        } finally {
            a.dispose()
            b.dispose()
        }
    }

    companion object {

        const val RACE_THREADS: Int = 4
        const val RACE_ITERATIONS: Int = 2000

        @JvmStatic
        fun race(mutation: IntConsumer) {
            val threads = List(RACE_THREADS) { t ->
                val base = t * RACE_ITERATIONS
                thread(isDaemon = true) {
                    for (i in 0 until RACE_ITERATIONS) mutation.accept(base + i)
                }
            }
            for (thread in threads) {
                try {
                    thread.join(30_000)
                } catch (e: InterruptedException) {
                    throw IllegalStateException(e)
                }
                assertFalse(thread.isAlive) { thread.name + " still running: " + Arrays.toString(thread.stackTrace) }
            }
        }

        @JvmStatic
        fun invalidates(getter: IntSupplier, mutation: Runnable): Boolean {
            val reads = HashSet<Any>()
            val snapshot = Snapshot.takeSnapshot { state ->
                reads.add(state)
            }
            try {
                snapshot.enter(getter::getAsInt)
            } finally {
                snapshot.dispose()
            }
            Snapshot.sendApplyNotifications()
            val changed = HashSet<Any>()
            val observer = Snapshot.registerApplyObserver { set, _ ->
                changed.addAll(set)
            }
            try {
                mutation.run()
                Snapshot.sendApplyNotifications()
            } finally {
                observer.dispose()
            }
            return reads.isNotEmpty() && changed.containsAll(reads)
        }
    }
}
