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

import io.netty.channel.embedded.EmbeddedChannel
import net.minecraft.network.Connection
import net.minecraft.network.protocol.Packet
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.PacketEvent
import java.util.function.Consumer

//? if > 1.8.9 {
import net.minecraft.network.ConnectionProtocol
import net.minecraft.network.PacketListener
import net.minecraft.network.protocol.PacketFlow
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket
import net.minecraft.network.protocol.game.ServerboundChatAckPacket
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket
import java.lang.reflect.Proxy

//? if >= 1.21.11 {
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket
//?}
//?} else {
/*import net.minecraft.network.PacketFlow
import net.minecraft.network.packet.c2s.play.KeepAliveC2SPacket
import net.minecraft.network.packet.c2s.play.SelectSlotC2SPacket

*///?}

class SendPacketEventTest {
    private val posted = ArrayList<Packet<*>>()
    private var cancel = false
    private val handler = EventManager.register(PacketEvent.Send::class.java, Consumer { event ->
        posted.add(event.getPacket())
        event.cancelled = cancel
    })

    @AfterEach
    fun unregister() {
        EventManager.INSTANCE.unregister(handler)
    }

    @Test
    fun postsOncePerPacketForEveryOverload() {
        val connection = connection(PacketFlow.CLIENTBOUND)
        val queued = slotPacket()
        connection.send(queued)
        val channel = EmbeddedChannel(connection)
        val plain = slotPacket()
        connection.send(plain)
        val withListener = slotPacket()
        connection.send(withListener, null)
        val expected = arrayListOf(queued, plain, withListener)
        //? if > 1.8.9 {
        val unflushed = slotPacket()
        connection.send(unflushed, null, false)
        connection.flushChannel()
        expected.add(unflushed)
        //?}

        assertEquals(expected, posted)
        assertEquals(expected, sent(channel))
    }

    @Test
    fun cancellingDropsThePacket() {
        val connection = connection(PacketFlow.CLIENTBOUND)
        val channel = EmbeddedChannel(connection)
        cancel = true
        connection.send(slotPacket())

        assertEquals(emptyList<Any>(), sent(channel))
    }

    @Test
    fun cancellingKeepsPacketsTheConnectionNeeds() {
        val connection = connection(PacketFlow.CLIENTBOUND)
        val channel = EmbeddedChannel(connection)
        cancel = true
        val required = listOf<Packet<*>>(
            //~ if = 1.8.9 'ServerboundKeepAlivePacket' -> 'KeepAliveC2SPacket'
            ServerboundKeepAlivePacket(1),
            //? if > 1.8.9 {
            //~ if >= 26.3 '(1)' -> '(1, 0.0, 0.0, 0.0, 0f, 0f)'
            ServerboundAcceptTeleportationPacket(1, 0.0, 0.0, 0.0, 0f, 0f),
            ServerboundChatAckPacket(1),
            //?}
            //? if >= 1.21.11 {
            ServerboundPlayerLoadedPacket(),
            ServerboundClientTickEndPacket.INSTANCE,
            //?}
        )
        required.forEach { connection.send(it) }

        assertEquals(required, posted)
        assertEquals(required, sent(channel))
    }

    //? if > 1.8.9 {
    @Test
    fun chatSentByAHandlerFollowsTheChatItHandles() {
        val connection = connection(PacketFlow.CLIENTBOUND)
        val channel = EmbeddedChannel(connection)
        val first = ServerboundChatAckPacket(1)
        val second = ServerboundChatAckPacket(2)
        val replier = EventManager.register(PacketEvent.Send::class.java, Consumer { event ->
            if (event.getPacket<Any>() === first) connection.send(second)
        })
        connection.send(first)
        replier.unregister()

        assertEquals(listOf(first, second), sent(channel))
    }
    //?}

    @Test
    fun ignoresTheIntegratedServer() {
        val connection = connection(PacketFlow.SERVERBOUND)
        val channel = EmbeddedChannel(connection)
        cancel = true
        val packet = slotPacket()
        connection.send(packet)

        assertEquals(emptyList<Any>(), posted)
        assertEquals(listOf(packet), sent(channel))
    }

    private fun connection(receiving: PacketFlow): Connection {
        val connection = Connection(receiving)
        //? if > 1.8.9 {
        val listener = Connection::class.java.getDeclaredField("packetListener")
        listener.isAccessible = true
        listener.set(connection, Proxy.newProxyInstance(PacketListener::class.java.classLoader, arrayOf(PacketListener::class.java)) { _, method, _ ->
            if (method.name == "protocol") ConnectionProtocol.PLAY else null
        })
        //?}
        return connection
    }

    //~ if = 1.8.9 'ServerboundSetCarriedItemPacket' -> 'SelectSlotC2SPacket'
    private fun slotPacket(): Packet<*> = ServerboundSetCarriedItemPacket(1)

    private fun sent(channel: EmbeddedChannel): List<Any> {
        channel.runPendingTasks()
        return generateSequence<Any> { channel.readOutbound() }.toList()
    }
}
