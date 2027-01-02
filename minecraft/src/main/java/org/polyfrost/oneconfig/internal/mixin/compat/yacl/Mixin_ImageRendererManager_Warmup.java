package org.polyfrost.oneconfig.internal.mixin.compat.yacl;

//? if yacl_compat {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
//~ if < 1.21.11 'Identifier' -> 'ResourceLocation'
import net.minecraft.resources.Identifier;
import org.polyfrost.oneconfig.internal.compat.CompatLoader;
import org.polyfrost.oneconfig.internal.compat.OnDemandFuture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "dev.isxander.yacl3.gui.image.ImageRendererManager", remap = false)
public class Mixin_ImageRendererManager_Warmup {

    @WrapMethod(method = "registerOrGetImage")
    @SuppressWarnings("unchecked") // only passes the result through
    //~ if < 1.21.11 'Identifier' -> 'ResourceLocation'
    private static CompletableFuture<?> oneconfig$loadWhenShown(Identifier id, Supplier<?> factory, Operation<CompletableFuture<?>> original) {
        if (!CompatLoader.isWarmingUpScreen()) return original.call(id, factory);
        return new OnDemandFuture<>(() -> (CompletableFuture<Object>) original.call(id, factory));
    }
}
//? }
