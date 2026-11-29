package com.hardcoresurvival;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.source.BiomeSource;

/**
 * Shared 3D ambient temperature field evaluator and continuous colour gradient mapper.
 * Reads Beta 1.7.3's real smooth biome temperatureMap + downfallMap (via BiomeSource.getBiomesInArea)
 * rather than the unnormalized high-frequency BiomeSource.getTemperature(x, z) helper.
 */
public final class TemperatureField {

    // 7-stop continuous thermal spectrum across ambient [0.0 .. 1.0] (-20 C .. 50 C)
    private static final double[] GRADIENT_STOPS = new double[] {
            0.00,  // -20.0 C: Extreme Deep Freeze (Indigo-Blue)
            0.20,  //  -6.0 C: Freezing (Ice Blue)
            0.35,  //   4.5 C: Cold Threshold (Glacial Cyan)
            0.525, //  16.8 C: Neutral Comfort (Emerald Green)
            0.70,  //  29.0 C: Hot Threshold (Golden Yellow)
            0.85,  //  39.5 C: Severe Heat (Blazing Orange)
            1.00   //  50.0 C: Extreme Heatstroke (Crimson Red)
    };

    private static final float[][] GRADIENT_RGB = new float[][] {
            { 0.12f, 0.25f, 1.00f },
            { 0.13f, 0.63f, 1.00f },
            { 0.19f, 0.89f, 0.93f },
            { 0.28f, 0.88f, 0.50f },
            { 0.98f, 0.84f, 0.19f },
            { 1.00f, 0.46f, 0.09f },
            { 0.96f, 0.11f, 0.11f }
    };

    private TemperatureField() {}

