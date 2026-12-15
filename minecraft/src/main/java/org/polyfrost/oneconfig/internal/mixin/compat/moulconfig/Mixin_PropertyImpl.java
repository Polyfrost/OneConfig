package org.polyfrost.oneconfig.internal.mixin.compat.moulconfig;

//? if moul_compat {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Objects;
import org.polyfrost.oneconfig.relocator.annotations.MoulConfig;
import org.polyfrost.oneconfig.relocator.annotations.RelocatedMixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@MoulConfig
@RelocatedMixin
@Mixin(targets = "io.github.notenoughupdates.moulconfig.observer.PropertyImpl", remap = false)
public class Mixin_PropertyImpl {

    // PropertyImpl<T>.value - erased to Object
    @Shadow
    Object value;

    @WrapMethod(method = "set", require = 0, remap = false)
    private void oneconfig$skipRedundantSet(Object newValue, Operation<Void> original) {
        if (!Objects.equals(this.value, newValue)) {
            original.call(newValue);
        }
    }
}
//? }
