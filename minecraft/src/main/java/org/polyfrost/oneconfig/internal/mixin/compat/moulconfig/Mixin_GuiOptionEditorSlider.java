package org.polyfrost.oneconfig.internal.mixin.compat.moulconfig;

//? if moul_compat {
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorSlider;
import io.github.notenoughupdates.moulconfig.processor.ProcessedOption;
import org.polyfrost.oneconfig.internal.compat.GuiOptionEditorSliderAccessor;
import org.polyfrost.oneconfig.relocator.annotations.MoulConfig;
import org.polyfrost.oneconfig.relocator.annotations.RelocatedMixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@MoulConfig
@RelocatedMixin
@Mixin(value = GuiOptionEditorSlider.class, remap = false)
public class Mixin_GuiOptionEditorSlider implements GuiOptionEditorSliderAccessor {

    @Unique
    private float oneconfig$minValue;
    @Unique
    private float oneconfig$maxValue;
    @Unique
    private float oneconfig$minStep;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    public void oneconfig$meow(ProcessedOption option, float minValue, float maxValue, float minStep, CallbackInfo ci) {
        this.oneconfig$minValue = minValue;
        this.oneconfig$maxValue = maxValue;
        this.oneconfig$minStep = minStep;
    }

    @Override
    public float oneconfig$getMinValue() {
        return oneconfig$minValue;
    }

    @Override
    public float oneconfig$getMaxValue() {
        return oneconfig$maxValue;
    }

    @Override
    public float oneconfig$getMinStep() {
        return oneconfig$minStep;
    }
}
//? }
