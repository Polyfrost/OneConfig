package org.polyfrost.oneconfig.internal.mixin.events;

import com.mojang.blaze3d.platform.InputConstants;
import org.polyfrost.oneconfig.api.event.v1.events.MouseInputEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

//? if >= 1.21.10 {
import net.minecraft.client.input.MouseButtonInfo;
//?}

//? if > 1.8.9 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.lwjgl.input.Mouse;
import org.polyfrost.compose.minecraft.legacy.LegacyInputDrain;
import org.polyfrost.oneconfig.internal.legacy.LegacyInputEvents;
*///?}

//? if > 1.8.9 {
@Mixin(MouseHandler.class)
//?} else
//@Mixin(value = Mouse.class, remap = false)
public class Mixin_MouseInputEvent {
    //? if >= 1.21.10 {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void oneconfig$mouseCallback(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
        EventManager.INSTANCE.post(new MouseInputEvent(buttonInfo.button(), oneconfig$state(action)));
    }

    @Inject(method = "onMove", at = @At("HEAD"))
    //~ if sdl 'double y,' -> 'double y, double xrel, double yrel,'
    private void oneconfig$mouseMoveCallback(long handle, double x, double y, double xrel, double yrel, CallbackInfo ci) {
        //? if >= 26.2 {
        if (Minecraft.getInstance().gui.screen() != null) {
            //?} else {
        /*if (Minecraft.getInstance().screen != null) {
        *///?}
            MouseInputEvent.Moved.post((float) x, (float) y);
        }
    }

    //?} elif > 1.8.9 {
    /*@Inject(method = "onPress", at = @At("HEAD"))
    private void oneconfig$mouseCallback(long handle, int button, int action, int mods, CallbackInfo ci) {
        EventManager.INSTANCE.post(new MouseInputEvent(button, oneconfig$state(action)));
    }

    @Inject(method = "onMove", at = @At("HEAD"))
    private void oneconfig$mouseMoveCallback(long handle, double x, double y, CallbackInfo ci) {
        if (Minecraft.getInstance().screen != null) {
            MouseInputEvent.Moved.post((float) x, (float) y);
        }
    }
    *///?} else {
    /*@ModifyReturnValue(method = "next", at = @At("RETURN"), remap = false)
    private static boolean oneconfig$mouseCallback(boolean original) {
        if (original && !LegacyInputDrain.active && LegacyInputEvents.postMouse()) return Mouse.next();
        return original;
    }
    *///? }

    //? if > 1.8.9 {
    @Unique
    private static int oneconfig$state(int action) {
        if (action == InputConstants.PRESS) return MouseInputEvent.PRESSED;
        if (action == InputConstants.RELEASE) return MouseInputEvent.RELEASED;
        return action;
    }
    //?}
}
