package com.hardcoresurvival.item;

import com.hardcoresurvival.HardcoreSurvivalMod;
import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.template.item.TemplateItem;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.Locale;

public class ThermometerItem extends TemplateItem {

    public ThermometerItem(Identifier identifier) {
        super(identifier);
    }

    @Override
    public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
        if (user instanceof SurvivalStatsAccess stats) {
            if (stats.hsb$isGhostMode() || stats.hsb$isPermadead()) {
                return stack;
            }
            double ambient = stats.hsb$getAmbientTemperature();
            double airC = HardcoreSurvivalMod.ambientToCelsius(ambient);
            double bodyC = HardcoreSurvivalMod.bodyToCelsius(stats.hsb$getTemperature());

            String airColor;
            String airState;
            if (ambient < HardcoreSurvivalMod.TEMP_COMFORT_MIN) {
                airColor = "\u00a7b";
                airState = "Cold";
            } else if (ambient > HardcoreSurvivalMod.TEMP_COMFORT_MAX) {
                airColor = "\u00a7c";
                airState = "Hot";
            } else {
                airColor = "\u00a7a";
                airState = "Safe";
            }

            String bodyColor;
            String bodyState;
            if (bodyC <= 35.0) {
                bodyColor = "\u00a7b";
                bodyState = "Hypothermia";
            } else if (bodyC >= 39.0) {
                bodyColor = "\u00a7c";
                bodyState = "Hyperthermia";
            } else {
                bodyColor = "\u00a7e";
                bodyState = "Normal";
            }

            String msg = String.format(
                    Locale.US,
                    "\u00a7f[Thermometer] \u00a77Air: %s%.1f C (%s) \u00a78| \u00a77Body: %s%.1f C (%s)",
                    airColor, airC, airState, bodyColor, bodyC, bodyState
            );
            user.sendMessage(msg);
            world.playSound(user, "random.click", 0.35f, 1.4f);
        }
        return stack;
    }
}
