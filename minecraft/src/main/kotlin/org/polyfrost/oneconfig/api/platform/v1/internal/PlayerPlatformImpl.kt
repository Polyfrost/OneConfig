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

package org.polyfrost.oneconfig.api.platform.v1.internal

import java.util.UUID
import net.minecraft.client.Minecraft
import org.polyfrost.compose.minecraft.mc.McPlayerFaces
import org.polyfrost.oneconfig.api.platform.v1.PlayerPlatform

class PlayerPlatformImpl : PlayerPlatform {
    override fun name(): String = Minecraft.getInstance().user.name

    override fun uuid(): UUID =
        McPlayerFaces.localPlayerId() ?: UUID.nameUUIDFromBytes("OfflinePlayer:${name()}".toByteArray(Charsets.UTF_8))

    override fun displayName(): String = name()

    override fun displaySkinTexture(id: UUID): String? = skinTexture(id)

    override fun displaySlimSkin(id: UUID): Boolean = slimSkin(id)

    override fun displayCapeTexture(id: UUID): String? = capeTexture(id)

    override fun overridesSkin(id: UUID): Boolean = false

    override fun revision(): Int = 0

    override fun skinTexture(id: UUID): String? {
        val mc = Minecraft.getInstance()
        //? if > 1.8.9 {
        val skin = mc.player?.takeIf { it.uuid == id }?.skin ?: mc.connection?.getPlayerInfo(id)?.skin ?: return null
        //? if >= 1.21.10 {
        return skin.body().texturePath().toString()
        //?} else
        //return skin.texture().toString()
        //?} else {
        /*mc.player?.takeIf { it.uuid == id }?.let { return it.skin.texturePath().toString() }
        return mc.networkHandler?.getOnlinePlayer(id)?.skinTexture?.toString()
        *///?}
    }

    override fun capeTexture(id: UUID): String? {
        val mc = Minecraft.getInstance()
        //? if > 1.8.9 {
        val skin = mc.player?.takeIf { it.uuid == id }?.skin ?: mc.connection?.getPlayerInfo(id)?.skin ?: return null
        //? if >= 1.21.10 {
        return skin.cape()?.texturePath()?.toString()
        //?} else
        //return skin.capeTexture()?.toString()
        //?} else {
        /*mc.player?.takeIf { it.uuid == id }?.let { return it.capeTextureLocation?.toString() }
        return mc.networkHandler?.getOnlinePlayer(id)?.capeTexture?.toString()
        *///?}
    }

    override fun slimSkin(id: UUID): Boolean {
        val mc = Minecraft.getInstance()
        //? if > 1.8.9 {
        val skin = mc.player?.takeIf { it.uuid == id }?.skin ?: mc.connection?.getPlayerInfo(id)?.skin ?: return false
        return skin.model().name == "SLIM"
        //?} else {
        /*mc.player?.takeIf { it.uuid == id }?.let { return it.modelType == "slim" }
        return mc.networkHandler?.getOnlinePlayer(id)?.modelType == "slim"
        *///?}
    }
}
