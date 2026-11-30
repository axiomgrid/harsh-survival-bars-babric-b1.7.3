package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreSurvivalMod;
import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FoodItem.class)
public abstract class FoodItemMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void hsb$onEatFood(ItemStack stack, World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
        if (user instanceof SurvivalStatsAccess stats) {
            if (stats.hsb$isGhostMode() || stats.hsb$isPermadead()) {
                cir.setReturnValue(stack);
                return;
            }
            if (stats.hsb$getNutrition() >= HardcoreSurvivalMod.MAX_NUTRITION) {
                cir.setReturnValue(stack);
                return;
            }

            // Every food item restores exactly 1 Nutrition point (instead of Health)
            stack.count--;
            stats.hsb$addNutrition(HardcoreSurvivalMod.FOOD_NUTRITION_GAIN);
            stats.hsb$recordMealEaten();

            // Raw Meat (Item.RAW_PORKCHOP) and Raw Fish cause 1 point of poisoning damage
            Item self = (Item) (Object) this;
            if (self == Item.RAW_PORKCHOP || self == Item.RAW_FISH) {
                stats.hsb$damageFromPoison(1, "Succumbed to raw food poisoning");
            }

            cir.setReturnValue(stack);
        }
    }
}
