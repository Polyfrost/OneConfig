package org.polyfrost.oneconfig.internal.mixin.render;

//? if > 1.8.9 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.scores.Scoreboard;
import org.polyfrost.oneconfig.internal.VanillaHudSampler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 26.2 {
import net.minecraft.client.gui.Hud;
//?} else {
/*import net.minecraft.client.gui.Gui;
*///?}

//? if >= 26.2 {
@Mixin(Hud.class)
//?} else
//@Mixin(Gui.class)
public abstract class Mixin_VanillaHudOffWorld {
    //? if >= 26.4 {
    @WrapOperation(method = "extractScoreboardSidebar", at = @At(value = "INVOKE",
    //?} else if >= 26.1 {
    /*@WrapOperation(method = {"extractScoreboardSidebar", "extractTabList"}, at = @At(value = "INVOKE",
    *///?} else {
    /*@WrapOperation(method = {"renderScoreboardSidebar", "renderTabList"}, at = @At(value = "INVOKE",
    *///?}
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getScoreboard()Lnet/minecraft/world/scores/Scoreboard;"))
    private Scoreboard oneconfig$sampleScoreboard(ClientLevel level, Operation<Scoreboard> original) {
        if (level == null && VanillaHudSampler.isDrawingOffWorld()) return VanillaHudSampler.sampleScoreboard();
        return original.call(level);
    }

    //~ if < 26.1 '"extractScoreboardSidebar"' -> '"renderScoreboardSidebar"'
    @WrapOperation(method = "extractScoreboardSidebar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getScoreboardName()Ljava/lang/String;"))
    private String oneconfig$sampleScoreboardName(LocalPlayer player, Operation<String> original) {
        if (player == null && VanillaHudSampler.isDrawingOffWorld()) return "";
        return original.call(player);
    }

    //~ if < 26.1 '"extractEffects"' -> '"renderEffects"'
    @WrapOperation(method = "extractEffects", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getActiveEffects()Ljava/util/Collection;"))
    private Collection<MobEffectInstance> oneconfig$sampleEffects(LocalPlayer player, Operation<Collection<MobEffectInstance>> original) {
        if (player == null && VanillaHudSampler.isDrawingOffWorld()) return VanillaHudSampler.sampleEffects();
        return original.call(player);
    }

    //~ if < 26.1 '"extractSelectedItemName"' -> '"renderSelectedItemName"'
    @WrapOperation(method = "extractSelectedItemName", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;canHurtPlayer()Z"))
    private boolean oneconfig$sampleCanHurtPlayer(MultiPlayerGameMode gameMode, Operation<Boolean> original) {
        if (gameMode == null && VanillaHudSampler.isDrawingOffWorld()) return true;
        return original.call(gameMode);
    }
}
//?}
