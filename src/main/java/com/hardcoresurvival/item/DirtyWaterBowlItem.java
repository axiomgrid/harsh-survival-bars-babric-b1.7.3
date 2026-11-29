package com.hardcoresurvival.item;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.template.item.TemplateItem;
import net.modificationstation.stationapi.api.util.Identifier;

public class DirtyWaterBowlItem extends TemplateItem {

    public DirtyWaterBowlItem(Identifier identifier) {
        super(identifier);
    }

    @Override
    public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
        if (user instanceof SurvivalStatsAccess stats) {
            if (stats.hsb$isGhostMode() || stats.hsb$isPermadead()) {
                return stack;
            }
            boolean needsHydration = stats.hsb$getHydration() < com.hardcoresurvival.HardcoreSurvivalMod.MAX_HYDRATION;
            boolean needsCooling = stats.hsb$getTemperature() > com.hardcoresurvival.HardcoreSurvivalMod.NEUTRAL_TEMPERATURE;
            if (!needsHydration && !needsCooling) {
                return stack;
            }
            if (!user.isSneaking()) {
                user.sendMessage("\u00a7e[Survival] Dirty water! Purify it first, or Sneak + Right-Click to drink anyway.");
                return stack;
            }
            stats.hsb$drinkDirtyWater();
            world.playSound(user, "random.splash", 0.45f, 1.15f);
            return new ItemStack(Item.BOWL);
        }
        return stack;
    }
}
