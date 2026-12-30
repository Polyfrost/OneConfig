package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft
import net.minecraft.client.player.LocalPlayer
import net.minecraft.client.resources.sounds.AbstractSoundInstance
import net.minecraft.client.resources.sounds.SoundInstance
import net.minecraft.resources.ResourceLocation

class SimpleSoundInstance private constructor(event: ResourceLocation, pitch: Float, volume: Float) : AbstractSoundInstance(event) {

    init {
        this.attenuation = SoundInstance.Attenuation.NONE
        this.pitch = pitch
        this.volume = volume
        val listener = listenerPosition()
        this.x = listener[0]
        this.y = listener[1]
        this.z = listener[2]
    }

    companion object {
        private const val LISTENER_TICK_DELTA = 0.5

        private var listenerX: Float = 0f
        private var listenerY: Float = 0f
        private var listenerZ: Float = 0f

        @JvmStatic
        fun forUI(event: ResourceLocation, pitch: Float, volume: Float): SimpleSoundInstance = SimpleSoundInstance(event, pitch, volume)

        @JvmStatic
        fun listenerPosition(): FloatArray {
            val player = Minecraft.getInstance().player
            if (player != null) {
                listenerX = (player.lastX + (player.x - player.lastX) * LISTENER_TICK_DELTA).toFloat()
                listenerY = (player.lastY + (player.y - player.lastY) * LISTENER_TICK_DELTA + player.eyeHeight.toDouble()).toFloat()
                listenerZ = (player.lastZ + (player.z - player.lastZ) * LISTENER_TICK_DELTA).toFloat()
            }
            return floatArrayOf(listenerX, listenerY, listenerZ)
        }
    }
}
*///?}
