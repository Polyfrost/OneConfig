package org.polyfrost.oneconfig.internal.mixin.render;

//? if > 1.8.9 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.polyfrost.oneconfig.internal.VanillaHudSampler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 26.4 {
import net.minecraft.world.scores.Scoreboard;
//?}
//? if < 26.2 {
/*import net.minecraft.client.Minecraft;
*///?}

@Mixin(PlayerTabOverlay.class)
public abstract class Mixin_PlayerTabOverlayOffWorld {
    //? if >= 26.4 {
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getScoreboard()Lnet/minecraft/world/scores/Scoreboard;"))
    private Scoreboard oneconfig$sampleScoreboard(ClientLevel level, Operation<Scoreboard> original) {
        if (level == null && VanillaHudSampler.isDrawingOffWorld()) return VanillaHudSampler.sampleScoreboard();
        return original.call(level);
    }
    //?}

    @WrapOperation(method = "getPlayerInfos", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/player/LocalPlayer;connection:Lnet/minecraft/client/multiplayer/ClientPacketListener;",
            opcode = Opcodes.GETFIELD))
    private ClientPacketListener oneconfig$noConnection(LocalPlayer player, Operation<ClientPacketListener> original) {
        if (player == null && VanillaHudSampler.isDrawingOffWorld()) return null;
        return original.call(player);
    }

    @WrapOperation(method = "getPlayerInfos", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;getListedOnlinePlayers()Ljava/util/Collection;"))
    private Collection<PlayerInfo> oneconfig$noPlayers(ClientPacketListener connection, Operation<Collection<PlayerInfo>> original) {
        if (connection == null && VanillaHudSampler.isDrawingOffWorld()) return List.of();
        return original.call(connection);
    }

    //? if >= 26.2 {
    //~ if >= 26.4 '"extractRenderState"' -> '"extractContents"'
    @WrapOperation(method = "extractContents", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;onlineMode()Z"))
    private boolean oneconfig$showHeads(ClientPacketListener connection, Operation<Boolean> original) {
        if (connection == null && VanillaHudSampler.isDrawingOffWorld()) return true;
        return original.call(connection);
    }
    //?} else {
    /*//? if >= 26.1 {
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
    //?} else
    //@WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;isLocalServer()Z"))
    private boolean oneconfig$showHeads(Minecraft minecraft, Operation<Boolean> original) {
        if (minecraft.getConnection() == null && VanillaHudSampler.isDrawingOffWorld()) return true;
        return original.call(minecraft);
    }
    *///?}

    //? if >= 26.4 {
    @WrapOperation(method = "extractContents", at = @At(value = "INVOKE",
    //?} else if >= 26.1 {
    /*@WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
    *///?} else {
    /*@WrapOperation(method = "render", at = @At(value = "INVOKE",
    *///?}
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getPlayerByUUID(Ljava/util/UUID;)Lnet/minecraft/world/entity/player/Player;"))
    private Player oneconfig$noPlayer(ClientLevel level, UUID id, Operation<Player> original) {
        if (level == null && VanillaHudSampler.isDrawingOffWorld()) return null;
        return original.call(level, id);
    }
}
//?}
