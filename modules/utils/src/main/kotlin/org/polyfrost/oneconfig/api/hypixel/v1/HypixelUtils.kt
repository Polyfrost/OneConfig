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

package org.polyfrost.oneconfig.api.hypixel.v1

import net.hypixel.data.rank.MonthlyPackageRank
import net.hypixel.data.rank.PackageRank
import net.hypixel.data.rank.PlayerRank
import net.hypixel.data.type.GameType
import net.hypixel.data.type.LobbyType
import net.hypixel.data.type.ServerType
import net.hypixel.modapi.HypixelModAPI
import net.hypixel.modapi.packet.ClientboundHypixelPacket
import net.hypixel.modapi.packet.impl.clientbound.ClientboundPartyInfoPacket
import net.hypixel.modapi.packet.impl.clientbound.ClientboundPlayerInfoPacket
import net.hypixel.modapi.packet.impl.clientbound.event.ClientboundLocationPacket
import net.hypixel.modapi.packet.impl.serverbound.ServerboundPartyInfoPacket
import net.hypixel.modapi.packet.impl.serverbound.ServerboundPlayerInfoPacket
import org.apache.logging.log4j.LogManager
import org.jetbrains.annotations.ApiStatus
import org.jetbrains.annotations.MustBeInvokedByOverriders
import org.jetbrains.annotations.Unmodifiable
import org.polyfrost.oneconfig.api.hypixel.v1.internal.HypixelApiInternals
import java.util.Collections
import java.util.Optional
import java.util.ServiceLoader
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Hypixel API wrapper for OneConfig
 *
 * When this class is first referenced it will set up the Hypixel API handlers for you
 *
 * After that all the methods for sending and receiving packets
 * are available directly from their classes such as [HypixelModAPI.createHandler]
 *
 * This class is a simple wrapper around this functionality and gives a simple way to access the Hypixel API
 *
 * @implNote the actual registration of the hello and disconnect handlers is done in HypixelApiInternals
 *
 * The location event subscription is set up when this class is initialized
 *
 * This is lazily initialized
 * and so this class or HypixelApiInternals needs to be referenced in order for the packet handlers to be registered
 */
public class HypixelUtils private constructor() {
    private var info: PlayerInfo? = null
    private var partyInfo: PartyInfo? = null
    /**
     * This is eagerly initialized because [ClientboundLocationPacket] is
     * event based so we have to subscribe before the first location change
     * rather than on the first call to [getLocation]
     */
    private val location = Location()

    // public because Kotlin does not let public classes extend a protected one
    public abstract class InfoBase<T : ClientboundHypixelPacket> protected constructor() {
        private var received: T? = null
        private var nextRequestNanos = System.nanoTime()

        init {
            LOGGER.info("Registering {} packet handler", packetClass.simpleName)
            HypixelModAPI.getInstance().createHandler(packetClass, this::onPacket)
            requestIfDue()
        }

        @ApiStatus.Internal
        public abstract fun update()

        final override fun toString(): String = received.toString()

        public open val packet: T?
            get() {
                if (received == null) requestIfDue()
                return received
            }

        // getters may be polled every frame, so don't resend while a reply is pending, after an error reply, or off Hypixel
        private fun requestIfDue() {
            val now = System.nanoTime()
            if (!isHypixel() || now - nextRequestNanos < 0) return
            nextRequestNanos = now + REQUEST_COOLDOWN_NANOS
            update()
        }

        @MustBeInvokedByOverriders
        protected open fun onPacket(packet: T) {
            received = packet
        }

        internal open fun clear() {
            received = null
        }

        protected abstract val packetClass: Class<T>

        private companion object {
            private val REQUEST_COOLDOWN_NANOS = TimeUnit.SECONDS.toNanos(5)
        }
    }

    public class PartyInfo : InfoBase<ClientboundPartyInfoPacket>() {

        override fun update() {
            HypixelModAPI.getInstance().sendPacket(ServerboundPartyInfoPacket())
        }

        public val isInParty: Boolean
            get() = packet?.isInParty == true

        public val partySize: Int
            get() = packet?.memberMap?.size ?: 0

        public val members: @Unmodifiable Map<UUID, ClientboundPartyInfoPacket.PartyMember>
            get() = packet?.memberMap ?: Collections.emptyMap()

