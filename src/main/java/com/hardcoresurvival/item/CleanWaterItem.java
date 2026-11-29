package com.hardcoresurvival.item;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.template.item.TemplateItem;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.function.Supplier;

public class CleanWaterItem extends TemplateItem {

    private final Supplier<Item> emptyContainerSupplier;

    public CleanWaterItem(Identifier identifier, Supplier<Item> emptyContainerSupplier) {
        super(identifier);
        this.emptyContainerSupplier = emptyContainerSupplier;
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
            stats.hsb$drinkCleanWater();
            world.playSound(user, "random.splash", 0.45f, 1.4f);
            return new ItemStack(emptyContainerSupplier.get());
        }
        return stack;
    }
}
