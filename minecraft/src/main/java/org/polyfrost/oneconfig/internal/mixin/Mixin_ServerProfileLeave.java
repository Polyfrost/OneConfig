package org.polyfrost.oneconfig.internal.mixin;

import net.minecraft.client.Minecraft;
import org.polyfrost.oneconfig.internal.profiles.ServerProfiles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if = 1.8.9 {
/*import net.minecraft.client.multiplayer.ClientLevel;
*///?}

@Mixin(Minecraft.class)
public class Mixin_ServerProfileLeave {

    //? if > 1.8.9 {
    //? if >= 1.21.11 {
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("RETURN"))
    //?} else {
    /*@Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("RETURN"))
    *///?}
    private void oneconfig$leaveServer(CallbackInfo ci) {
        ServerProfiles.onLeave();
    }
    //?} else {
    /*@Inject(method = "setWorld(Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/lang/String;)V", at = @At("HEAD"))
    private void oneconfig$leaveServer(ClientLevel level, String message, CallbackInfo ci) {
        if (level == null) ServerProfiles.onLeave();
    }
    *///?}

}
