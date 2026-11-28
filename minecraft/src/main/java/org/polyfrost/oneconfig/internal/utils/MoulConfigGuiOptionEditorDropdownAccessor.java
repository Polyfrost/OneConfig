package org.polyfrost.oneconfig.internal.utils;

//? if moul_compat {
import org.polyfrost.oneconfig.relocator.annotations.MoulConfig;

@MoulConfig
public interface MoulConfigGuiOptionEditorDropdownAccessor {

    String[] oneconfig$values();

    boolean oneconfig$useOrdinal();

    Enum<?>[] oneconfig$constants();

}
//? }
