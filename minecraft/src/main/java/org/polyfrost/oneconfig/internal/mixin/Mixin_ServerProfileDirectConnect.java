package org.polyfrost.oneconfig.internal.mixin;

//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.oneconfig.internal.OneConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConnectScreen.class)
public class Mixin_ServerProfileDirectConnect {
    @Inject(method = "<init>(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/Minecraft;Ljava/lang/String;I)V", at = @At("RETURN"))
    private void oneconfig$recordAddress(Screen parent, Minecraft minecraft, String host, int port, CallbackInfo ci) {
        OneConfig.directConnectAddress = (host.contains(":") ? "[" + host + "]" : host) + ":" + port;
    }
}
*///?}
