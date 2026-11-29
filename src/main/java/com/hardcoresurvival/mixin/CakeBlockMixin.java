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
            // Every food item / cake slice restores exactly 1 Nutrition point
            stats.hsb$addNutrition(com.hardcoresurvival.HardcoreSurvivalMod.FOOD_NUTRITION_GAIN);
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
