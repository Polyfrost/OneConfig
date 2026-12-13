@file:OptIn(ExperimentalOneConfigUiApi::class)
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.runtime.mutableIntStateOf
import java.util.UUID
import java.util.WeakHashMap
import org.polyfrost.compose.minecraft.mc.McPlayerFaces
import org.polyfrost.compose.minecraft.mc.McSkinLayers
import org.polyfrost.compose.minecraft.mc.McSkinLayersResult
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.PlayerSkinLayers
import org.polyfrost.oneconfig.api.ui.v1.components.PlayerSkinLayersResult
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier

class OneConfigUIPlayerHeadBridgeImpl : OneConfigUIPlayerHeadBridge {
    private val wrapped = WeakHashMap<McSkinLayers, PlayerSkinLayers>()

    private val offlineHeads = HashMap<UUID, PolyBitmap?>()
    private val offlineRevision = mutableIntStateOf(0)

    override val revision: Int
        get() = McPlayerFaces.revision + offlineRevision.intValue

    override fun head(id: UUID?): PolyBitmap? {
        if (fetchAllowed()) return McPlayerFaces.face(id)
        val target = id ?: localPlayerId() ?: return null
        val loaded = skinTexture(target)?.let { McPlayerFaces.layers(it) } as? McSkinLayersResult.Loaded
        val head = loaded?.layers?.flattened ?: defaultHead(target)
        val changed = synchronized(offlineHeads) {
            val known = target in offlineHeads
            val previous = offlineHeads.put(target, head)
            known && previous !== head
        }
        if (changed) offlineRevision.intValue++
        return head
    }

    override fun defaultHead(id: UUID): PolyBitmap? = McPlayerFaces.defaultLayers(id)?.flattened

    override fun localPlayerId(): UUID? = McPlayerFaces.localPlayerId()

    override fun localPlayerName(): String? = runCatching { Minecraft.getInstance().user.name }.getOrNull()

    override fun skinTexture(id: UUID): String? = runCatching { clientSkinLocation(id) }.getOrNull()?.toString()

    override fun skinLayers(id: UUID): PlayerSkinLayers? {
        val texture = skinTexture(id) ?: return null
        if (!fetchAllowed()) return (skinLayers(texture) as? PlayerSkinLayersResult.Loaded)?.layers
        return McPlayerFaces.layers(id)?.takeIf { it.texture == texture }?.let(::wrap)
    }

    override fun skinLayers(texture: String): PlayerSkinLayersResult = when (val result = McPlayerFaces.layers(texture)) {
        is McSkinLayersResult.Loaded -> PlayerSkinLayersResult.Loaded(wrap(result.layers))
        McSkinLayersResult.Pending -> PlayerSkinLayersResult.Pending
        McSkinLayersResult.Unreadable -> PlayerSkinLayersResult.Unreadable
    }

    // McPlayerFaces asks Mojang for any skin the client has not loaded, so the offscreen warm-up must not reach it
    private fun fetchAllowed(): Boolean = OneConfigConfig.allowNetworkRequests && !OneConfigUIScreen.warmBusy()

    private fun wrap(layers: McSkinLayers): PlayerSkinLayers =
        synchronized(wrapped) { wrapped.getOrPut(layers) { PlayerSkinLayers(layers.texture, layers.face, layers.hat) } }

    private fun clientSkinLocation(id: UUID): Identifier? {
        val mc = Minecraft.getInstance()
        //? if > 1.8.9 {
        val skin = mc.player?.takeIf { it.uuid == id }?.skin ?: mc.connection?.getPlayerInfo(id)?.skin ?: return null
        //? if >= 1.21.10 {
        return skin.body().texturePath()
        //?} else
        //return skin.texture()
        //?} else {
        /*mc.player?.takeIf { it.uuid == id }?.let { return it.skin.texturePath() }
        return mc.networkHandler?.getOnlinePlayer(id)?.skinTexture
        *///?}
    }
}
