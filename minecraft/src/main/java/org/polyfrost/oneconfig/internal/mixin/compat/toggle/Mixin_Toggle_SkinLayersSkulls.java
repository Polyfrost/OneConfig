package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.oneconfig.api.toggle.v1.ModToggle;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SkullBlockEntity.class)
public class Mixin_Toggle_SkinLayersSkulls {
    @Unique
    private static final ModToggle oneconfig$toggle = ModToggles.handle("skinlayers3d");

    @AllowInjector(reason = "getHeadLayers is added to SkullBlockEntity by 3D Skin Layers and returns one of its own types, which is not on the compile classpath, so neither a @WrapMethod nor a @ModifyReturnValue handler can name its return type.")
    @Inject(method = "getHeadLayers", at = @At("HEAD"), cancellable = true, require = 0, expect = 0, remap = false)
    private void oneconfig$noMesh(CallbackInfoReturnable<Object> cir) {
        if (!oneconfig$toggle.isEnabled()) cir.setReturnValue(null);
    }

    @WrapMethod(method = "setInitialized", require = 0, expect = 0, remap = false)
    private void oneconfig$retryLater(boolean initialized, Operation<Void> original) {
        if (!initialized || oneconfig$toggle.isEnabled()) original.call(initialized);
    }
}
//?}
