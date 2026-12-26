@file:OptIn(ExperimentalOneConfigUiApi::class)
// implements the deprecated PlayerSkinLayers bridge that PlayerHead still exposes
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import java.util.UUID
import java.util.WeakHashMap
import org.polyfrost.compose.minecraft.mc.McHeadStyle
import org.polyfrost.compose.minecraft.mc.McPlayerFace
import org.polyfrost.compose.minecraft.mc.McPlayerFaces
import org.polyfrost.compose.minecraft.mc.McSkinLayers
import org.polyfrost.compose.minecraft.mc.McSkinLayersResult
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.PlayerSkinLayers
import org.polyfrost.oneconfig.api.ui.v1.components.PlayerSkinLayersResult

class OneConfigUIPlayerHeadBridgeImpl : OneConfigUIPlayerHeadBridge {
    private val wrapped = WeakHashMap<McSkinLayers, PlayerSkinLayers>()

    override val revision: Int
        get() = McPlayerFaces.revision + Platform.player().revision()

    override fun head(id: UUID?): PolyBitmap? = overriddenLayers(id)?.flattened ?: McPlayerFaces.face(id)

    override fun defaultHead(id: UUID): PolyBitmap? = McPlayerFaces.defaultLayers(id)?.flattened

    override fun localPlayerId(): UUID? = runCatching { Platform.player().uuid() }.getOrNull()

    override fun localPlayerName(): String? = runCatching { Platform.player().displayName() }.getOrNull()

    override fun skinTexture(id: UUID): String? = runCatching { Platform.player().displaySkinTexture(id) }.getOrNull()

    override fun skinLayers(id: UUID): PlayerSkinLayers? {
        overriddenLayers(id)?.let { return wrap(it) }
        val texture = runCatching { Platform.player().skinTexture(id) }.getOrNull() ?: return null
        return McPlayerFaces.layers(id)?.takeIf { it.texture == texture }?.let(::wrap)
    }

    override fun skinLayers(texture: String): PlayerSkinLayersResult = when (val result = McPlayerFaces.layers(texture)) {
        is McSkinLayersResult.Loaded -> PlayerSkinLayersResult.Loaded(wrap(result.layers))
        McSkinLayersResult.Pending -> PlayerSkinLayersResult.Pending
        McSkinLayersResult.Unreadable -> PlayerSkinLayersResult.Unreadable
    }

    @Composable
    override fun Face(id: UUID?, modifier: Modifier, size: Dp, shape: Shape, layered: Boolean, ring: Color?, ringWidth: Dp) {
        val style = if (layered) McHeadStyle.LAYERED else McHeadStyle.FLAT
        val overridden = overriddenLayers(id)
        if (overridden != null) McPlayerFace(overridden, style, modifier, size, shape = shape, ring = ring, ringWidth = ringWidth)
        else McPlayerFace(id, style, modifier, size, shape = shape, ring = ring, ringWidth = ringWidth)
    }

    private fun overriddenLayers(id: UUID?): McSkinLayers? {
        val target = id ?: localPlayerId() ?: return null
        val player = Platform.player()
        if (!player.overridesSkin(target)) return null
        val texture = player.displaySkinTexture(target) ?: return McPlayerFaces.defaultLayers(target)
        return (McPlayerFaces.layers(texture) as? McSkinLayersResult.Loaded)?.layers ?: McPlayerFaces.defaultLayers(target)
    }

    private fun wrap(layers: McSkinLayers): PlayerSkinLayers =
        synchronized(wrapped) { wrapped.getOrPut(layers) { PlayerSkinLayers(layers.texture, layers.face, layers.hat) } }
}
