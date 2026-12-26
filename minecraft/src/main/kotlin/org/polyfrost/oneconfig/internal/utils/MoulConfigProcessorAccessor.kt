package org.polyfrost.oneconfig.internal.utils

//? if moul_compat {
import io.github.notenoughupdates.moulconfig.Config
import org.polyfrost.oneconfig.relocator.annotations.MoulConfig

@MoulConfig
interface MoulConfigProcessorAccessor<T : Config> {

    fun `oneconfig$getConfig`(): T
}
//? }
