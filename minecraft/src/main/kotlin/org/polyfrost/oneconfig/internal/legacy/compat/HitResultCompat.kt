package org.polyfrost.oneconfig.internal.legacy.compat

//? if = 1.8.9 {
/*import net.minecraft.world.phys.HitResult

@JvmDefaultWithoutCompatibility
interface HitResultCompat {
    val type: HitResult.Type
        get() = (this as Any as HitResult).type
}
*///?}
