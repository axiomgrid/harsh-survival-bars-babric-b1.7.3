package com.hardcoresurvival;

import net.minecraft.world.World;

public final class HardcoreStats {

    public static final String[] LABELS = new String[] {
            "HSB: Days survived",
            "HSB: Meals eaten",
            "HSB: Clean water drunk",
            "HSB: Dirty water drunk",
            "HSB: Rainwater collected",
            "HSB: Dawn harm penalties",
            "HSB: Outdoor sleep attacks",
            "HSB: Poison damage taken"
    };

    private HardcoreStats() {}

    public static int getCount() {
        return LABELS.length;
    }

    public static String getValue(int offset, SurvivalStatsAccess stats, World world) {
        if (stats == null) {
            return "0";
        }
        return switch (offset) {
            case 0 -> {
                long days = stats.hsb$isPermadead()
                        ? stats.hsb$getDaysSurvived()
                        : (world != null ? world.getTime() / 24000L : 0L);
                yield Long.toString(days);
            }
            case 1 -> Integer.toString(stats.hsb$getMealsEaten());
            case 2 -> Integer.toString(stats.hsb$getCleanWaterDrunk());
            case 3 -> Integer.toString(stats.hsb$getDirtyWaterDrunk());
            case 4 -> Integer.toString(stats.hsb$getRainCollected());
            case 5 -> Integer.toString(stats.hsb$getExhaustionCollapses());
            case 6 -> Integer.toString(stats.hsb$getNightmaresEndured());
            case 7 -> Integer.toString(stats.hsb$getPoisonDamageTaken());
            default -> "0";
        };
    }
}
