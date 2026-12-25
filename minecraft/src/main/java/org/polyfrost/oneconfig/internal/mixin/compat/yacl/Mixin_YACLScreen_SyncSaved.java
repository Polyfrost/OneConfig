package org.polyfrost.oneconfig.internal.mixin.compat.yacl;

//? if yacl_compat {
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import org.polyfrost.oneconfig.internal.compat.YACLCompat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.isxander.yacl3.gui.YACLScreen", remap = false)
public class Mixin_YACLScreen_SyncSaved {

    @Shadow
    @Final
    public YetAnotherConfigLib config;

    @Inject(method = "finishOrSave", at = @At("RETURN"))
    private void oneconfig$syncSavedEdits(CallbackInfo ci) {
        YACLCompat.syncSavedEdits(this.config);
    }
}
//? }
