package org.polyfrost.oneconfig.internal.mixin.fixes;

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.netty.util.internal.PlatformDependent;
import net.minecraft.server.network.ConnectionListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ConnectionListener.class)
public class Mixin_LegacyEpollListener {
    @ModifyExpressionValue(method = "bind", at = @At(value = "INVOKE", target = "Lio/netty/channel/epoll/Epoll;isAvailable()Z", remap = false))
    private boolean oneconfig$epollNeedsUnsafe(boolean available) {
        return available && PlatformDependent.hasUnsafe();
    }
}
*///?}
