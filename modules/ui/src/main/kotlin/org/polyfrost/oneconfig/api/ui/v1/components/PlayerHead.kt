@file:OptIn(ExperimentalOneConfigUiApi::class, InternalOneConfigUiApi::class)

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import org.polyfrost.compose.backend.asComposeImageBitmap
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.compose.render.outerBorder
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.playerHeadBridge
import java.lang.ref.WeakReference
import java.util.UUID
import java.util.WeakHashMap
import kotlin.math.ceil

@ExperimentalOneConfigUiApi
public object PlayerHeads {
    @Deprecated(MOVED, ReplaceWith("McPlayerFaces.face(id)?.asComposeImageBitmap()", FACES, IMAGE))
    @JvmStatic
    public fun face(id: UUID): ImageBitmap? = head(id)?.image()

    @Deprecated(MOVED, ReplaceWith("McPlayerFaces.defaultLayers(id)?.flattened?.asComposeImageBitmap()", FACES, IMAGE))
    @JvmStatic
    public fun defaultFace(id: UUID): ImageBitmap? = defaultHead(id)?.image()

    @Deprecated(MOVED, ReplaceWith("McPlayerFaces.defaultLayers(id)?.flattened", FACES))
    @JvmStatic
    public fun defaultBitmap(id: UUID): PolyBitmap? = defaultHead(id)

    @Deprecated(MOVED, ReplaceWith("playerId?.let { McPlayerFaces.face(it) }", FACES))
    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun bitmap(playerId: UUID?): PolyBitmap? = playerId?.let { head(it) }

    @Deprecated(MOVED, ReplaceWith("McPlayerFaces.face(id)?.asComposeImageBitmap()", FACES, IMAGE))
    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun face(id: UUID, preferLoadedSkin: Boolean): ImageBitmap? = head(id)?.image()

    @Deprecated(MOVED, ReplaceWith("playerId?.let { McPlayerFaces.face(it) }", FACES))
    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun bitmap(playerId: UUID?, preferLoadedSkin: Boolean): PolyBitmap? = playerId?.let { head(it) }

    @Deprecated(MOVED, ReplaceWith("McPlayerFaces.localPlayerId()", FACES))
    @JvmStatic
    public fun localPlayerId(): UUID? = localId()

    @JvmStatic
    public fun localPlayerName(): String? = runCatching { playerHeadBridge()?.localPlayerName() }.getOrNull()

    @Deprecated(MOVED, ReplaceWith("McPlayerFaces.face(null)?.asComposeImageBitmap()", FACES, IMAGE))
    @JvmStatic
    public fun localFace(): ImageBitmap? = localId()?.let { head(it) }?.image()

    @JvmStatic
    public fun skinTexture(id: UUID): String? = runCatching { playerHeadBridge()?.skinTexture(id) }.getOrNull()

    @Deprecated(MOVED, ReplaceWith("McPlayerFaces.layers(id)", FACES))
    // keeps the deprecated PlayerSkinLayers API until mods move to McPlayerFaces
    @Suppress("DEPRECATION")
    @JvmStatic
    public fun skinLayers(id: UUID): PlayerSkinLayers? = runCatching { playerHeadBridge()?.skinLayers(id) }.getOrNull()

    @Deprecated(MOVED, ReplaceWith("McPlayerFaces.layers(texture)", FACES))
    // keeps the deprecated PlayerSkinLayers API until mods move to McPlayerFaces
    @Suppress("DEPRECATION")
    @JvmStatic
    public fun skinLayers(texture: String): PlayerSkinLayersResult =
        runCatching { playerHeadBridge()?.skinLayers(texture) }.getOrNull() ?: PlayerSkinLayersResult.Unreadable
}

@Deprecated(MOVED, ReplaceWith("McSkinLayersResult", "org.polyfrost.compose.minecraft.mc.McSkinLayersResult"))
// keeps the deprecated PlayerSkinLayers API until mods move to McPlayerFaces
@Suppress("DEPRECATION")
@ExperimentalOneConfigUiApi
public sealed interface PlayerSkinLayersResult {
    public data object Pending : PlayerSkinLayersResult

    public data object Unreadable : PlayerSkinLayersResult

    public class Loaded(public val layers: PlayerSkinLayers) : PlayerSkinLayersResult
}

@Deprecated(MOVED, ReplaceWith("McSkinLayers", "org.polyfrost.compose.minecraft.mc.McSkinLayers"))
@ExperimentalOneConfigUiApi
public class PlayerSkinLayers @InternalOneConfigUiApi constructor(
    public val texture: String,
    public val face: PolyBitmap,
    public val hat: PolyBitmap,
) {
    public val size: Int get() = face.width
}

/**
 * Draws [playerId]'s head, or a placeholder with [name]'s initial when there is no skin to draw. [layered] heads draw
 * the hat layer `size / 16` past the box and are only clipped to [shape] when the skin has no hat layer. [ring] goes
 * [ringWidth] past the head
 */
@ExperimentalOneConfigUiApi
@Composable
public fun PlayerHead(
    playerId: UUID?,
    size: Dp,
    modifier: Modifier = Modifier,
    name: String? = null,
    shape: Shape = PolyTheme.shapes.small,
    contentDescription: String? = name,
    // public parameter kept so existing callers still compile
    @Suppress("UnusedParameter") preferLoadedSkin: Boolean = false,
    layered: Boolean = true,
    ring: Color? = null,
    ringWidth: Dp = 1.dp,
) {
    HeadOrPlaceholder(playerId, false, size, name, shape, contentDescription, layered, ring, ringWidth, modifier)
}

