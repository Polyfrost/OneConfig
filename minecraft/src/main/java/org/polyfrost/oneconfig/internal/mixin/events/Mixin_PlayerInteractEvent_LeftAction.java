package org.polyfrost.oneconfig.internal.mixin.events;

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
    private PlayerInteractEvent oneconfig$lastAttackEvent;

    @AllowInjector(reason = "This event hook must keep its place in the injector order on startAttack so other mods' handlers there still see cancelled events the way they did.")
    @Inject(
            //~ if = 1.8.9 'startAttack' -> 'doAttack'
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

        oneconfig$lastAttackEvent = new PlayerInteractEvent(this.player, PlayerInteractEvent.Action.LEFT, type);
        EventManager.INSTANCE.post(oneconfig$lastAttackEvent);
        if (oneconfig$lastAttackEvent.cancelled) {
            //$ if > 1.8.9 'cir.cancel();' else 'ci.cancel();'
            cir.cancel();
        }
    }

    @AllowInjector(reason = "This event hook must keep its place in the injector order on continueAttack so other mods' handlers there still see cancelled events the way they did.")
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
