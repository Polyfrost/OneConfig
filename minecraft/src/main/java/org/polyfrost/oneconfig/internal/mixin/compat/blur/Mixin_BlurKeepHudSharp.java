package org.polyfrost.oneconfig.internal.mixin.compat.blur;

//? if >= 1.21.8 {
import java.util.ArrayList;
import java.util.List;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GuiRenderState;
//?} else
//import net.minecraft.client.gui.render.state.GuiRenderState;
import org.polyfrost.oneconfig.internal.OneConfigConfig;
import org.polyfrost.oneconfig.internal.compat.BlurHudStrata;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Moves the strata the HUD was drawn into to just after the blur, so Blur+ only blurs the world behind a menu.
 * Blur+ wraps blurBeforeThisStratum to allow it more than once a frame, which this relies on running inside of
 */
@Mixin(GuiRenderState.class)
public abstract class Mixin_BlurKeepHudSharp implements BlurHudStrata {
    @Shadow
    private int firstStratumAfterBlur;

    @Shadow
    @Final
    private List<Object> strata;

    @Shadow
    public abstract void nextStratum();

    @Unique
    private final List<Object> oneconfig$hudStrata = new ArrayList<>();

    @Override
    public void oneconfig$captureHud() {
        oneconfig$hudStrata.clear();
        if (firstStratumAfterBlur != Integer.MAX_VALUE) return;
        oneconfig$hudStrata.addAll(strata);
        nextStratum();
    }

    @Inject(method = "blurBeforeThisStratum", at = @At("TAIL"))
    private void oneconfig$moveHudAboveBlur(CallbackInfo ci) {
        if (!OneConfigConfig.keepHudSharpBehindBlur || oneconfig$hudStrata.isEmpty()) return;
        strata.removeAll(oneconfig$hudStrata);
        int blurIndex = strata.size() - 1;
        strata.addAll(blurIndex, oneconfig$hudStrata);
        firstStratumAfterBlur = blurIndex;
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void oneconfig$forgetHud(CallbackInfo ci) {
        oneconfig$hudStrata.clear();
    }
}
//?}
