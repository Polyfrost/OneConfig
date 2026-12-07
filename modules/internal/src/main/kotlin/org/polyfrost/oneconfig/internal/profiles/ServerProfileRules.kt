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

internal class ServerProfileSwitcher(private val ops: ProfileOps) {
    var restoreTo: String? = null
        private set
    var switchedTo: String? = null
        private set

    private var joined = false

    fun onJoin(address: String, servers: Map<String, String>): String? {
        if (joined) return null
        joined = true
        val target = ServerProfileRules.match(address, servers) ?: return null
        val active = ops.activeProfile()
        if (target == active || !ops.exists(target)) return null
        ops.open(target)
        restoreTo = active
        switchedTo = target
        return target
    }

    fun onLeave(): String? {
        val previous = restoreTo
        val switched = switchedTo
        joined = false
        restoreTo = null
        switchedTo = null
        if (previous == null || switched == null) return null
        if (ops.activeProfile() != switched || previous == switched || !ops.exists(previous)) return null
        ops.open(previous)
        return previous
    }

    fun onRenamed(oldProfile: String, newProfile: String) {
        if (restoreTo == oldProfile) restoreTo = newProfile
        if (switchedTo == oldProfile) switchedTo = newProfile
    }

    fun onDeleted(profile: String) {
        if (restoreTo == profile || switchedTo == profile) {
            restoreTo = null
            switchedTo = null
        }
    }
}
