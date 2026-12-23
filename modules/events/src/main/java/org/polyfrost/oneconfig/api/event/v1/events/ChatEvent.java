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

package org.polyfrost.oneconfig.api.event.v1.events;

import dev.deftu.textile.Text;
import net.kyori.adventure.text.Component;
import org.polyfrost.oneconfig.api.platform.v1.Platform;

public abstract class ChatEvent extends Event.Cancellable {
    public static final class Send extends ChatEvent {
        public final String message;

        public Send(String message) {
            this.message = message;
        }

        public String component1() {
            return message;
        }
    }

    public static final class Receive extends ChatEvent {
        private Text text;
        private Component message;

        public Receive(Text text) {
            this.text = text;
        }

        @Deprecated
        public Receive(Component message) {
            setMessage(message);
        }

        public String getFullyUnformattedMessage() {
            return Platform.i18n().getUnformattedText(text);
        }

        public Text getText() {
            return text;
        }

        public void setText(Text text) {
            this.text = text;
            this.message = null;
        }

        @Deprecated
        public Component getMessage() {
            if (message == null) message = Platform.compatibility().toAdventure(text);
            return message;
        }

        @Deprecated
        public void setMessage(Component message) {
            if (message == this.message) return;
            this.text = Platform.compatibility().fromAdventure(message);
            this.message = message;
        }

        @Deprecated
        public Component component1() {
            return getMessage();
        }
    }
}
