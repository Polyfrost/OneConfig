package org.polyfrost.oneconfig.internal.legacy.compat

//? if = 1.8.9 {
/*import net.minecraft.client.Options
import net.minecraft.sounds.SoundSource

import java.util.Locale
import java.util.function.Supplier

@JvmDefaultWithoutCompatibility
interface GameOptionsCompat {
    fun getSoundSourceVolume(source: SoundSource): Float = (this as Any as Options).getSoundCategoryVolume(source)

    fun forceUnicodeFont(): Supplier<Boolean> = Supplier<Boolean> { (this as Any as Options).forceUnicodeFont }

    fun japaneseGlyphVariants(): Supplier<Boolean> = Supplier<Boolean> { Locale.getDefault().language.equals("ja", ignoreCase = true) }
}
*///?}
