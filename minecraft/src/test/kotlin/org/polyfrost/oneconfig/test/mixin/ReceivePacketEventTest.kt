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

package org.polyfrost.oneconfig.test.mixin

//? if > 1.8.9 {
import io.netty.channel.embedded.EmbeddedChannel
import net.minecraft.network.Connection
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.PacketFlow
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBundlePacket
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.PacketEvent
import java.lang.reflect.Proxy
import java.util.function.Consumer

class ReceivePacketEventTest {
    private val posted = ArrayList<Packet<*>>()
    private val handled = ArrayList<List<Packet<*>>>()
    private val cancelled = HashSet<Packet<*>>()
    private val handler = EventManager.register(PacketEvent.Receive::class.java, Consumer { event ->
        val packet = event.getPacket<Packet<*>>()
        posted.add(packet)
        event.cancelled = packet in cancelled
    })

    private val first = ClientboundKeepAlivePacket(1)
    private val second = ClientboundKeepAlivePacket(2)
    private val bundle = ClientboundBundlePacket(listOf(first, second))

    @AfterEach
    fun unregister() {
        EventManager.INSTANCE.unregister(handler)
    }

    @Test
    fun postsTheBundleThenItsPackets() {
        receive()

        assertEquals(listOf<Packet<*>>(bundle, first, second), posted)
        assertEquals(listOf(listOf<Packet<*>>(first, second)), handled)
    }

    @Test
    fun cancellingABundledPacketKeepsTheOthers() {
        cancelled.add(first)
        receive()

        assertEquals(listOf(listOf<Packet<*>>(second)), handled)
    }

    @Test
    fun cancellingTheBundleDropsAllOfIt() {
        cancelled.add(bundle)
        receive()

        assertEquals(listOf<Packet<*>>(bundle), posted)
        assertEquals(emptyList<List<Packet<*>>>(), handled)
    }

    private fun receive() {
        val connection = Connection(PacketFlow.CLIENTBOUND)
        val type = ClientGamePacketListener::class.java
        val listener = Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, args ->
            when (method.name) {
                "shouldHandleMessage" -> true

                "handleBundlePacket" -> {
                    handled.add((args[0] as ClientboundBundlePacket).subPackets().toList())
                    null
                }

                else -> null
            }
        }
        Connection::class.java.getDeclaredField("packetListener").apply { isAccessible = true }.set(connection, listener)
        EmbeddedChannel(connection).writeInbound(bundle)
    }
}
//?}
