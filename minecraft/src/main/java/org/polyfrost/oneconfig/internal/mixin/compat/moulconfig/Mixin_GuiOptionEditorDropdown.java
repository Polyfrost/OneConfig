package org.polyfrost.oneconfig.internal.mixin.compat.moulconfig;

//? if moul_compat {
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorDropdown;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.internal.utils.MoulConfigGuiOptionEditorDropdownAccessor;
import org.polyfrost.oneconfig.relocator.annotations.MoulConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@MoulConfig
@Mixin(value = GuiOptionEditorDropdown.class, remap = false)
public class Mixin_GuiOptionEditorDropdown implements MoulConfigGuiOptionEditorDropdownAccessor {
    @Shadow
    private boolean useOrdinal;
    @Shadow
    private Enum<?> @Nullable [] constants;

    @Unique
    private String @Nullable [] oneconfig$resolvedValues;

    @Override
    public String[] oneconfig$values() {
        String[] values = oneconfig$resolvedValues;
        if (values == null) oneconfig$resolvedValues = values = oneconfig$resolveValues();
        return values;
    }

    // MoulConfig 3.x uses String[] for this field and 4.x uses List<StructuredText>
    // reflection avoids the @Shadow descriptor mismatch that breaks mixin application
    @Unique
    private String[] oneconfig$resolveValues() {
        try {
            Field f = this.getClass().getDeclaredField("values");
            f.setAccessible(true);
            Object val = f.get(this);
            if (val instanceof String[] strings) {
                return strings;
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
                return result;
            }
        } catch (Exception e) {
            // a MoulConfig that names or types the field differently, so the dropdown stays empty
        }
        return new String[0];
    }

    @Override
    public boolean oneconfig$useOrdinal() {
        return this.useOrdinal;
    }

    @Override
    public Enum<?> @Nullable [] oneconfig$constants() {
        return this.constants;
    }

}
//? }