        override val packetClass: Class<ClientboundPartyInfoPacket>
            get() = ClientboundPartyInfoPacket::class.java
    }

    public class PlayerInfo : InfoBase<ClientboundPlayerInfoPacket>() {
        override fun update() {
            HypixelModAPI.getInstance().sendPacket(ServerboundPlayerInfoPacket())
        }

        public val rank: Optional<PlayerRank>
            get() = packet?.let { Optional.of(it.playerRank) } ?: Optional.empty()

        public val packageRank: Optional<PackageRank>
            get() = packet?.let { Optional.of(it.packageRank) } ?: Optional.empty()

        public val monthlyPackageRank: Optional<MonthlyPackageRank>
            get() = packet?.let { Optional.of(it.monthlyPackageRank) } ?: Optional.empty()

        public val prefix: Optional<String>
            get() = packet?.prefix ?: Optional.empty()

        override val packetClass: Class<ClientboundPlayerInfoPacket>
            get() = ClientboundPlayerInfoPacket::class.java
    }

    public class Location internal constructor() : InfoBase<ClientboundLocationPacket>() {
        internal var last: ClientboundLocationPacket? = null

        init {
            HypixelModAPI.getInstance().subscribeToEventPacket(ClientboundLocationPacket::class.java)
        }

        override fun update() {
            // no op as event based
        }

        override fun onPacket(packet: ClientboundLocationPacket) {
            last = this.packet
            super.onPacket(packet)
            internals.postLocationEvent()
        }

        public val lastServerName: Optional<String>
            get() = last?.let { Optional.of(it.serverName) } ?: Optional.empty()

        public val serverName: Optional<String>
            get() = packet?.let { Optional.of(it.serverName) } ?: Optional.empty()

        public val lastLobbyName: Optional<String>
            get() = last?.lobbyName ?: Optional.empty()

        public val lobbyName: Optional<String>
            get() = packet?.lobbyName ?: Optional.empty()

        public val lastMapName: Optional<String>
            get() = last?.map ?: Optional.empty()

        public val mapName: Optional<String>
            get() = packet?.map ?: Optional.empty()

        public val lastMode: Optional<String>
            get() = last?.mode ?: Optional.empty()

        public val mode: Optional<String>
            get() = packet?.mode ?: Optional.empty()

        public val lastServerType: Optional<ServerType>
            get() = last?.serverType ?: Optional.empty()

        public val serverType: Optional<ServerType>
            get() = packet?.serverType ?: Optional.empty()

        public fun wasInLobby(): Boolean = lastServerType.orElse(null) is LobbyType

        public fun inLobby(): Boolean = serverType.orElse(null) is LobbyType

        public fun wasInGame(): Boolean = !wasInLobby()

        public fun inGame(): Boolean = !inLobby()

        public val lastGameType: Optional<GameType>
            get() = lastServerType.filter(GameType::class.java::isInstance).map(GameType::class.java::cast)

        public val gameType: Optional<GameType>
            get() = serverType.filter(GameType::class.java::isInstance).map(GameType::class.java::cast)

        override val packetClass: Class<ClientboundLocationPacket>
            get() = ClientboundLocationPacket::class.java
    }

    public companion object {
        private val LOGGER = LogManager.getLogger("OneConfig/HypixelUtils")
        private val internals = ServiceLoader.load(HypixelApiInternals::class.java, HypixelApiInternals::class.java.classLoader).iterator().next()
        private val INSTANCE = HypixelUtils()

        @JvmStatic
        public fun isHypixel(): Boolean = internals.isOnHypixel

        @JvmStatic
        public fun getPlayerInfo(): PlayerInfo = INSTANCE.info ?: PlayerInfo().also { INSTANCE.info = it }

        @JvmStatic
        public fun getPartyInfo(): PartyInfo = INSTANCE.partyInfo ?: PartyInfo().also { INSTANCE.partyInfo = it }

        @JvmStatic
        public fun getLocation(): Location = INSTANCE.location

        @ApiStatus.Internal
        @JvmStatic
        public fun reset() {
            INSTANCE.info?.clear()
            INSTANCE.partyInfo?.clear()
            INSTANCE.location.clear()
            INSTANCE.location.last = null
        }
    }
}
