package org.polyfrost.oneconfig.internal.mixin.fixes;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Scoreboard.class)
public class Mixin_FixScoreboardErrorSpam {

    @WrapMethod(method = "removePlayerTeam")
    private void oneconfig$checkNPETeam(PlayerTeam team, Operation<Void> original) {
        if (team != null) {
            original.call(team);
        }
    }

    @WrapMethod(method = "removeObjective")
    private void oneconfig$checkNPEObj(Objective objective, Operation<Void> original) {
        if (objective != null) {
            original.call(objective);
        }
    }

}
