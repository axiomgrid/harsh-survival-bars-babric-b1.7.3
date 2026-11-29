package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreSurvivalMod;
import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MushroomStewItem;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MushroomStewItem.class)
public abstract class MushroomStewItemMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void hsb$onDrinkMushroomStew(ItemStack stack, World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
        if (user instanceof SurvivalStatsAccess stats) {
            if (stats.hsb$isGhostMode() || stats.hsb$isPermadead()) {
                cir.setReturnValue(stack);
                return;
            }
            if (stats.hsb$getNutrition() >= HardcoreSurvivalMod.MAX_NUTRITION
                    && stats.hsb$getHydration() >= HardcoreSurvivalMod.MAX_HYDRATION) {
                cir.setReturnValue(stack);
                return;
            }
            // Mushroom stew restores 1 Nutrition point AND fully restores hydration without poisoning
            stats.hsb$addNutrition(HardcoreSurvivalMod.FOOD_NUTRITION_GAIN);
            stats.hsb$setHydration(HardcoreSurvivalMod.MAX_HYDRATION);
            stats.hsb$recordMealEaten();
            world.playSound(user, "random.splash", 0.45f, 1.3f);
            cir.setReturnValue(new ItemStack(Item.BOWL));
        }
    }
}
