package com.hardcoresurvival.mixin;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {

    // Prevent picking up dropped items while in Spectator Ghost Mode or permadead
    @Inject(method = "onPlayerInteraction", at = @At("HEAD"), cancellable = true)
    private void hsb$blockGhostItemPickup(PlayerEntity player, CallbackInfo ci) {
        if (player instanceof SurvivalStatsAccess stats && (stats.hsb$isGhostMode() || stats.hsb$isPermadead())) {
            ci.cancel();
        }
    }
}
