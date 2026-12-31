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

import net.minecraft.client.multiplayer.ClientPacketListener
import net.minecraft.network.protocol.Packet
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.ChatEvent
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler
import sun.misc.Unsafe
import java.util.function.Consumer

//? if > 1.8.9 {
import net.minecraft.SharedConstants
import net.minecraft.network.chat.LastSeenMessagesTracker
import net.minecraft.network.chat.SignedMessageChain
import net.minecraft.network.protocol.game.ServerboundChatPacket
import net.minecraft.server.Bootstrap
//?} else {
/*import net.minecraft.client.player.LocalPlayer
import net.minecraft.network.packet.c2s.play.ChatMessageC2SPacket
import net.ornithemc.osl.commands.api.client.ClientCommands
import net.ornithemc.osl.commands.impl.client.ClientCommandsImpl
*///?}

class ChatSendEventTest {
    private val handlers = ArrayList<EventHandler<*>>()

    @AfterEach
    fun unregister() {
        handlers.forEach { it.unregister() }
    }

    @Test
    fun sendsTheMessageUnchangedByDefault() {
        onSend { }

        assertEquals(listOf("hello"), send("hello"))
    }

    @Test
    fun laterHandlersSeeAndExtendTheChange() {
        repeat(2) { onSend { event -> event.message += "!" } }

        assertEquals(listOf("hello!!"), send("hello"))
    }

    @Test
    fun aCancelledMessageIsNotSent() {
        onSend {
            it.message = "changed"
            it.cancelled = true
        }

        assertEquals(emptyList<String>(), send("hello"))
    }

    @Test
    fun aMessageChangedToBlankIsNotSent() {
        onSend { it.message = " " }

        assertEquals(emptyList<String>(), send("hello"))
    }

    @Test
    fun removesCharactersThatCannotBeTyped() {
        onSend { it.message = "§a${it.message}\n" }

        assertEquals(listOf("ahello"), send("hello"))
    }

    @Test
    fun cutsOffAMessageThatBecameTooLong() {
        onSend { it.message = "a".repeat(1000) }

        //? if > 1.8.9 {
        val limit = 256
        //?} else
        //val limit = 100
        assertEquals(listOf("a".repeat(limit)), send("hello"))
    }

    @Test
    fun runsAMessageChangedToACommand() {
        onSend { it.message = "/warp ${it.message}" }

        assertEquals(listOf("/warp hub"), send("hub"))
    }

    @Test
    fun chatSentByAHandlerGoesOutUnmixed() {
        val sender = Sender()
        onSend {
            if (it.message == "hello") {
                sender.chat("first")
                it.message = "second"
            }
        }
        sender.chat("hello")

        assertEquals(listOf("first", "second"), sender.sent)
    }

    private fun onSend(handler: (ChatEvent.Send) -> Unit) {
        handlers += EventManager.register(ChatEvent.Send::class.java, Consumer { handler(it) })
    }

    private fun send(message: String): List<String> = Sender().run {
        chat(message)
        sent
    }

    private class Sender {
        val sent = ArrayList<String>()
        private val connection = allocate(RecordingConnection::class.java).also { it.sent = sent }

        //? if > 1.8.9 {
        private val signed = ArrayList<String>()

        init {
            connection.setField(LastSeenMessagesTracker(20))
            connection.setField(SignedMessageChain.Encoder { body ->
                signed += body.content()
                null
            })
        }

        fun chat(message: String) {
            connection.sendChat(message)
            assertEquals(sent.filterNot { it.startsWith("/") }, signed)
        }
        //?} else {
        /*private val player = allocate(LocalPlayer::class.java).also { it.setField<ClientPacketListener>(connection) }

        fun chat(message: String) = player.sendChat(message)
        *///?}
    }

    // allocated without running this constructor, as a real connection needs a running client
    //~ if = 1.8.9 '(unused(), unused(), unused())' -> '(unused(), unused(), unused(), unused())'
    private class RecordingConnection : ClientPacketListener(unused(), unused(), unused()) {
        var sent: MutableList<String>? = null

        //~ if = 1.8.9 'send' -> 'sendPacket'
        override fun send(packet: Packet<*>) {
            //~ if = 1.8.9 'ServerboundChatPacket' -> 'ChatMessageC2SPacket'
            sent?.add((packet as ServerboundChatPacket).message)
        }

        //? if > 1.8.9 {
        override fun sendCommand(command: String) {
            sent?.add("/$command")
        }
        //?}
    }

    companion object {
        //? if > 1.8.9 {
        // the connection's class loads registries
        @JvmStatic
        @BeforeAll
        fun bootstrap() {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
        }
        //?} else {
        /*@JvmStatic
        @BeforeAll
        fun setUpClientCommands() = ClientCommandsImpl.init(ClientCommands.Selection.MULTIPLAYER)
        *///?}

        private val unsafe = Unsafe::class.java.getDeclaredField("theUnsafe").run {
            isAccessible = true
            get(null) as Unsafe
        }

        private fun <T> unused(): T = error("only allocated")

        private fun <T> allocate(type: Class<T>): T = type.cast(unsafe.allocateInstance(type))

        private inline fun <reified T : Any> Any.setField(value: T) {
            generateSequence<Class<*>>(javaClass) { it.superclass }
                .flatMap { it.declaredFields.asSequence() }
                .first { it.type == T::class.java }
                .apply { isAccessible = true }
                .set(this, value)
        }
    }
}