    private static double smoothstep(double edge0, double edge1, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * Continuously maps Beta 1.7.3's normalized biome temperatureMap (rawT) and downfallMap (rawR)
     * onto HSB's [0.0 .. 1.0] climate scale:
     * - Tundra & Taiga (rawT < 0.50): Cold (< 0.35)
     * - Swampland, Forest, Shrubland, Plains, Seasonal Forest, Rainforest: broad Safe Green (0.35 .. 0.65)
     * - Warm Savanna: borderline warm (~0.65, hot in midday sun)
     * - Desert (rawT >= 0.95 & rawR < 0.20): genuinely Hot (0.72 .. 0.90+, hotter at midday)
     */
    public static double mapBiomeClimateToBaseAmbient(double rawT, double rawR) {
        double t = Math.max(0.0, Math.min(1.0, rawT));
        double r = Math.max(0.0, Math.min(1.0, rawR));

        // Invert Beta 1.7.3's 1 - (1 - t)^2 compression so temperate biomes aren't squished near 1.0
        double linT = 1.0 - Math.sqrt(Math.max(0.0, 1.0 - t));
        double aridity = smoothstep(0.32, 0.05, r);

        double base;
        if (linT < 0.30) {
            base = 0.08 + (linT / 0.30) * 0.28;
        } else {
            base = 0.36 + ((linT - 0.30) / 0.70) * 0.24;
        }

        // Arid heat boost (Savanna & Desert: hot + low rainfall)
        double hotFactor = smoothstep(0.45, 0.85, linT);
        base += 0.32 * aridity * hotFactor;

        // Arid cold chill (Dry Tundra: cold + low rainfall)
        double coldDry = smoothstep(0.35, 0.15, linT);
        base -= 0.08 * aridity * coldDry;

        return Math.max(0.0, Math.min(1.0, base));
    }

    /**
     * Samples the smooth base column climate for a single (bx, bz) column.
     */
    public static double sampleBaseColumnTemperature(World world, int bx, int bz) {
        if (world == null) {
            return 0.52;
        }
        if (world.dimension != null && world.dimension.isNether) {
            return 1.0;
        }
        if (world.dimension != null && world.dimension.biomeSource != null) {
            BiomeSource bs = world.dimension.biomeSource;
            bs.getBiomesInArea(bx, bz, 1, 1);
            if (bs.temperatureMap != null && bs.temperatureMap.length > 0) {
                double rawT = bs.temperatureMap[0];
                double rawR = (bs.downfallMap != null && bs.downfallMap.length > 0) ? bs.downfallMap[0] : 0.5;
                return mapBiomeClimateToBaseAmbient(rawT, rawR);
            }
        }
        return 0.52;
    }

    /**
     * Batch-samples smooth base column climate for a width x depth XZ area in one BiomeSource call.
     * Output array is indexed by (ix * depth + iz), matching Beta 1.7.3's SimplexNoiseSampler layout.
     */
    public static void sampleBaseAreaTemperature(World world, int minX, int minZ, int width, int depth, double[] outBase) {
        int total = width * depth;
        if (world == null) {
            for (int i = 0; i < total; i++) outBase[i] = 0.52;
            return;
        }
        if (world.dimension != null && world.dimension.isNether) {
            for (int i = 0; i < total; i++) outBase[i] = 1.0;
            return;
        }
        if (world.dimension != null && world.dimension.biomeSource != null) {
            BiomeSource bs = world.dimension.biomeSource;
            bs.getBiomesInArea(minX, minZ, width, depth);
            if (bs.temperatureMap != null && bs.temperatureMap.length >= total) {
                boolean hasRain = bs.downfallMap != null && bs.downfallMap.length >= total;
                for (int i = 0; i < total; i++) {
                    double rawT = bs.temperatureMap[i];
                    double rawR = hasRain ? bs.downfallMap[i] : 0.5;
                    outBase[i] = mapBiomeClimateToBaseAmbient(rawT, rawR);
                }
                return;
            }
        }
        for (int i = 0; i < total; i++) outBase[i] = 0.52;
    }

    public static double combineAmbient(double baseBiomeTemp, int by, boolean exposedToSky,
                                        long timeOfDay, boolean raining, boolean inWaterOrWet,
                                        double gentleWarmth, double intenseHeat) {
        double ambient = baseBiomeTemp;

        // High altitude cools down
        if (by > 75) {
            ambient -= Math.min(0.20, (by - 75) * 0.004);
        }

        // Shelter / underground / shade moderates extremes toward comfortable 0.52
        if (!exposedToSky) {
            ambient = ambient * 0.65 + 0.52 * 0.35;
        }

        // Time of day effect (cooler nights, hotter midday sun if exposed)
        if (timeOfDay >= 13000L && timeOfDay <= 23000L) {
            ambient -= 0.12;
        } else if (exposedToSky && timeOfDay >= 3000L && timeOfDay <= 9000L) {
            ambient += 0.08;
        }

        // Water & rain cooling
        if (inWaterOrWet) {
            ambient -= 0.25;
        } else if (raining && exposedToSky) {
            ambient -= 0.15;
        }

        // Torches & lit furnaces warm safely up into the comfortable band without causing heatstroke
        if (gentleWarmth > 0.0 && ambient < 0.64) {
            ambient = Math.min(0.64, ambient + gentleWarmth);
        }
        // Open fire & lava can warm in the cold OR overheat nearby air
        ambient += intenseHeat;

        return Math.max(0.0, Math.min(1.0, ambient));
    }

    /**
     * Exact point query matching PlayerEntityMixin ambient temperature physics.
     */
    public static double computeAmbientAt(World world, int bx, int by, int bz, boolean inWaterOrWet) {
        if (world == null) {
            return 0.52;
        }
        double base = sampleBaseColumnTemperature(world, bx, bz);
        boolean exposedToSky = world.hasSkyLight(bx, by + 1, bz);
        long tod = Math.floorMod(world.getTime(), 24000L);
        boolean raining = world.isRaining();

        double gentleWarmth = 0.0;
        double intenseHeat = 0.0;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int id = world.getBlockId(bx + dx, by + dy, bz + dz);
                    if (id == Block.LAVA.id || id == Block.FLOWING_LAVA.id) {
                        intenseHeat = Math.max(intenseHeat, 0.45);
                    } else if (id == Block.FIRE.id) {
                        intenseHeat = Math.max(intenseHeat, 0.35);
                    } else if (id == Block.LIT_FURNACE.id) {
                        gentleWarmth = Math.max(gentleWarmth, 0.28);
                    } else if (id == Block.TORCH.id || id == Block.JACK_O_LANTERN.id) {
                        gentleWarmth = Math.max(gentleWarmth, 0.18);
                    }
                }
            }
        }

        return combineAmbient(base, by, exposedToSky, tod, raining, inWaterOrWet, gentleWarmth, intenseHeat);
    }

    /**
     * Continuous piecewise-linear thermal colour gradient across [0.0 .. 1.0].
     * Writes r, g, b in [0..1] into outRgb[0..2].
     */
    public static void temperatureToRgb(double ambient, float[] outRgb) {
        double t = Math.max(0.0, Math.min(1.0, ambient));
        for (int i = 0; i < GRADIENT_STOPS.length - 1; i++) {
            double s0 = GRADIENT_STOPS[i];
            double s1 = GRADIENT_STOPS[i + 1];
            if (t <= s1 || i == GRADIENT_STOPS.length - 2) {
                float frac = (float) ((t - s0) / (s1 - s0));
                if (frac < 0.0f) frac = 0.0f;
                if (frac > 1.0f) frac = 1.0f;
                float[] c0 = GRADIENT_RGB[i];
                float[] c1 = GRADIENT_RGB[i + 1];
                outRgb[0] = c0[0] + (c1[0] - c0[0]) * frac;
                outRgb[1] = c0[1] + (c1[1] - c0[1]) * frac;
                outRgb[2] = c0[2] + (c1[2] - c0[2]) * frac;
                return;
            }
        }
    }

    public static int temperatureToArgb(double ambient, int alpha) {
        float[] rgb = new float[3];
        temperatureToRgb(ambient, rgb);
        int r = Math.max(0, Math.min(255, Math.round(rgb[0] * 255.0f)));
        int g = Math.max(0, Math.min(255, Math.round(rgb[1] * 255.0f)));
        int b = Math.max(0, Math.min(255, Math.round(rgb[2] * 255.0f)));
        return ((alpha & 0xFF) << 24) | (r << 16) | (g << 8) | b;
    }
}
