package com.hardcoresurvival;

import com.hardcoresurvival.item.CleanWaterItem;
import com.hardcoresurvival.item.DirtyWaterBowlItem;
import com.hardcoresurvival.item.ThermometerItem;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.SmeltingRecipeManager;
import net.modificationstation.stationapi.api.event.recipe.RecipeRegisterEvent;
import net.modificationstation.stationapi.api.event.registry.ItemRegistryEvent;
import net.modificationstation.stationapi.api.event.registry.MessageListenerRegistryEvent;
import net.modificationstation.stationapi.api.mod.entrypoint.Entrypoint;
import net.modificationstation.stationapi.api.recipe.CraftingRegistry;
import net.modificationstation.stationapi.api.util.Namespace;

public class HardcoreSurvivalMod {

    @Entrypoint.Namespace
    public static Namespace NAMESPACE;

    public static Item WATER_BOWL;
    public static Item CLEAN_WATER_BOWL;
    public static Item CLEAN_WATER_BUCKET;
    public static Item THERMOMETER;

    // Nutrition: linear drain over 5 Minecraft days (120,000 ticks = 4.0 pts/day);
    // Every food item (and Cake slice) restores exactly 1.0 Nutrition point.
    // Reaching 0 Nutrition does NOT kill instantly — instead, if Nutrition is 0 at Dawn, lose 1 HP (half heart),
    // and low Nutrition linearly slows walking/swimming and mining speeds (just like Rest).
    public static final float MAX_NUTRITION = 20.0f;
    public static final float FOOD_NUTRITION_GAIN = 1.0f;
    public static final float NUTRITION_DECAY_PER_TICK = 20.0f / (5.0f * 24000.0f);
    public static final int DAWN_ZERO_NUTRITION_DAMAGE = 1;

    // 3 Minecraft days = 3 days * 24,000 ticks/day = 72,000 ticks
    public static final float MAX_HYDRATION = 20.0f;
    public static final float HYDRATION_DECAY_PER_TICK = 20.0f / (3.0f * 24000.0f);

    // Temperature (0 = hypothermia death, 10 = neutral starting point, 20 = heatstroke death)
    // 3 Minecraft hours (3,000 ticks) from 10 -> 0 or 10 -> 20 at most extreme ambient temperature without precautions
    public static final float MAX_TEMPERATURE = 20.0f;
    public static final float NEUTRAL_TEMPERATURE = 10.0f;
    public static final float TEMP_EXTREME_RATE_PER_TICK = 10.0f / 3000.0f;
    public static final double TEMP_COMFORT_MIN = 0.35;
    public static final double TEMP_COMFORT_MAX = 0.70;

    // Precise Celsius conversion scales (displayed exclusively by the Thermometer item)
    // Ambient: 0.0 -> -20.0 C, 0.35 -> 4.5 C (cold threshold), 0.70 -> 29.0 C (hot threshold), 1.0 -> 50.0 C
    // Body: 0.0 -> 32.0 C (fatal hypothermia), 10.0 -> 37.0 C (normal), 20.0 -> 42.0 C (fatal heatstroke)
    public static final double AMBIENT_MIN_CELSIUS = -20.0;
    public static final double AMBIENT_MAX_CELSIUS = 50.0;

    public static double ambientToCelsius(double ambient) {
        double clamped = Math.max(0.0, Math.min(1.0, ambient));
        return AMBIENT_MIN_CELSIUS + clamped * (AMBIENT_MAX_CELSIUS - AMBIENT_MIN_CELSIUS);
    }

    public static double bodyToCelsius(float bodyTemperature) {
        double clamped = Math.max(0.0, Math.min(MAX_TEMPERATURE, bodyTemperature));
        return 32.0 + clamped * 0.5;
    }

