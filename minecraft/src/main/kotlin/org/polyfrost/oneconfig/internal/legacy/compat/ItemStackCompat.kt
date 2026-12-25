package org.polyfrost.oneconfig.internal.legacy.compat

//? if = 1.8.9 {
/*import net.minecraft.world.item.ItemStack

@JvmDefaultWithoutCompatibility
interface ItemStackCompat {
    val isEmpty: Boolean
        get() {
            val stack = this as Any as ItemStack
            return stack.item == null || stack.count <= 0
        }

    val isBarVisible: Boolean
        get() = (this as Any as ItemStack).isDamaged

    val barWidth: Int
        get() {
            val stack = this as Any as ItemStack
            return Math.round(13.0 - stack.damageValue * 13.0 / stack.maxDamage).toInt()
        }

    val barColor: Int
        get() {
            val stack = this as Any as ItemStack
            val health = Math.round(255.0 - stack.damageValue * 255.0 / stack.maxDamage).toInt()
            return ((255 - health) shl 16) or (health shl 8)
        }
}
*///?}