/** [playerId] is who the placeholder stands for. A [local] head draws whoever is signed in, following account switches */
@ExperimentalOneConfigUiApi
@Composable
private fun HeadOrPlaceholder(
    playerId: UUID?,
    local: Boolean,
    size: Dp,
    name: String?,
    shape: Shape,
    contentDescription: String?,
    layered: Boolean,
    ring: Color?,
    ringWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val described = if (contentDescription == null) modifier else modifier.semantics {
        this.contentDescription = contentDescription
        role = Role.Image
    }
    val bridge = playerHeadBridge()
    val face = if (local) null else playerId
    if ((local || playerId != null) && bridge != null && runCatching { bridge.revision; bridge.head(face) != null }.getOrDefault(false)) {
        bridge.Face(face, described, size, shape, layered, ring, ringWidth)
        return
    }
    val theme = PolyTheme.current
    val initial = name?.firstOrNull { it.isLetterOrDigit() }?.uppercase()
        ?: playerId?.toString()?.take(1)?.uppercase()
        ?: "?"
    val fontSize = with(LocalDensity.current) { (size * 0.4f).toSp() }
    val box = described.size(size).let { if (ring == null) it else it.outerBorder(ringWidth, ring, shape) }.clip(shape)
    Box(box.background(placeholderColor(playerId, name), shape), contentAlignment = Alignment.Center) {
        Text(
            initial,
            color = theme.onMedia,
            style = theme.typography.body.copy(fontSize = fontSize, fontWeight = FontWeight.Bold),
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@ExperimentalOneConfigUiApi
@Composable
public fun PlayerHead(
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = PolyTheme.shapes.small,
    contentDescription: String? = null,
    layered: Boolean = true,
    ring: Color? = null,
    ringWidth: Dp = 1.dp,
) {
    // recomposes on PolyCompose's revision bump, so the ID and name follow account switches
    runCatching { playerHeadBridge()?.revision }
    HeadOrPlaceholder(localId(), true, size, PlayerHeads.localPlayerName(), shape, contentDescription, layered, ring, ringWidth, modifier)
}

@ExperimentalOneConfigUiApi
@Composable
public fun PlayerHeadStack(ids: List<UUID>, size: Dp, modifier: Modifier = Modifier, max: Int = 4) {
    val theme = PolyTheme.current
    val shape = theme.shapes.small
    val shown = ids.take(max.coerceAtLeast(1))
    val extra = ids.size - shown.size
    val ring = theme.pageSurface
    Layout(
        content = {
            for (id in shown) PlayerHead(id, size, name = null, shape = shape, ring = ring, ringWidth = STACK_RING)
            if (extra > 0) {
                Box(
                    Modifier
                        .size(size)
                        .outerBorder(STACK_RING, ring, shape)
                        .clip(shape)
                        .background(theme.componentBackground, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    val fontSize = with(LocalDensity.current) { (size * 0.36f).toSp() }
                    Text("+$extra", color = theme.textColorSecondary, style = theme.typography.small.copy(fontSize = fontSize), maxLines = 1)
                }
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val side = size.roundToPx()
        val step = side - (size / 4).roundToPx()
        val margin = ceil((size / 16 + STACK_RING).toPx()).toInt()
        val placeables = measurables.map { it.measure(Constraints.fixed(side, side)) }
        val width = if (placeables.isEmpty()) 0 else step * (placeables.size - 1) + side + margin * 2
        layout(constraints.constrainWidth(width), constraints.constrainHeight(side + margin * 2)) {
            placeables.forEachIndexed { index, placeable -> placeable.place(margin + step * index, margin) }
        }
    }
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun PlayerHead(
    playerId: UUID?,
    size: Dp,
    modifier: Modifier = Modifier,
    name: String? = null,
    shape: Shape = PolyTheme.shapes.small,
    contentDescription: String? = name,
    preferLoadedSkin: Boolean = false,
) {
    PlayerHead(playerId, size, modifier, name, shape, contentDescription, preferLoadedSkin)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun PlayerHead(
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = PolyTheme.shapes.small,
    contentDescription: String? = null,
) {
    PlayerHead(size, modifier, shape, contentDescription)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun PlayerHead(playerId: UUID, size: Dp, modifier: Modifier, shape: Shape?) {
    PlayerHead(playerId, size, modifier, null, shape ?: PolyTheme.shapes.small)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun PlayerHead(playerId: UUID, size: Dp, modifier: Modifier) {
    PlayerHead(playerId = playerId, size = size, modifier = modifier, name = null, shape = PolyTheme.shapes.small)
}

private const val MOVED = "Moved to McPlayerFaces in PolyCompose"
private const val FACES = "org.polyfrost.compose.minecraft.mc.McPlayerFaces"
private const val IMAGE = "org.polyfrost.compose.backend.asComposeImageBitmap"

private val images = WeakHashMap<PolyBitmap, WeakReference<ImageBitmap>>()

private fun PolyBitmap.image(): ImageBitmap = synchronized(images) {
    images[this]?.get() ?: asComposeImageBitmap().also { images[this] = WeakReference(it) }
}

private fun head(id: UUID?): PolyBitmap? = runCatching { playerHeadBridge()?.head(id) }.getOrNull()

private fun defaultHead(id: UUID): PolyBitmap? = runCatching { playerHeadBridge()?.defaultHead(id) }.getOrNull()

private fun localId(): UUID? = runCatching { playerHeadBridge()?.localPlayerId() }.getOrNull()

private val STACK_RING = 1.5.dp

private fun placeholderColor(id: UUID?, name: String?): Color =
    Color.hsv(((id?.hashCode() ?: name?.hashCode()) ?: 0).mod(360).toFloat(), 0.45f, 0.55f)
