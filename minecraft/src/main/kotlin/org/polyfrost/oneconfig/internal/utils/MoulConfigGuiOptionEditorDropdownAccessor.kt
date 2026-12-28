package org.polyfrost.oneconfig.internal.utils

//? if moul_compat {
import org.polyfrost.oneconfig.relocator.annotations.MoulConfig

@MoulConfig
interface MoulConfigGuiOptionEditorDropdownAccessor {

    fun `oneconfig$values`(): Array<String>

    fun `oneconfig$useOrdinal`(): Boolean

    // null unless the option is an enum
    fun `oneconfig$constants`(): Array<Enum<*>>?
}
//? }
