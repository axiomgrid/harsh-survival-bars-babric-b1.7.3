package com.hardcoresurvival;

public interface SurvivalStatsAccess {
    float hsb$getNutrition();
    void hsb$setNutrition(float value);
    void hsb$addNutrition(float amount);

    float hsb$getHydration();
    void hsb$setHydration(float value);
    void hsb$addHydration(float amount);

    float hsb$getTemperature();
    void hsb$setTemperature(float value);
    double hsb$getAmbientTemperature();

    float hsb$getRest();
    void hsb$setRest(float value);
    float hsb$getWalkSpeedMultiplier();
    float hsb$getMiningSpeedMultiplier();

    boolean hsb$isPermadead();
    void hsb$setPermadead(boolean dead);

    boolean hsb$isGhostMode();
    void hsb$setGhostMode(boolean ghost);

    void hsb$drinkDirtyWater();
    void hsb$drinkCleanWater();
    boolean hsb$tryDrinkWaterSourceBlock();
    boolean hsb$trySleepOnGround();
    boolean hsb$trySleepOnGroundBlock();
    boolean hsb$isSleepingOnGround();

    void hsb$recordMealEaten();
    void hsb$recordRainCollected();
    void hsb$damageFromPoison(int amount, String cause);
    void hsb$onBedSleepFinished(long ticksSlept, boolean nightmare);
    String hsb$consumePendingSleepSave();

    String hsb$getDeathCause();
    void hsb$setDeathCause(String cause);
    long hsb$getDaysSurvived();

    int hsb$getCleanWaterDrunk();
    int hsb$getDirtyWaterDrunk();
    int hsb$getMealsEaten();
    int hsb$getRainCollected();
    int hsb$getExhaustionCollapses();
    int hsb$getNightmaresEndured();
    int hsb$getPoisonDamageTaken();
    int hsb$getMobsSlain();

    // Multiplayer server-authoritative survival stats sync
    void hsb$applyServerSync(
            float nutrition, float hydration, float temperature, double ambientTemp, float rest,
            boolean permadead, boolean ghostMode,
            int cleanWater, int dirtyWater, int meals, int rain,
            int collapses, int nightmares, int poisonDmg, int mobsSlain,
            long daysSurvived,
            String deathCause
    );
}
