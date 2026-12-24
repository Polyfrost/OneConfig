package org.polyfrost.oneconfig.api.ui.v1

import androidx.compose.runtime.snapshots.Snapshot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.toggle.v1.ModToggle
import java.util.Collections
import java.util.Locale
import java.util.UUID

class ModTogglesTest {
    @Test
    fun unknownModsHaveNoSwitchAndCountAsEnabled() {
        assertNull(ModToggles.toggleFor("mt-unknown"))
        assertTrue(ModToggles.isEnabled("mt-unknown"))
    }

    @Test
    fun managedSwitchTracksItsState() {
        ModToggles.manage("mt-managed")
        val toggle = ModToggles.toggleFor("mt-managed.json")
        assertNotNull(toggle)
        checkNotNull(toggle)
        assertTrue(toggle.isEnabled)

        toggle.isEnabled = false
        assertFalse(ModToggles.isEnabled("mt-managed"))
        assertEquals(false, ModToggles.toggleFor("MT-Managed/config")?.isEnabled)

        toggle.isEnabled = true
        assertTrue(ModToggles.isEnabled("mt-managed"))
    }

    @Test
    fun handleFollowsEveryStateChange() {
        val id = "mt-handle-" + UUID.randomUUID()
        val handle = ModToggles.handle(id)
        assertSame(handle, ModToggles.handle(id.uppercase(Locale.ROOT) + ".json"))
        assertTrue(handle.isEnabled)

        ModToggles.setEnabled(id, false)
        assertFalse(handle.isEnabled)
        ModToggles.setEnabled(id, true)
        assertTrue(handle.isEnabled)

        ModToggles.setStore(object : ModToggles.Store {
            override fun load(): Set<String> = Collections.singleton(id)

            override fun save(disabled: Set<String>) = Unit
        })
        assertFalse(handle.isEnabled)
        ModToggles.setEnabled(id, true)

        ModToggles.setEnabled(id + "-late", false)
        assertFalse(ModToggles.handle(id + "-late").isEnabled)
        ModToggles.setEnabled(id + "-late", true)
    }

    @Test
    fun handleWritesItsOwnKey() {
        val id = "mt-handle-alias-" + UUID.randomUUID()
        ModToggles.manage(id)
        val alias = ModToggles.handle(id + "/config")
        alias.isEnabled = false
        assertFalse(alias.isEnabled)
        assertFalse(ModToggles.isEnabled(id + "/config"))
        assertTrue(ModToggles.isEnabled(id))
        alias.isEnabled = true

        val suffixed = ModToggles.handle(id + "-raw.JSON")
        suffixed.isEnabled = false
        assertFalse(suffixed.isEnabled)
        assertFalse(ModToggles.isEnabled(id + "-raw.JSON"))
        suffixed.isEnabled = true
        assertTrue(suffixed.isEnabled)

        val upper = id + "-managed.JSON"
        ModToggles.manage(upper)
        val managed = requireNotNull(ModToggles.toggleFor(upper))
        managed.isEnabled = false
        assertFalse(managed.isEnabled)
        assertFalse(ModToggles.isEnabled(upper))
        managed.isEnabled = true
    }

    @Test
    fun replaceDisabledMatchesKeysExactly() {
        val id = "mt-replace-" + UUID.randomUUID()
        ModToggles.manage(id)
        val heard = ArrayList<String>()
        val listener = ModToggles.Listener { modId, enabled ->
            if (modId.startsWith(id)) heard.add(modId + "=" + enabled)
        }
        ModToggles.addListener(listener)
        try {
            ModToggles.replaceDisabled { _ -> Collections.singleton(id + "/config") }
            assertFalse(ModToggles.isEnabled(id + "/config"))
            assertTrue(ModToggles.isEnabled(id))

            ModToggles.replaceDisabled { _ -> Collections.emptySet<String>() }
            assertTrue(ModToggles.isEnabled(id + "/config"))
            assertEquals(listOf(id + "/config=false", id + "/config=true"), heard)
        } finally {
            ModToggles.removeListener(listener)
        }
    }

