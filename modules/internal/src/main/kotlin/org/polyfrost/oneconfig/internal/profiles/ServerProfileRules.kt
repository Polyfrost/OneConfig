package org.polyfrost.oneconfig.internal.profiles

import java.util.Locale

internal data class ServerAddress(val host: String, val port: Int?) {
    override fun toString(): String = when {
        port == null -> host
        ':' in host -> "[$host]:$port"
        else -> "$host:$port"
    }

    companion object {
        const val DEFAULT_PORT = 25565

        fun parse(raw: String): ServerAddress? {
            val value = raw.trim().lowercase(Locale.ROOT)
            if (value.isEmpty() || value.any { it.isWhitespace() || it == ',' || it == '/' }) return null
            val host: String
            val port: String?
            if (value.startsWith('[')) {
                val end = value.indexOf(']')
                if (end < 0) return null
                host = value.substring(1, end)
                val rest = value.substring(end + 1)
                port = when {
                    rest.isEmpty() -> null
                    rest.startsWith(':') -> rest.substring(1)
                    else -> return null
                }
            } else if (value.count { it == ':' } == 1) {
                host = value.substringBefore(':')
                port = value.substringAfter(':')
            } else {
                host = value
                port = null
            }
            val trimmedHost = host.trimEnd('.')
            if (trimmedHost.isEmpty()) return null
            if (port == null) return ServerAddress(trimmedHost, null)
            val number = port.toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            return ServerAddress(trimmedHost, number)
        }
    }
}

internal object ServerProfileRules {
    fun match(address: String, servers: Map<String, String>): String? {
        val actual = ServerAddress.parse(address) ?: return null
        val actualPort = actual.port ?: ServerAddress.DEFAULT_PORT
        var best: String? = null
        var bestScore = -1
        for ((server, profile) in servers) {
            val entry = ServerAddress.parse(server) ?: continue
            if (entry.port != null && entry.port != actualPort) continue
            if (actual.host != entry.host && !actual.host.endsWith("." + entry.host)) continue
            val score = entry.host.length * 2 + if (entry.port != null) 1 else 0
            if (score > bestScore) {
                bestScore = score
                best = profile
            }
        }
        return best
    }

    fun normalize(server: String): String? = ServerAddress.parse(server)?.toString()
}

internal interface ProfileOps {
    fun activeProfile(): String
    fun exists(profile: String): Boolean
    fun open(profile: String)
}

internal data class PendingRestore(val restoreTo: String, val switchedTo: String) {
    fun encode(): String = "$restoreTo\t$switchedTo"

    companion object {
        fun decode(raw: String): PendingRestore? {
            val parts = raw.trimEnd('\n', '\r').split('\t')
            if (parts.size != 2 || parts[0] == parts[1]) return null
            return PendingRestore(parts[0], parts[1])
        }
    }
}

internal interface RestoreStore {
    fun load(): PendingRestore?
    fun save(pending: PendingRestore)
    fun clear()
}

internal class ServerProfileSwitcher(private val ops: ProfileOps, private val store: RestoreStore) {
    var pending: PendingRestore? = null
        private set

    private var joined = false

    fun onJoin(address: String, servers: Map<String, String>): String? {
        if (joined) return null
        joined = true
        val target = ServerProfileRules.match(address, servers) ?: return null
        val active = ops.activeProfile()
        if (target == active || !ops.exists(target)) return null
        val previous = pending
        val restoreTo = previous?.takeIf { it.switchedTo == active }?.restoreTo ?: active
        if (restoreTo != target) track(PendingRestore(restoreTo, target))
        try {
            ops.open(target)
        } finally {
            if (ops.activeProfile() != target) track(previous)
        }
        return target
    }

    fun onLeave(): String? {
        joined = false
        return restorePending()
    }

    fun resume(): String? {
        pending = store.load()
        return restorePending()
    }

    private fun restorePending(): String? {
        val restore = pending ?: return null
        val restorable = ops.activeProfile() == restore.switchedTo && ops.exists(restore.restoreTo)
        if (restorable) ops.open(restore.restoreTo)
        track(null)
        return restore.restoreTo.takeIf { restorable }
    }

    fun onRenamed(oldProfile: String, newProfile: String) {
        val current = pending ?: return
        val renamed = PendingRestore(
            if (current.restoreTo == oldProfile) newProfile else current.restoreTo,
            if (current.switchedTo == oldProfile) newProfile else current.switchedTo,
        )
        if (renamed != current) track(renamed)
    }

    fun onDeleted(profile: String) {
        val current = pending ?: return
        if (current.restoreTo == profile || current.switchedTo == profile) track(null)
    }

    private fun track(next: PendingRestore?) {
        pending = next
        if (next == null) store.clear() else store.save(next)
    }
}
