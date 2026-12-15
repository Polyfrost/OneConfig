package org.polyfrost.oneconfig.internal.mixin.compat.moulconfig;

//? if moul_compat {
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorDropdown;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import org.polyfrost.oneconfig.internal.utils.MoulConfigGuiOptionEditorDropdownAccessor;
import org.polyfrost.oneconfig.relocator.annotations.MoulConfig;
import org.polyfrost.oneconfig.relocator.annotations.RelocatedMixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@MoulConfig
@RelocatedMixin
@Mixin(value = GuiOptionEditorDropdown.class, remap = false)
public class Mixin_GuiOptionEditorDropdown implements MoulConfigGuiOptionEditorDropdownAccessor {
    @Shadow
    private boolean useOrdinal;
    @Shadow
    private Enum<?>[] constants;

    @Unique
    private String[] oneconfig$resolvedValues;

    // MoulConfig 3.x uses String[] for this field and 4.x uses List<StructuredText>
    // reflection avoids the @Shadow descriptor mismatch that breaks mixin application
    @Override
    public String[] oneconfig$values() {
        if (oneconfig$resolvedValues != null) return oneconfig$resolvedValues;
        try {
            Field f = this.getClass().getDeclaredField("values");
            f.setAccessible(true);
            Object val = f.get(this);
            if (val instanceof String[] strings) {
                oneconfig$resolvedValues = strings;
            } else if (val instanceof List<?> list) {
                String[] result = new String[list.size()];
                for (int i = 0; i < list.size(); i++) {
                    Object item = list.get(i);
                    if (item instanceof String string) {
                        result[i] = string;
                    } else {
                        try {
                            Method getText = item.getClass().getMethod("getText");
                            result[i] = (String) getText.invoke(item);
                        } catch (Exception e) {
                            result[i] = item.toString();
                        }
                    }
                }
                oneconfig$resolvedValues = result;
            } else {
                oneconfig$resolvedValues = new String[0];
            }
        } catch (Exception e) {
            oneconfig$resolvedValues = new String[0];
        }
        return oneconfig$resolvedValues;
    }

    @Override
    public boolean oneconfig$useOrdinal() {
        return this.useOrdinal;
    }

    @Override
    public Enum<?>[] oneconfig$constants() {
        return this.constants;
    }

}
//? }
