package com.hardcoresurvival.mixin;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    // Prevent ANY form of health increase on players (healing items, sleeping, etc.)
    @Inject(method = "heal", at = @At("HEAD"), cancellable = true)
    private void hsb$blockPlayerHealing(int amount, CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntity) {
            ci.cancel();
        }
    }

    // Scale walking, strafing, air control, and swimming speed linearly across all 5 survival bars (44%..100%)
    @Redirect(
            method = "travel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;moveNonSolid(FFF)V")
    )
    private void hsb$scaleMovementSpeedByRest(LivingEntity self, float strafe, float forward, float speed) {
        if (self instanceof SurvivalStatsAccess stats && !stats.hsb$isGhostMode() && !stats.hsb$isPermadead()) {
            speed *= stats.hsb$getWalkSpeedMultiplier();
        }
        self.moveNonSolid(strafe, forward, speed);
    }
}
