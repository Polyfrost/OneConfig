package org.polyfrost.oneconfig.api.ui.v1.platform

import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi

//? if > 1.8.9 {
import net.minecraft.client.gui.GuiGraphicsExtractor
//?}

/**
 * A live preview shown in a floating panel on a mod's config page.
 *
 * Set it as the tree's `preview` metadata. Optional metadata: `previewWidth` and `previewHeight` (dp, default 160),
 * and `previewGlow` (blur radius in dp).
 *
 * Called every frame the panel is visible. Draw from `0, 0` to [width], [height] at the screen's GUI scale;
 * [mouseX] and [mouseY] use the same coordinates. The panel clips automatically
 */
@ExperimentalOneConfigUiApi
fun interface ConfigPreview {
    //~ if = 1.8.9 '(ctx: GuiGraphicsExtractor, ' -> '('
    fun render(ctx: GuiGraphicsExtractor, width: Int, height: Int, mouseX: Int, mouseY: Int, tickDelta: Float)
}
