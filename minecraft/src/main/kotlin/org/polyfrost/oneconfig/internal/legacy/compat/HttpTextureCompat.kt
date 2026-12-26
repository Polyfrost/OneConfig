package org.polyfrost.oneconfig.internal.legacy.compat

//? if = 1.8.9 {
/*import net.minecraft.client.renderer.texture.HttpTexture
import com.mojang.blaze3d.platform.GlStateManager
import org.polyfrost.oneconfig.internal.legacy.NativeImage
import org.lwjgl.opengl.GL11

import java.awt.image.BufferedImage

@JvmDefaultWithoutCompatibility
interface HttpTextureCompat {
    val pixels: NativeImage?
        get() {
            val texture = this as Any as HttpTexture
            val image = texture.image
            if (image != null) {
                return NativeImage(image)
            }
            if (!texture.uploaded) {
                return null
            }
            // Sarcio drops the image once it is uploaded, so read back from GPU
            val previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)
            GlStateManager.bindTexture(texture.glId)
            try {
                val width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH)
                val height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT)
                if (width <= 0 || height <= 0) {
                    return null
                }
                val pixels = NativeImage(width, height, false)
                pixels.downloadTexture(0, false)
                return pixels
            } finally {
                GlStateManager.bindTexture(previous)
            }
        }
}
*///?}