    // Rest (0..20): Realistic real-life linear Dawn sleep model!
    // - Sleep at ANY time at night (Dusk 12,000 through Dawn 24,000) on Ground or Bed and wake at Dawn.
    // - 8 MC hours (8,000 ticks, sleeping by 16,000 / 10:00 PM) is the baseline (0 Rest loss).
    // - Linear Dawn delta = (ticksSlept - 8,000) / 1,000.0f  (1.0 Rest point per MC hour):
    //     * 12h (Dusk 12,000 -> Dawn): +4.0 Rest recovery
    //     *  8h (16,000 -> Dawn):       0.0 Rest (exact breakeven)
    //     *  4h (20,000 -> Dawn):      -4.0 Rest
    //     *  0h (all-nighter at Dawn): -8.0 Rest
    // - If Rest reaches 0 at Dawn after < 8h sleep (or no sleep), lose 2 permanent Health (1 full Heart).
    // - ALL FIVE survival bars (Health, Rest, Nutrition, Hydration, and two-tailed Temperature around neutral 10.0)
    //   linearly scale movement and mining speeds with equal per-bar weight:
    //     * Health, Rest, Nutrition, Hydration: one-tailed wellbeing = value / 20.0 (critical threshold <= 4.0)
    //     * Temperature: two-tailed around 10.0, so half-span is 20.0 / 2 = 10.0:
    //       wellbeing = 1.0 - |temp - 10.0| / 10.0 (critical threshold <= 2.0 or >= 18.0, i.e., 4.0 / 2)
    //     * Walk/swim speed: 85%..100% per bar -> 44.37%..100% combined across all 5 bars
    //     * Mining speed:    80%..100% per bar -> 32.77%..100% combined across all 5 bars
    public static final float MAX_HEALTH = 20.0f;
    public static final float MAX_REST = 20.0f;
    public static final long NIGHT_SLEEP_START_TOD = 12000L;
    public static final long REST_BASELINE_SLEEP_TICKS = 8000L;
    public static final int DAWN_ZERO_REST_DAMAGE = 2;
    public static final float LOW_BAR_CRITICAL_THRESHOLD = 4.0f;
    public static final float TEMP_CRITICAL_MARGIN = LOW_BAR_CRITICAL_THRESHOLD / 2.0f;
    public static final float MIN_WALK_BAR_FACTOR = 0.85f;
    public static final float MIN_MINING_BAR_FACTOR = 0.80f;

    public static float computeDawnRestDelta(long ticksSlept) {
        return (float) (ticksSlept - REST_BASELINE_SLEEP_TICKS) / 1000.0f;
    }

    /** Two-tailed Temperature wellbeing in [0..1]: 1.0 at neutral 10.0, 0.0 at 0.0 (hypothermia) or 20.0 (heatstroke). */
    public static float computeTemperatureWellbeing(float temperature) {
        float halfSpan = MAX_TEMPERATURE / 2.0f;
        float distFromNeutral = Math.abs(temperature - NEUTRAL_TEMPERATURE);
        return Math.max(0.0f, Math.min(1.0f, 1.0f - (distFromNeutral / halfSpan)));
    }

    public static float computeWalkSpeedMultiplier(float health, float rest, float nutrition, float hydration, float temperature) {
        float hp = Math.max(0.0f, Math.min(1.0f, health / MAX_HEALTH));
        float r = Math.max(0.0f, Math.min(1.0f, rest / MAX_REST));
        float n = Math.max(0.0f, Math.min(1.0f, nutrition / MAX_NUTRITION));
        float h = Math.max(0.0f, Math.min(1.0f, hydration / MAX_HYDRATION));
        float t = computeTemperatureWellbeing(temperature);
        float fHp = MIN_WALK_BAR_FACTOR + (1.0f - MIN_WALK_BAR_FACTOR) * hp;
        float fRest = MIN_WALK_BAR_FACTOR + (1.0f - MIN_WALK_BAR_FACTOR) * r;
        float fNut = MIN_WALK_BAR_FACTOR + (1.0f - MIN_WALK_BAR_FACTOR) * n;
        float fHyd = MIN_WALK_BAR_FACTOR + (1.0f - MIN_WALK_BAR_FACTOR) * h;
        float fTemp = MIN_WALK_BAR_FACTOR + (1.0f - MIN_WALK_BAR_FACTOR) * t;
        return fHp * fRest * fNut * fHyd * fTemp;
    }

    public static float computeMiningSpeedMultiplier(float health, float rest, float nutrition, float hydration, float temperature) {
        float hp = Math.max(0.0f, Math.min(1.0f, health / MAX_HEALTH));
        float r = Math.max(0.0f, Math.min(1.0f, rest / MAX_REST));
        float n = Math.max(0.0f, Math.min(1.0f, nutrition / MAX_NUTRITION));
        float h = Math.max(0.0f, Math.min(1.0f, hydration / MAX_HYDRATION));
        float t = computeTemperatureWellbeing(temperature);
        float fHp = MIN_MINING_BAR_FACTOR + (1.0f - MIN_MINING_BAR_FACTOR) * hp;
        float fRest = MIN_MINING_BAR_FACTOR + (1.0f - MIN_MINING_BAR_FACTOR) * r;
        float fNut = MIN_MINING_BAR_FACTOR + (1.0f - MIN_MINING_BAR_FACTOR) * n;
        float fHyd = MIN_MINING_BAR_FACTOR + (1.0f - MIN_MINING_BAR_FACTOR) * h;
        float fTemp = MIN_MINING_BAR_FACTOR + (1.0f - MIN_MINING_BAR_FACTOR) * t;
        return fHp * fRest * fNut * fHyd * fTemp;
    }

    @EventListener
    public void registerMessageListeners(MessageListenerRegistryEvent event) {
        HardcoreNetworking.registerListeners(event);
    }

