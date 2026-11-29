package com.hardcoresurvival.mixin;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.block.CakeBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CakeBlock.class)
public abstract class CakeBlockMixin {

    @Inject(method = "tryEat", at = @At("HEAD"), cancellable = true)
    private void hsb$onEatCakeSlice(World world, int x, int y, int z, PlayerEntity player, CallbackInfo ci) {
        if (player instanceof SurvivalStatsAccess stats) {
            if (stats.hsb$isGhostMode() || stats.hsb$isPermadead()
                    || stats.hsb$getNutrition() >= com.hardcoresurvival.HardcoreSurvivalMod.MAX_NUTRITION) {
                ci.cancel();
                return;
            }
            // Each slice of cake in Beta 1.7.3 restored 3 health points -> now restores 3 nutrition points
            stats.hsb$addNutrition(3.0f);
            stats.hsb$recordMealEaten();
            int nextMeta = world.getBlockMeta(x, y, z) + 1;
            if (nextMeta >= 6) {
                world.setBlock(x, y, z, 0);
            } else {
                world.setBlockMeta(x, y, z, nextMeta);
                world.blockUpdateEvent(x, y, z);
            }
            ci.cancel();
        }
    }
}