    @Test
    fun registeredSwitchWinsOverTheManagedOne() {
        val own = object : ModToggle {
            override fun isEnabled(): Boolean = false

            override fun setEnabled(enabled: Boolean) {
            }
        }
        ModToggles.manage("mt-own")
        ModToggles.register("mt-own", own)

        assertSame(own, ModToggles.toggleFor("mt-own"))
    }

    @Test
    fun listenersHearOnlyRealChanges() {
        val events = ArrayList<String>()
        val listener = ModToggles.Listener { id, enabled -> events.add(id + "=" + enabled) }
        ModToggles.addListener(listener)
        ModToggles.manage("mt-listened")

        ModToggles.setEnabled("mt-listened", true)
        ModToggles.setEnabled("mt-listened", false)
        ModToggles.setEnabled("mt-listened", false)
        ModToggles.removeListener(listener)
        ModToggles.setEnabled("mt-listened", true)

        assertEquals(Collections.singletonList("mt-listened=false"), events)
    }

    @Test
    fun storeRestoresAndReceivesTheDisabledMods() {
        val saved = HashSet<String>()
        val stored = "mt-stored-" + UUID.randomUUID()
        val other = stored + "-other"
        ModToggles.manage(stored, other)
        ModToggles.setStore(object : ModToggles.Store {
            override fun load(): Set<String> = Collections.singleton(stored)

            override fun save(disabled: Set<String>) {
                saved.clear()
                saved.addAll(disabled)
            }
        })

        assertFalse(ModToggles.isEnabled(stored))

        ModToggles.setEnabled(other, false)
        assertTrue(saved.contains(stored) && saved.contains(other))

        ModToggles.setEnabled(stored, true)
        assertFalse(saved.contains(stored))
    }

    @Test
    fun everyMutationInvalidatesRevisionReaders() {
        val managed = "mt-inv-managed-" + UUID.randomUUID()
        assertTrue(ModCardTypesTest.invalidates(ModToggles::revision) { ModToggles.register("mt-inv", TOGGLE) })
        assertTrue(ModCardTypesTest.invalidates(ModToggles::revision) { ModToggles.manage(managed) })
        assertTrue(ModCardTypesTest.invalidates(ModToggles::revision) { ModToggles.setEnabled(managed, false) })
        assertTrue(ModCardTypesTest.invalidates(ModToggles::revision) { ModToggles.setStore(object : ModToggles.Store {
            override fun load(): Set<String> = emptySet()

            override fun save(disabled: Set<String>) = Unit
        }) })
    }

    @Test
    fun concurrentMutationsAreAllPublished() {
        val before = ModToggles.revision
        assertTrue(ModCardTypesTest.invalidates(ModToggles::revision) { ModCardTypesTest.race { i -> ModToggles.register("mt-race-" + i, TOGGLE) } })
        assertEquals(before + ModCardTypesTest.RACE_THREADS * ModCardTypesTest.RACE_ITERATIONS, ModToggles.revision)
        for (i in 0 until ModCardTypesTest.RACE_THREADS * ModCardTypesTest.RACE_ITERATIONS) {
            assertSame(TOGGLE, ModToggles.toggleFor("mt-race-" + i))
        }
    }

    @Test
    fun bumpsFromOverlappingCallerSnapshotsAreNotLost() {
        val a = Snapshot.takeMutableSnapshot(null, null)
        val b = Snapshot.takeMutableSnapshot(null, null)
        try {
            val before = ModToggles.revision
            a.enter {
                ModToggles.register("mt-snap-a", TOGGLE)
                null
            }
            b.enter {
                ModToggles.register("mt-snap-b", TOGGLE)
                null
            }
            a.apply().check()
            b.apply().check()
            assertEquals(before + 2, ModToggles.revision)
        } finally {
            a.dispose()
            b.dispose()
        }
    }

    private companion object {

        private val TOGGLE = object : ModToggle {
            override fun isEnabled(): Boolean = true

            override fun setEnabled(enabled: Boolean) {
            }
        }
    }
}
