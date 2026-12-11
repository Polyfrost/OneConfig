package org.polyfrost.oneconfig.internal.mixin.render;

//? if > 1.8.9 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.scores.Scoreboard;
import org.polyfrost.oneconfig.internal.VanillaHudSampler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerInfo.class)
public abstract class Mixin_PlayerInfoOffWorld {
    @WrapOperation(method = "getTeam", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getScoreboard()Lnet/minecraft/world/scores/Scoreboard;"))
    private Scoreboard oneconfig$sampleScoreboard(ClientLevel level, Operation<Scoreboard> original) {
        if (level == null && VanillaHudSampler.isDrawingOffWorld()) return VanillaHudSampler.sampleScoreboard();
        return original.call(level);
    }
}
//?}
