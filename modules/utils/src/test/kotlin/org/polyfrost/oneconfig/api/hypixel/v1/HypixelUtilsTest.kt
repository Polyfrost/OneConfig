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

import net.hypixel.modapi.HypixelModAPI
import net.hypixel.modapi.packet.impl.serverbound.ServerboundPlayerInfoPacket
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.hypixel.v1.internal.HypixelApiInternals
import java.util.concurrent.atomic.AtomicInteger

class HypixelUtilsTest {

    @Test
    fun pollingDoesNotResendUnansweredRequests() {
        HypixelModAPI.getInstance().setPacketSender { p ->
            if (p is ServerboundPlayerInfoPacket) sent.incrementAndGet()
            true
        }

        for (_ in 0 until 10) HypixelUtils.getPlayerInfo().rank
        assertEquals(0, sent.get(), "requested while not on Hypixel")

        onHypixel = true
        for (_ in 0 until 10) HypixelUtils.getPlayerInfo().rank
        assertEquals(1, sent.get(), "resent while the reply was pending")
    }

    class FakeInternals : HypixelApiInternals {
        override fun postLocationEvent() {
        }

        override val isOnHypixel: Boolean
            get() = onHypixel
    }

    private companion object {
        private val sent = AtomicInteger()
        @Volatile private var onHypixel: Boolean = false
    }
}
