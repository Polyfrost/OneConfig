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

package org.polyfrost.oneconfig.api.event.v1.events

import net.kyori.adventure.text.Component
import org.polyfrost.oneconfig.api.platform.v1.Platform

public abstract class ChatEvent : Event.Cancellable() {
    /**
     * Posted before a chat message is sent and signed, whether the player typed it or a mod sent it.
     * On 1.8.9 this includes commands, with their slash. Newer versions don't post it for commands.
     *
     * Handlers can change [message], and later handlers see the change. The chat history keeps what
     * the player typed.
     * - A message changed to start with a slash is run as a command on every version.
     * - A message changed to be blank isn't sent.
     * - A message changed to be longer than the game allows is cut off, and characters that can't be
     *   typed in the chat, such as `§`, are removed. The server would disconnect the player otherwise.
     *
     * Chat sent by a handler posts this event again and goes out before the message it handles.
     */
    public class Send public constructor(@JvmField public var message: String) : ChatEvent() {

        public operator fun component1(): String = message
    }

    public class Receive public constructor(public var message: Component) : ChatEvent() {

        public val fullyUnformattedMessage: String
            get() = Platform.i18n().getUnformattedText(message)

        public operator fun component1(): Component = message
    }
}
