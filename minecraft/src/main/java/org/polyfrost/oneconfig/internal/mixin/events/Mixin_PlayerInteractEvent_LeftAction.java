package org.polyfrost.oneconfig.internal.mixin.events;

import org.jspecify.annotations.Nullable;
import org.polyfrost.lint.annotations.AllowInjector;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if > 1.8.9
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class Mixin_PlayerInteractEvent_LeftAction {

    @Shadow
    public HitResult hitResult;
    @Shadow
    public LocalPlayer player;

    @Unique
    @Nullable
    private PlayerInteractEvent oneconfig$lastAttackEvent;

    @AllowInjector.CancellableInject(reason = "Keeps its injector order on startAttack so other mods' handlers see cancels as before")
    @Inject(
            method = "startAttack",
            at = @At("HEAD"),
            cancellable = true
    )
    //~ if = 1.8.9 'CallbackInfoReturnable<Boolean> cir' -> 'CallbackInfo ci'
    private void oneconfig$onPlayerAttackCallback(CallbackInfoReturnable<Boolean> cir) {
        HitResult rayCastedObject = this.hitResult;
        PlayerInteractEvent.Type type = PlayerInteractEvent.Type.AIR;
        if (rayCastedObject != null) {
            switch (rayCastedObject.getType()) {
                case BLOCK -> type = PlayerInteractEvent.Type.BLOCK;
                case ENTITY -> type = PlayerInteractEvent.Type.ENTITY;
                default -> {
                }
            }
        }

        PlayerInteractEvent event = new PlayerInteractEvent(this.player, PlayerInteractEvent.Action.LEFT, type);
        oneconfig$lastAttackEvent = event;
        EventManager.INSTANCE.post(event);
        if (event.cancelled) {
            //$ if > 1.8.9 'cir.cancel();' else 'ci.cancel();'
            cir.cancel();
        }
    }

    @AllowInjector.CancellableInject(reason = "Keeps its injector order on continueAttack so other mods' handlers see cancels as before")
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void oneconfig$onBlockClickPacketCallback(boolean leftClick, CallbackInfo ci) {
        if (oneconfig$lastAttackEvent != null && oneconfig$lastAttackEvent.getAction() == PlayerInteractEvent.Action.LEFT && oneconfig$lastAttackEvent.cancelled) {
            ci.cancel();
        }

        if (!leftClick) {
            oneconfig$lastAttackEvent = null;
        }
    }

}