    @EventListener
    public void registerItems(ItemRegistryEvent event) {
        WATER_BOWL = new DirtyWaterBowlItem(NAMESPACE.id("water_bowl"))
                .setTranslationKey(NAMESPACE, "water_bowl")
                .setMaxCount(1);

        CLEAN_WATER_BOWL = new CleanWaterItem(NAMESPACE.id("clean_water_bowl"), () -> Item.BOWL)
                .setTranslationKey(NAMESPACE, "clean_water_bowl")
                .setMaxCount(1);

        CLEAN_WATER_BUCKET = new CleanWaterItem(NAMESPACE.id("clean_water_bucket"), () -> Item.BUCKET)
                .setTranslationKey(NAMESPACE, "clean_water_bucket")
                .setMaxCount(1);

        THERMOMETER = new ThermometerItem(NAMESPACE.id("thermometer"))
                .setTranslationKey(NAMESPACE, "thermometer")
                .setMaxCount(1);

        // Rename vanilla Raw/Cooked Porkchops to Raw Meat / Cooked Meat
        Item.RAW_PORKCHOP.setTranslationKey(NAMESPACE, "raw_meat");
        Item.COOKED_PORKCHOP.setTranslationKey(NAMESPACE, "cooked_meat");
    }

    @EventListener
    public void registerRecipes(RecipeRegisterEvent event) {
        RecipeRegisterEvent.Vanilla type = RecipeRegisterEvent.Vanilla.fromType(event.recipeId);
        if (type == RecipeRegisterEvent.Vanilla.CRAFTING_SHAPED) {
            // Thermometer: 2 Glass vertically above 1 Redstone Dust (glass tube + redstone mercury bulb)
            CraftingRegistry.addShapedRecipe(
                    new ItemStack(THERMOMETER),
                    "G",
                    "G",
                    "R",
                    'G', Block.GLASS,
                    'R', Item.REDSTONE
            );
        } else if (type == RecipeRegisterEvent.Vanilla.CRAFTING_SHAPELESS) {
            // Filter or brew Dirty Water Bucket -> Clean Water Bucket
            registerPurificationRecipes(new ItemStack(Item.WATER_BUCKET), new ItemStack(CLEAN_WATER_BUCKET));

            // Filter or brew Dirty Water Bowl -> Clean Water Bowl
            registerPurificationRecipes(new ItemStack(WATER_BOWL), new ItemStack(CLEAN_WATER_BOWL));

            // Melting/packing Snow (Snowball or Snow Block) with empty Bowl or Bucket -> Dirty Water container
            CraftingRegistry.addShapelessRecipe(new ItemStack(WATER_BOWL), new ItemStack(Item.BOWL), new ItemStack(Item.SNOWBALL));
            CraftingRegistry.addShapelessRecipe(new ItemStack(WATER_BOWL), new ItemStack(Item.BOWL), new ItemStack(Block.SNOW_BLOCK));
            CraftingRegistry.addShapelessRecipe(new ItemStack(Item.WATER_BUCKET), new ItemStack(Item.BUCKET), new ItemStack(Item.SNOWBALL));
            CraftingRegistry.addShapelessRecipe(new ItemStack(Item.WATER_BUCKET), new ItemStack(Item.BUCKET), new ItemStack(Block.SNOW_BLOCK));
        } else if (type == RecipeRegisterEvent.Vanilla.SMELTING) {
            // Boil Water Bucket in a Furnace -> Clean Water Bucket (wooden Water Bowl excluded since it would burn)
            SmeltingRecipeManager.getInstance().addRecipe(Item.WATER_BUCKET.id, new ItemStack(CLEAN_WATER_BUCKET));
        }
    }

    private void registerPurificationRecipes(ItemStack dirtyContainer, ItemStack cleanOutput) {
        // Filtering media: Sand, Gravel, Wool (any color metadata -1), or Charcoal (Item.COAL meta 1)
        CraftingRegistry.addShapelessRecipe(cleanOutput.copy(), dirtyContainer.copy(), new ItemStack(Block.SAND));
        CraftingRegistry.addShapelessRecipe(cleanOutput.copy(), dirtyContainer.copy(), new ItemStack(Block.GRAVEL));
        CraftingRegistry.addShapelessRecipe(cleanOutput.copy(), dirtyContainer.copy(), new ItemStack(Block.WOOL, 1, -1));
        CraftingRegistry.addShapelessRecipe(cleanOutput.copy(), dirtyContainer.copy(), new ItemStack(Item.COAL, 1, 1));

        // Alcohol / fermentation brewing with Sugar
        CraftingRegistry.addShapelessRecipe(cleanOutput.copy(), dirtyContainer.copy(), new ItemStack(Item.SUGAR));
    }
}
