package org.polyfrost.oneconfig.internal.profiles

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ServerProfileRulesTest {
    private val servers = mapOf(
        "minemen.club" to "pvp",
        "donutsmp.net" to "smp",
        "localhost:25566" to "test",
    )

    @Test
    fun `matches case insensitively and ignores a trailing dot`() {
        assertEquals("pvp", ServerProfileRules.match("MineMen.Club", servers))
        assertEquals("smp", ServerProfileRules.match(" donutsmp.net. ", servers))
    }

    @Test
    fun `matches subdomains but not lookalike hosts`() {
        assertEquals("pvp", ServerProfileRules.match("na.minemen.club", servers))
        assertNull(ServerProfileRules.match("notminemen.club", servers))
        assertNull(ServerProfileRules.match("minemen.club.evil.net", servers))
    }

    @Test
    fun `an entry without a port matches any port and one with a port only that port`() {
        assertEquals("pvp", ServerProfileRules.match("minemen.club:25570", servers))
        assertEquals("test", ServerProfileRules.match("localhost:25566", servers))
        assertNull(ServerProfileRules.match("localhost", servers))
        assertEquals("a", ServerProfileRules.match("host", mapOf("host:25565" to "a")))
    }

    @Test
    fun `the most specific entry wins`() {
        val nested = mapOf("minemen.club" to "pvp", "eu.minemen.club" to "eu", "minemen.club:25565" to "port")
        assertEquals("eu", ServerProfileRules.match("eu.minemen.club", nested))
        assertEquals("port", ServerProfileRules.match("na.minemen.club", nested))
        assertEquals("pvp", ServerProfileRules.match("na.minemen.club:1234", nested))
    }

    @Test
    fun `ipv6 literals parse with and without a port`() {
        assertEquals(ServerAddress("::1", null), ServerAddress.parse("::1"))
        assertEquals(ServerAddress("::1", 25566), ServerAddress.parse("[::1]:25566"))
        assertEquals("[::1]:25566", ServerProfileRules.normalize("[::1]:25566"))
    }

    @Test
    fun `invalid entries are rejected`() {
        assertNull(ServerAddress.parse(""))
        assertNull(ServerAddress.parse("a b"))
        assertNull(ServerAddress.parse("host:0"))
        assertNull(ServerAddress.parse("host:99999"))
        assertNull(ServerAddress.parse("host:abc"))
        assertNull(ServerProfileRules.match("", servers))
    }

    private class MemoryStore(var saved: PendingRestore? = null) : RestoreStore {
        override fun load() = saved
        override fun save(pending: PendingRestore) {
            saved = pending
        }
        override fun clear() {
            saved = null
        }
    }

    private val store = MemoryStore()

    private class FakeOps(var active: String, val existing: MutableSet<String>) : ProfileOps {
        val opened = mutableListOf<String>()
        var busy = false
        override fun activeProfile() = active
        override fun exists(profile: String) = profile.isEmpty() || profile in existing
        override fun open(profile: String) {
            check(!busy) { "busy" }
            opened += profile
            active = profile
        }
    }

    @Test
    fun `leaving restores the profile active before the join`() {
        val ops = FakeOps("", mutableSetOf("pvp", "smp"))
        val switcher = ServerProfileSwitcher(ops, store)
        assertEquals("pvp", switcher.onJoin("na.minemen.club", servers))
        assertEquals("", switcher.onLeave())
        assertEquals(listOf("pvp", ""), ops.opened)
        assertNull(switcher.onLeave())
    }

    @Test
    fun `an unassigned server or one already active changes nothing`() {
        val ops = FakeOps("pvp", mutableSetOf("pvp"))
        val switcher = ServerProfileSwitcher(ops, store)
        assertNull(switcher.onJoin("hypixel.net", servers))
        assertNull(switcher.onJoin("minemen.club", servers))
        assertNull(switcher.onLeave())
        assertEquals(emptyList<String>(), ops.opened)
    }

    @Test
    fun `a manual switch while connected is kept on leave`() {
        val ops = FakeOps("main", mutableSetOf("main", "pvp", "other"))
        val switcher = ServerProfileSwitcher(ops, store)
        switcher.onJoin("minemen.club", servers)
        ops.active = "other"
        assertNull(switcher.onLeave())
        assertEquals("other", ops.active)
    }

    @Test
    fun `a repeated login on the same connection does not undo a manual switch`() {
        val ops = FakeOps("main", mutableSetOf("main", "pvp", "other"))
        val switcher = ServerProfileSwitcher(ops, store)
        switcher.onJoin("minemen.club", servers)
        ops.active = "other"
        assertNull(switcher.onJoin("minemen.club", servers))
        assertEquals("other", ops.active)
        assertNull(switcher.onLeave())
    }

    @Test
    fun `each new connection switches again`() {
        val ops = FakeOps("main", mutableSetOf("main", "pvp", "smp"))
        val switcher = ServerProfileSwitcher(ops, store)
        switcher.onJoin("minemen.club", servers)
        assertEquals("main", switcher.onLeave())
        assertEquals("smp", switcher.onJoin("donutsmp.net", servers))
        assertEquals("main", switcher.onLeave())
    }

    @Test
    fun `a missing assigned profile is not opened`() {
        val ops = FakeOps("main", mutableSetOf("main"))
        val switcher = ServerProfileSwitcher(ops, store)
        assertNull(switcher.onJoin("minemen.club", servers))
        assertEquals(emptyList<String>(), ops.opened)
    }

    @Test
    fun `renames are followed and deletes cancel the restore`() {
        val ops = FakeOps("main", mutableSetOf("main", "pvp"))
        val switcher = ServerProfileSwitcher(ops, store)
        switcher.onJoin("minemen.club", servers)
        ops.existing += "main2"
        switcher.onRenamed("main", "main2")
        assertEquals("main2", switcher.onLeave())

        assertEquals("pvp", switcher.onJoin("minemen.club", servers))
        switcher.onDeleted("main2")
        assertNull(switcher.onLeave())
    }

    @Test
    fun `a failed switch changes nothing on leave`() {
        val ops = FakeOps("main", mutableSetOf("main", "pvp")).apply { busy = true }
        val switcher = ServerProfileSwitcher(ops, store)
        assertThrows(IllegalStateException::class.java) { switcher.onJoin("minemen.club", servers) }
        ops.busy = false
        assertNull(switcher.onLeave())
        assertEquals("main", ops.active)
        assertNull(store.saved)
    }

    @Test
    fun `a failed restore is kept for the next leave`() {
        val ops = FakeOps("main", mutableSetOf("main", "pvp", "smp"))
        val switcher = ServerProfileSwitcher(ops, store)
        switcher.onJoin("minemen.club", servers)
        ops.busy = true
        assertThrows(IllegalStateException::class.java) { switcher.onLeave() }
        assertEquals(PendingRestore("main", "pvp"), store.saved)
        ops.busy = false
        assertEquals("smp", switcher.onJoin("donutsmp.net", servers))
        assertEquals("main", switcher.onLeave())
        assertNull(store.saved)
    }

    @Test
    fun `a failed switch after a failed restore keeps the first restore target`() {
        val ops = FakeOps("main", mutableSetOf("main", "pvp", "smp"))
        val switcher = ServerProfileSwitcher(ops, store)
        switcher.onJoin("minemen.club", servers)
        ops.busy = true
        assertThrows(IllegalStateException::class.java) { switcher.onLeave() }
        assertThrows(IllegalStateException::class.java) { switcher.onJoin("donutsmp.net", servers) }
        assertEquals(PendingRestore("main", "pvp"), store.saved)
        ops.busy = false
        assertEquals("main", switcher.onLeave())
    }

    @Test
    fun `the restore target is saved before the profile opens`() {
        val ops = object : ProfileOps {
            override fun activeProfile() = "main"
            override fun exists(profile: String) = true
            override fun open(profile: String) = assertEquals(PendingRestore("main", "pvp"), store.saved)
        }
        ServerProfileSwitcher(ops, store).onJoin("minemen.club", servers)
    }

    @Test
    fun `the restore target is saved while switched and cleared on leave`() {
        val ops = FakeOps("main", mutableSetOf("main", "pvp"))
        val switcher = ServerProfileSwitcher(ops, store)
        switcher.onJoin("minemen.club", servers)
        assertEquals(PendingRestore("main", "pvp"), store.saved)
        switcher.onLeave()
        assertNull(store.saved)
    }

    @Test
    fun `a restore left behind by a closed game is applied on the next start`() {
        val ops = FakeOps("pvp", mutableSetOf("main", "pvp"))
        val saved = MemoryStore(PendingRestore("main", "pvp"))
        assertEquals("main", ServerProfileSwitcher(ops, saved).resume())
        assertEquals("main", ops.active)
        assertNull(saved.saved)
    }

    @Test
    fun `a manual switch before the game closed is kept on the next start`() {
        val ops = FakeOps("other", mutableSetOf("main", "pvp", "other"))
        val saved = MemoryStore(PendingRestore("main", "pvp"))
        assertNull(ServerProfileSwitcher(ops, saved).resume())
        assertEquals(emptyList<String>(), ops.opened)
        assertNull(saved.saved)
    }

    @Test
    fun `a deleted restore target is not opened on the next start`() {
        val ops = FakeOps("pvp", mutableSetOf("pvp"))
        val saved = MemoryStore(PendingRestore("main", "pvp"))
        assertNull(ServerProfileSwitcher(ops, saved).resume())
        assertNull(saved.saved)
    }

    @Test
    fun `nothing happens on start without a saved restore`() {
        val ops = FakeOps("pvp", mutableSetOf("pvp"))
        assertNull(ServerProfileSwitcher(ops, store).resume())
        assertEquals(emptyList<String>(), ops.opened)
    }

    @Test
    fun `renames and deletes update the saved restore`() {
        val ops = FakeOps("main", mutableSetOf("main", "pvp"))
        val switcher = ServerProfileSwitcher(ops, store)
        switcher.onJoin("minemen.club", servers)
        switcher.onRenamed("main", "main2")
        assertEquals(PendingRestore("main2", "pvp"), store.saved)
        switcher.onDeleted("pvp")
        assertNull(store.saved)
    }

    @Test
    fun `the saved restore round trips and rejects malformed data`() {
        val pending = PendingRestore("", "pvp")
        assertEquals(pending, PendingRestore.decode(pending.encode()))
        assertEquals(pending, PendingRestore.decode(pending.encode() + "\n"))
        assertNull(PendingRestore.decode("garbage"))
        assertNull(PendingRestore.decode("pvp\tpvp"))
    }
}
