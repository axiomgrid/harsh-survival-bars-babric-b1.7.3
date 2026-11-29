package com.hardcoresurvival.mixin;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MonsterEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MonsterEntity.class)
public abstract class MonsterEntityMixin {

    // Prevent hostile mobs from targeting Spectator Ghost Mode players
    @Inject(method = "getTargetInRange", at = @At("RETURN"), cancellable = true)
    private void hsb$ignoreGhostTarget(CallbackInfoReturnable<Entity> cir) {
        if (cir.getReturnValue() instanceof SurvivalStatsAccess stats
                && (stats.hsb$isGhostMode() || stats.hsb$isPermadead())) {
            cir.setReturnValue(null);
        }
    }
}
