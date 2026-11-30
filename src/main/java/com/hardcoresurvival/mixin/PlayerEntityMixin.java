package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreNetworking;
import com.hardcoresurvival.HardcoreSurvivalMod;
import com.hardcoresurvival.ServerPlayerHooks;
import com.hardcoresurvival.ServerWorldCheckpointBridge;
import com.hardcoresurvival.SurvivalStatsAccess;
import com.hardcoresurvival.TemperatureField;
import com.hardcoresurvival.WorldStorageAccess;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.SleepAttemptResult;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Locale;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin extends LivingEntity implements SurvivalStatsAccess {

    @Shadow
    protected boolean sleeping;

    @Shadow
    private int sleepTimer;

    @Shadow
    public Vec3i sleepingPos;

    @Shadow
    public float sleepOffsetX;

    @Shadow
    public float sleepOffsetY;

    @Shadow
    public float sleepOffsetZ;

    @Shadow
    public abstract boolean isSleeping();

    @Unique
    private boolean hsb$sleepingOnGround = false;

    @Unique
    private double hsb$groundSleepX = 0.0;

    @Unique
    private double hsb$groundSleepFeetY = 0.0;

    @Unique
    private double hsb$groundSleepZ = 0.0;

    @Unique
    private float hsb$groundSleepRotation = 0.0f;

    @Unique
    private String hsb$pendingSleepSave = null;

    @Unique
    private float hsb$nutrition = HardcoreSurvivalMod.MAX_NUTRITION;

    @Unique
    private float hsb$hydration = HardcoreSurvivalMod.MAX_HYDRATION;

    @Unique
    private float hsb$temperature = HardcoreSurvivalMod.NEUTRAL_TEMPERATURE;

    @Unique
    private float hsb$rest = HardcoreSurvivalMod.MAX_REST;

    // Tracks the Minecraft day index of the last Dawn processed (either by waking from sleep or staying awake)
    @Unique
    private long hsb$lastDawnDay = -1L;

    // Multiplayer authoritative heartbeat sync cooldown
    @Unique
    private int hsb$syncCooldown = 0;

    @Unique
    private boolean hsb$permadead = false;

    @Unique
    private boolean hsb$ghostMode = false;

    @Unique
    private int hsb$lastRecordedHealth = 20;

    @Unique
    private int hsb$drinkCooldown = 0;

    @Unique
    private boolean hsb$deathTriggered = false;

    @Unique
    private long hsb$lastWorldTime = -1L;

    @Unique
    private int hsb$ambientSampleCooldown = 0;

    @Unique
    private double hsb$cachedAmbientTemp = 0.52;

    @Unique
    private boolean hsb$lowNutritionWarned = false;

    @Unique
    private boolean hsb$lowHydrationWarned = false;

    @Unique
    private boolean hsb$lowRestWarned = false;

    @Unique
    private boolean hsb$coldWarned = false;

    @Unique
    private boolean hsb$hotWarned = false;

    @Unique
    private String hsb$deathCause = "Slain in hardcore mode";

    @Unique
    private long hsb$daysSurvived = 0L;

    @Unique
    private boolean hsb$customDeathCauseSet = false;

    @Unique
    private boolean hsb$memorialWritten = false;

    // Per-run memorial counters (persisted in player NBT)
    @Unique
    private int hsb$cleanWaterDrunk = 0;

    @Unique
    private int hsb$dirtyWaterDrunk = 0;

    @Unique
    private int hsb$mealsEaten = 0;

    @Unique
    private int hsb$rainCollected = 0;

    @Unique
    private int hsb$exhaustionCollapses = 0;

    @Unique
    private int hsb$nightmaresEndured = 0;

    @Unique
    private int hsb$poisonDamageTaken = 0;

    @Unique
    private int hsb$mobsSlain = 0;

    public PlayerEntityMixin(World world) {
        super(world);
    }

    @Override
    public float hsb$getNutrition() {
        return hsb$nutrition;
    }

    @Override
    public void hsb$setNutrition(float value) {
        this.hsb$nutrition = Math.max(0.0f, Math.min(HardcoreSurvivalMod.MAX_NUTRITION, value));
    }

    @Override
    public void hsb$addNutrition(float amount) {
        hsb$setNutrition(this.hsb$nutrition + amount);
    }

    @Override
    public float hsb$getHydration() {
        return hsb$hydration;
    }

    @Override
    public void hsb$setHydration(float value) {
        this.hsb$hydration = Math.max(0.0f, Math.min(HardcoreSurvivalMod.MAX_HYDRATION, value));
    }

    @Override
    public void hsb$addHydration(float amount) {
        hsb$setHydration(this.hsb$hydration + amount);
    }

    @Override
    public float hsb$getTemperature() {
        return hsb$temperature;
    }

    @Override
    public void hsb$setTemperature(float value) {
        this.hsb$temperature = Math.max(0.0f, Math.min(HardcoreSurvivalMod.MAX_TEMPERATURE, value));
    }

    @Override
    public double hsb$getAmbientTemperature() {
        return this.hsb$cachedAmbientTemp;
    }

    @Override
    public float hsb$getRest() {
        return hsb$rest;
    }

    @Override
    public void hsb$setRest(float value) {
        this.hsb$rest = Math.max(0.0f, Math.min(HardcoreSurvivalMod.MAX_REST, value));
    }

    @Override
    public float hsb$getWalkSpeedMultiplier() {
        return HardcoreSurvivalMod.computeWalkSpeedMultiplier(
                this.health, this.hsb$rest, this.hsb$nutrition, this.hsb$hydration, this.hsb$temperature
        );
    }

    @Override
    public float hsb$getMiningSpeedMultiplier() {
        return HardcoreSurvivalMod.computeMiningSpeedMultiplier(
                this.health, this.hsb$rest, this.hsb$nutrition, this.hsb$hydration, this.hsb$temperature
        );
    }

    @Override
    public boolean hsb$isPermadead() {
        return hsb$permadead;
    }

    @Override
    public void hsb$setPermadead(boolean dead) {
        this.hsb$permadead = dead;
    }

    @Override
    public boolean hsb$isGhostMode() {
        return hsb$ghostMode;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void hsb$setGhostMode(boolean ghost) {
        this.hsb$ghostMode = ghost;
        if (ghost) {
            PlayerEntity self = (PlayerEntity) (Object) this;
            this.dead = false;
            this.deathTime = 0;
            this.hurtTime = 0;
            this.hsb$deathTriggered = false;
            this.health = 1;
            this.noClip = true;
            this.fireTicks = 0;
            this.air = this.maxAir;
            if (this.world != null) {
                if (!this.world.entities.contains(self)) {
                    this.world.spawnEntity(self);
                }
                if (!this.world.players.contains(self)) {
                    this.world.players.add(self);
                }
            }
        } else {
            this.noClip = false;
        }
    }

    @Unique
    private void hsb$coolFromDrinking() {
        if (this.hsb$temperature > HardcoreSurvivalMod.NEUTRAL_TEMPERATURE) {
            this.hsb$temperature = Math.max(HardcoreSurvivalMod.NEUTRAL_TEMPERATURE, this.hsb$temperature - 4.0f);
        }
    }

    @Override
    public void hsb$drinkDirtyWater() {
        if (this.world != null && this.world.isRemote) {
            return;
        }
        hsb$setHydration(HardcoreSurvivalMod.MAX_HYDRATION);
        hsb$coolFromDrinking();
        this.hsb$dirtyWaterDrunk++;
        hsb$damageFromPoison(1, "Succumbed to dirty water poisoning");
        HardcoreNetworking.sendSyncToClient((PlayerEntity) (Object) this);
    }

    @Override
    public void hsb$drinkCleanWater() {
        if (this.world != null && this.world.isRemote) {
            return;
        }
        hsb$setHydration(HardcoreSurvivalMod.MAX_HYDRATION);
        hsb$coolFromDrinking();
        this.hsb$cleanWaterDrunk++;
        HardcoreNetworking.sendSyncToClient((PlayerEntity) (Object) this);
    }

    @Override
    public void hsb$recordMealEaten() {
        if (this.world != null && this.world.isRemote) {
            return;
        }
        this.hsb$mealsEaten++;
        HardcoreNetworking.sendSyncToClient((PlayerEntity) (Object) this);
    }

    @Override
    public void hsb$recordRainCollected() {
        if (this.world != null && this.world.isRemote) {
            return;
        }
        this.hsb$rainCollected++;
        HardcoreNetworking.sendSyncToClient((PlayerEntity) (Object) this);
    }

    @Unique
    private void hsb$damageDirect(int amount, String cause, boolean isPoison) {
        if ((this.world != null && this.world.isRemote) || this.hsb$ghostMode || this.hsb$permadead || amount <= 0) {
            return;
        }
        if (isPoison) {
            this.hsb$poisonDamageTaken += amount;
        }
        this.hsb$deathCause = cause;
        this.hsb$customDeathCauseSet = true;

        // Apply direct health loss so armor and hurt-invulnerability frames can never negate it
        int newHealth = Math.max(0, this.health - amount);
        this.health = newHealth;
        this.hsb$lastRecordedHealth = Math.min(this.hsb$lastRecordedHealth, newHealth);
        this.hurtTime = 10;

        if (this.health <= 0) {
            hsb$triggerPermadeath(cause);
        } else {
            if (this.world != null) {
                this.world.playSound((PlayerEntity) (Object) this, "random.hurt", 0.75f, 1.0f);
            }
            this.hsb$customDeathCauseSet = false;
            if (this instanceof ServerPlayerHooks sh) {
                sh.hsb$syncServerHealthAndInventory();
            }
        }
    }

    @Override
    public void hsb$damageFromPoison(int amount, String cause) {
        hsb$damageDirect(amount, cause, true);
    }

    @Override
    public String hsb$getDeathCause() {
        return this.hsb$deathCause;
    }

    @Override
    public void hsb$setDeathCause(String cause) {
        this.hsb$deathCause = cause;
    }

    @Override
    public long hsb$getDaysSurvived() {
        return this.hsb$daysSurvived;
    }

    @Override
    public int hsb$getCleanWaterDrunk() {
        return this.hsb$cleanWaterDrunk;
    }

    @Override
    public int hsb$getDirtyWaterDrunk() {
        return this.hsb$dirtyWaterDrunk;
    }

    @Override
    public int hsb$getMealsEaten() {
        return this.hsb$mealsEaten;
    }

    @Override
    public int hsb$getRainCollected() {
        return this.hsb$rainCollected;
    }

    @Override
    public int hsb$getExhaustionCollapses() {
        return this.hsb$exhaustionCollapses;
    }

    @Override
    public int hsb$getNightmaresEndured() {
        return this.hsb$nightmaresEndured;
    }

    @Override
    public int hsb$getPoisonDamageTaken() {
        return this.hsb$poisonDamageTaken;
    }

    @Override
    public int hsb$getMobsSlain() {
        return this.hsb$mobsSlain;
    }

    @Unique
    private void hsb$triggerPermadeath(String cause) {
        this.hsb$permadead = true;
        this.hsb$deathCause = cause;
        this.hsb$customDeathCauseSet = true;
        if (this.world != null) {
            this.hsb$daysSurvived = this.world.getTime() / 24000L;
        }
        hsb$writeMemorialFile();
        this.health = 0;
        this.hsb$lastRecordedHealth = 0;
        if (!this.hsb$deathTriggered) {
            this.hsb$deathTriggered = true;
            this.onKilledBy(null);
        }
    }

    @Unique
    private void hsb$writeMemorialFile() {
        if (this.hsb$memorialWritten || this.world == null) {
            return;
        }
        this.hsb$memorialWritten = true;
        try {
            if (!(this.world instanceof WorldStorageAccess storageAccess)) {
                return;
            }
            WorldStorage ws = storageAccess.hsb$getStorage();
            if (ws == null) {
                return;
            }
            File marker = ws.getWorldPropertiesFile("hardcore_memorial");
            if (marker == null) {
                return;
            }
            File dataDir = marker.getParentFile();
            File worldDir = (dataDir != null && dataDir.getParentFile() != null) ? dataDir.getParentFile() : dataDir;
            if (worldDir == null || !worldDir.exists()) {
                return;
            }
            File memorial = new File(worldDir, "hardcore_memorial.txt");
            String worldName = (this.world.getProperties() != null && this.world.getProperties().getName() != null)
                    ? this.world.getProperties().getName()
                    : "Unknown World";
            try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(memorial), StandardCharsets.UTF_8))) {
                out.println("====================================================");
                out.println("       HSB (HARSH SURVIVAL BARS) - MEMORIAL      ");
                out.println("====================================================");
                out.println("World:                " + worldName);
                out.println("Recorded On:          " + new Date());
                out.println("Cause of Death:       " + this.hsb$deathCause);
                out.println("Minecraft Days Lived: " + this.hsb$daysSurvived);
                out.println("Final Coordinates:    X=" + MathHelper.floor(this.x)
                        + ", Y=" + MathHelper.floor(this.y)
                        + ", Z=" + MathHelper.floor(this.z));
                out.println("----------------------------------------------------");
                out.println("Meals Eaten:          " + this.hsb$mealsEaten);
                out.println("Clean Water Drunk:    " + this.hsb$cleanWaterDrunk);
                out.println("Dirty Water Drunk:    " + this.hsb$dirtyWaterDrunk);
                out.println("Rainwater Collected:  " + this.hsb$rainCollected);
                out.println("Poison Damage Taken:  " + this.hsb$poisonDamageTaken);
                out.println("Dawn Harm Penalties:  " + this.hsb$exhaustionCollapses);
                out.println("Outdoor Attacks:      " + this.hsb$nightmaresEndured);
                out.println("Mobs Slain:           " + this.hsb$mobsSlain);
                out.println("====================================================");
            }
        } catch (Throwable ignored) {
            // Never interrupt death flow if file I/O is unavailable
        }
    }

    @Unique
    private double hsb$computeAmbientTemperature() {
        if (this.world == null) {
            return 0.52;
        }
        int bx = MathHelper.floor(this.x);
        int by = MathHelper.floor(this.y);
        int bz = MathHelper.floor(this.z);
        return TemperatureField.computeAmbientAt(this.world, bx, by, bz, this.isSubmergedInWater() || this.isWet());
    }

    @Unique
    private int hsb$countLeatherArmorPieces() {
        PlayerEntity self = (PlayerEntity) (Object) this;
        int count = 0;
        if (self.inventory != null && self.inventory.armor != null) {
            for (ItemStack stack : self.inventory.armor) {
                if (stack != null) {
                    Item item = stack.getItem();
                    if (item == Item.LEATHER_HELMET || item == Item.LEATHER_CHESTPLATE
                            || item == Item.LEATHER_LEGGINGS || item == Item.LEATHER_BOOTS) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    @Unique
    private void hsb$applyTemperatureTicks(long ticks, double ambient) {
        int leatherPieces = hsb$countLeatherArmorPieces();
        // Each piece of leather armor slows hazardous temperature change by 15% (up to 60% with full leather)
        float insulationFactor = 1.0f - 0.15f * leatherPieces;
        float deltaPerTick;

        if (ambient < HardcoreSurvivalMod.TEMP_COMFORT_MIN) {
            double deficit = (HardcoreSurvivalMod.TEMP_COMFORT_MIN - ambient) / HardcoreSurvivalMod.TEMP_COMFORT_MIN;
            double severity = Math.min(1.0, Math.max(0.0, deficit));
            deltaPerTick = -(float) (severity * HardcoreSurvivalMod.TEMP_EXTREME_RATE_PER_TICK);
            // Slow cooling if losing temperature below neutral (or always slow drift away from comfort)
            if (this.hsb$temperature <= HardcoreSurvivalMod.NEUTRAL_TEMPERATURE) {
                deltaPerTick *= insulationFactor;
            }
        } else if (ambient > HardcoreSurvivalMod.TEMP_COMFORT_MAX) {
            double excess = (ambient - HardcoreSurvivalMod.TEMP_COMFORT_MAX) / (1.0 - HardcoreSurvivalMod.TEMP_COMFORT_MAX);
            double severity = Math.min(1.0, Math.max(0.0, excess));
            deltaPerTick = (float) (severity * HardcoreSurvivalMod.TEMP_EXTREME_RATE_PER_TICK);
            if (this.hsb$temperature >= HardcoreSurvivalMod.NEUTRAL_TEMPERATURE) {
                deltaPerTick *= insulationFactor;
            }
        } else {
            // Inside comfortable temperature band: gradually normalize back toward neutral 10.0
            float normalizeRate = 10.0f / 2000.0f;
            float diff = HardcoreSurvivalMod.NEUTRAL_TEMPERATURE - this.hsb$temperature;
            float maxStep = normalizeRate * ticks;
            if (Math.abs(diff) <= maxStep) {
                this.hsb$temperature = HardcoreSurvivalMod.NEUTRAL_TEMPERATURE;
            } else {
                this.hsb$temperature += Math.signum(diff) * maxStep;
            }
            return;
        }

        this.hsb$temperature = Math.max(0.0f, Math.min(HardcoreSurvivalMod.MAX_TEMPERATURE, this.hsb$temperature + deltaPerTick * ticks));
    }

    @Unique
    private void hsb$applySleepSurvivalTicks(long ticksSlept, long sleepStartWorldTime) {
        if (ticksSlept <= 0L) {
            return;
        }
        this.hsb$nutrition = Math.max(0.0f, this.hsb$nutrition - HardcoreSurvivalMod.NUTRITION_DECAY_PER_TICK * ticksSlept);
        this.hsb$hydration = Math.max(0.0f, this.hsb$hydration - HardcoreSurvivalMod.HYDRATION_DECAY_PER_TICK * ticksSlept);

        // Integrate temperature across 4 time slices so day->night / night->day transitions during sleep are accurate
        int steps = 4;
        long stepTicks = ticksSlept / steps;
        long remainder = ticksSlept - stepTicks * steps;
        int bx = MathHelper.floor(this.x);
        int by = MathHelper.floor(this.y);
        int bz = MathHelper.floor(this.z);
        double baseCol = TemperatureField.sampleBaseColumnTemperature(this.world, bx, bz);
        boolean exposedToSky = this.world != null && this.world.hasSkyLight(bx, by + 1, bz);
        boolean raining = this.world != null && this.world.isRaining();
        boolean wet = this.isSubmergedInWater() || this.isWet();

        double gentleWarmth = 0.0;
        double intenseHeat = 0.0;
        if (this.world != null) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        int id = this.world.getBlockId(bx + dx, by + dy, bz + dz);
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
        }

        double lastAmbient = 0.52;
        for (int s = 0; s < steps; s++) {
            long dt = (s == steps - 1) ? (stepTicks + remainder) : stepTicks;
            if (dt <= 0L) continue;
            long midTime = sleepStartWorldTime + stepTicks * s + dt / 2L;
            long tod = Math.floorMod(midTime, 24000L);
            lastAmbient = TemperatureField.combineAmbient(baseCol, by, exposedToSky, tod, raining, wet, gentleWarmth, intenseHeat);
            hsb$applyTemperatureTicks(dt, lastAmbient);
        }
        this.hsb$cachedAmbientTemp = lastAmbient;
    }

    /**
     * Applies the realistic linear Dawn Rest update for {@code ticksSlept} (0 if awake all night,
     * up to 12,000 if slept from Dusk 12,000 to Dawn 24,000).
     * Returns true if zero-rest Dawn health damage was inflicted (and checks permadeath).
     */
    @Unique
    private boolean hsb$applyDawnRestUpdate(long ticksSlept) {
        float delta = HardcoreSurvivalMod.computeDawnRestDelta(ticksSlept);
        this.hsb$rest = Math.max(0.0f, Math.min(HardcoreSurvivalMod.MAX_REST, this.hsb$rest + delta));
        this.hsb$lowRestWarned = (this.hsb$rest <= 4.0f);

        if (this.hsb$rest <= 0.0f && ticksSlept < HardcoreSurvivalMod.REST_BASELINE_SLEEP_TICKS) {
            this.hsb$exhaustionCollapses++;
            hsb$damageDirect(HardcoreSurvivalMod.DAWN_ZERO_REST_DAMAGE, "Died of sleep deprivation at dawn", false);
            return true;
        }
        return false;
    }

    /**
     * Applies the Dawn zero-Nutrition penalty: if Nutrition is 0 at Dawn, lose 1 HP (half heart).
     * Returns true if starvation Dawn damage was inflicted.
     */
    @Unique
    private boolean hsb$applyDawnNutritionUpdate() {
        if (this.hsb$nutrition <= 0.0f && !this.hsb$permadead && this.health > 0) {
            hsb$damageDirect(HardcoreSurvivalMod.DAWN_ZERO_NUTRITION_DAMAGE, "Died of starvation at dawn", false);
            return true;
        }
        return false;
    }

    @Override
    public void hsb$onBedSleepFinished(long ticksSlept, boolean fatalAttackInSleep) {
        if (this.hsb$ghostMode || this.hsb$permadead) {
            return;
        }
        PlayerEntity self = (PlayerEntity) (Object) this;
        long wakeWorldTime = (this.world != null) ? this.world.getTime() : 0L;
        long startWorldTime = wakeWorldTime - ticksSlept;
        if (this.world != null) {
            this.hsb$lastWorldTime = wakeWorldTime;
            // Mark this Dawn day as already processed so the tick loop never double-applies Dawn
            this.hsb$lastDawnDay = Math.floorDiv(wakeWorldTime, 24000L);
        }

        hsb$applySleepSurvivalTicks(ticksSlept, startWorldTime);

        if (fatalAttackInSleep) {
            this.hsb$nightmaresEndured++;
            hsb$triggerPermadeath("Attacked and killed in your sleep outdoors");
            return;
        }

        if (this.hsb$hydration <= 0.0f) {
            hsb$triggerPermadeath("Died of dehydration in your sleep");
            return;
        }
        if (this.hsb$temperature <= 0.0f) {
            hsb$triggerPermadeath("Froze to death in your sleep");
            return;
        }
        if (this.hsb$temperature >= HardcoreSurvivalMod.MAX_TEMPERATURE) {
            hsb$triggerPermadeath("Died of heatstroke in your sleep");
            return;
        }

        boolean onGround = this.hsb$sleepingOnGround;
        float delta = HardcoreSurvivalMod.computeDawnRestDelta(ticksSlept);
        boolean tookZeroRestDmg = hsb$applyDawnRestUpdate(ticksSlept);
        if (this.hsb$permadead || this.health <= 0) {
            return;
        }
        boolean tookStarveDmg = hsb$applyDawnNutritionUpdate();
        if (this.hsb$permadead || this.health <= 0) {
            return;
        }

        double hours = ticksSlept / 1000.0;
        String deltaStr = (delta >= 0.0f)
                ? String.format(Locale.US, "\u00a7a+%.1f Rest", delta)
                : String.format(Locale.US, "\u00a7c%.1f Rest", delta);
        String dmgNote = (tookZeroRestDmg ? " \u00a7c(-2 HP sleep deprivation!)" : "")
                + (tookStarveDmg ? " \u00a7c(-1 HP starvation!)" : "");
        String summary = String.format(
                Locale.US,
                "%.1fh (%s\u00a7d -> %.1f/20)%s",
                hours, deltaStr, this.hsb$rest, dmgNote
        );

        if (onGround) {
            self.sendMessage("\u00a7d[Survival] Slept on ground for " + summary + " (use a bed to save).");
        } else {
            self.sendMessage("\u00a7d[Survival] Slept in bed for " + summary + ".");
            // In Singleplayer, schedule local world checkpoint save;
            // on Dedicated Servers, WorldMixin checks that ALL online players slept in beds together.
            if (!(this instanceof ServerPlayerHooks)) {
                this.hsb$pendingSleepSave = "Bed";
            }
        }
    }

    @Override
    public boolean hsb$isSleepingOnGround() {
        return this.hsb$sleepingOnGround;
    }

    @Override
    public String hsb$consumePendingSleepSave() {
        String pending = this.hsb$pendingSleepSave;
        this.hsb$pendingSleepSave = null;
        return pending;
    }

    // Scale block mining speed linearly with Rest (40% at 0/20 .. 100% at 20/20)
    @Inject(method = "getBlockBreakingSpeed", at = @At("RETURN"), cancellable = true)
    private void hsb$applyRestMiningSpeed(Block block, CallbackInfoReturnable<Float> cir) {
        if (this.hsb$ghostMode || this.hsb$permadead) {
            return;
        }
        cir.setReturnValue(cir.getReturnValue() * hsb$getMiningSpeedMultiplier());
    }

    @Inject(method = "trySleep", at = @At("HEAD"), cancellable = true)
    private void hsb$checkNightBeforeBedSleep(int x, int y, int z, CallbackInfoReturnable<SleepAttemptResult> cir) {
        if (this.hsb$ghostMode || this.hsb$permadead) {
            cir.setReturnValue(SleepAttemptResult.OTHER_PROBLEM);
            return;
        }
        if (this.world != null) {
            long tod = Math.floorMod(this.world.getTime(), 24000L);
            if (tod < HardcoreSurvivalMod.NIGHT_SLEEP_START_TOD) {
                ((PlayerEntity) (Object) this).sendMessage("\u00a7e[Survival] You can only sleep at night (after dusk).");
                cir.setReturnValue(SleepAttemptResult.OTHER_PROBLEM);
                return;
            }
        }
        this.hsb$sleepingOnGround = false;
    }

    // Use HSB's own Dusk (12,000) -> Dawn (24,000) night window instead of vanilla's sky-dependent canMonsterSpawn()
    @Redirect(method = "trySleep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;canMonsterSpawn()Z"))
    private boolean hsb$allowFullNightBedSleep(World world) {
        return false;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;canMonsterSpawn()Z"))
    private boolean hsb$keepSleepingUntilDawn(World world) {
        return false;
    }

    @Inject(method = "isSleepingInBed", at = @At("HEAD"), cancellable = true)
    private void hsb$allowGroundSleepWithoutBed(CallbackInfoReturnable<Boolean> cir) {
        if (this.hsb$sleepingOnGround) {
            cir.setReturnValue(!this.hsb$ghostMode && !this.hsb$permadead);
        }
    }

    @Inject(method = "getSleepingRotation", at = @At("HEAD"), cancellable = true)
    private void hsb$getGroundSleepRotation(CallbackInfoReturnable<Float> cir) {
        if (this.hsb$sleepingOnGround) {
            cir.setReturnValue(this.hsb$groundSleepRotation);
        }
    }

    @Inject(method = "setSpawnPos", at = @At("HEAD"), cancellable = true)
    private void hsb$preventGroundSleepOverwritingSpawn(Vec3i pos, CallbackInfo ci) {
        if (this.hsb$sleepingOnGround) {
            ci.cancel();
        }
    }

    @Inject(method = "wakeUp", at = @At("TAIL"))
    private void hsb$onWakeUpFromSleep(boolean resetSleepTimer, boolean updateSleepingPlayers, boolean setSpawn, CallbackInfo ci) {
        if (this.hsb$sleepingOnGround) {
            this.hsb$sleepingOnGround = false;
            this.setPosition(this.hsb$groundSleepX, this.hsb$groundSleepFeetY + (double) this.standingEyeHeight, this.hsb$groundSleepZ);
        }
    }

    @Override
    public boolean hsb$trySleepOnGround() {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (this.world == null || this.hsb$ghostMode || this.hsb$permadead || this.dead || this.isSleeping()) {
            return false;
        }
        long tod = Math.floorMod(this.world.getTime(), 24000L);
        if (tod < HardcoreSurvivalMod.NIGHT_SLEEP_START_TOD) {
            self.sendMessage("\u00a7e[Survival] You can only sleep at night (after dusk).");
            return false;
        }
        if (this.world.dimension != null && this.world.dimension.isNether) {
            self.sendMessage("\u00a7c[Survival] You cannot sleep in the Nether!");
            return false;
        }
        if (!this.onGround || this.vehicle != null) {
            self.sendMessage("\u00a7e[Survival] You must be standing on solid ground to sleep.");
            return false;
        }
        int bx = MathHelper.floor(this.x);
        int feetY = MathHelper.floor(this.boundingBox.minY);
        int bz = MathHelper.floor(this.z);
        Material feetMat = this.world.getMaterial(bx, feetY, bz);
        if (this.isSubmergedInWater() || this.fireTicks > 0 || feetMat == Material.WATER || feetMat == Material.LAVA) {
            self.sendMessage("\u00a7c[Survival] You cannot sleep in water, lava, or fire!");
            return false;
        }

        this.hsb$groundSleepX = this.x;
        this.hsb$groundSleepFeetY = this.boundingBox.minY;
        this.hsb$groundSleepZ = this.z;
        int quadrant = MathHelper.floor((double) (this.yaw * 4.0f / 360.0f) + 0.5) & 3;
        this.hsb$groundSleepRotation = quadrant * 90.0f;
        this.hsb$sleepingOnGround = true;

        this.setBoundingBoxSpacing(0.2F, 0.2F);
        this.standingEyeHeight = 0.2F;
        this.setPosition(this.x, this.hsb$groundSleepFeetY + 0.25D, this.z);
        this.sleeping = true;
        this.sleepTimer = 0;
        this.sleepingPos = new Vec3i(bx, feetY, bz);
        this.velocityX = 0.0D;
        this.velocityY = 0.0D;
        this.velocityZ = 0.0D;
        this.sleepOffsetX = 0.0F;
        this.sleepOffsetY = 0.0F;
        this.sleepOffsetZ = 0.0F;
        if (!this.world.isRemote) {
            this.world.updateSleepingPlayers();
            if (this instanceof ServerPlayerHooks sh) {
                sh.hsb$broadcastGroundSleepStart(bx, feetY, bz);
            }
        }
        return true;
    }

    @Unique
    private static boolean hsb$isInteractiveBlock(int id) {
        return id == Block.BED.id
                || id == Block.CHEST.id
                || id == Block.FURNACE.id
                || id == Block.LIT_FURNACE.id
                || id == Block.CRAFTING_TABLE.id
                || id == Block.DOOR.id
                || id == Block.IRON_DOOR.id
                || id == Block.TRAPDOOR.id
                || id == Block.LEVER.id
                || id == Block.BUTTON.id
                || id == Block.CAKE.id
                || id == Block.JUKEBOX.id
                || id == Block.NOTE_BLOCK.id
                || id == Block.DISPENSER.id
                || id == Block.REPEATER.id
                || id == Block.POWERED_REPEATER.id;
    }

    @Override
    public boolean hsb$trySleepOnGroundBlock() {
        if (this.world == null || this.hsb$ghostMode || this.hsb$permadead || this.isSleeping() || !this.isSneaking()) {
            return false;
        }
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (self.inventory.getSelectedItem() != null) {
            return false;
        }
        float pitch = this.pitch;
        float yaw = this.yaw;
        Vec3d start = Vec3d.createCached(this.x, this.y + 1.62 - (double) this.standingEyeHeight, this.z);
        float cosYaw = MathHelper.cos(-yaw * 0.017453292F - (float) Math.PI);
        float sinYaw = MathHelper.sin(-yaw * 0.017453292F - (float) Math.PI);
        float cosPitch = -MathHelper.cos(-pitch * 0.017453292F);
        float sinPitch = MathHelper.sin(-pitch * 0.017453292F);
        Vec3d end = start.add((double) (sinYaw * cosPitch) * 4.5, (double) sinPitch * 4.5, (double) (cosYaw * cosPitch) * 4.5);

        HitResult hit = this.world.raycast(start, end, false);
        if (hit != null && hit.type == HitResultType.BLOCK && hit.side == 1) {
            int id = this.world.getBlockId(hit.blockX, hit.blockY, hit.blockZ);
            if (id > 0 && !hsb$isInteractiveBlock(id)) {
                if (!this.world.isRemote) {
                    hsb$trySleepOnGround();
                }
                return true;
            }
        }
        return false;
    }

    @Inject(method = "onKilledOther", at = @At("HEAD"))
    private void hsb$onKilledMob(LivingEntity other, CallbackInfo ci) {
        if (!this.hsb$ghostMode && !this.hsb$permadead) {
            this.hsb$mobsSlain++;
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void hsb$onTickHead(CallbackInfo ci) {
        if (hsb$drinkCooldown > 0) {
            hsb$drinkCooldown--;
        }

        // If player reloaded a save where they already permanently died and hadn't entered Ghost Mode
        if (hsb$permadead && !hsb$ghostMode) {
            this.health = 0;
            if (!this.dead && !this.hsb$deathTriggered) {
                this.hsb$deathTriggered = true;
                this.onKilledBy(null);
            }
            return;
        }

        // Spectator / Ghost Mode flight physics & safety
        if (hsb$ghostMode) {
            this.dead = false;
            this.deathTime = 0;
            this.health = 1;
            this.fireTicks = 0;
            this.fallDistance = 0.0f;
            this.air = this.maxAir;
            this.noClip = true;
            this.velocityY *= 0.6;
            if (this.jumping) {
                this.velocityY = 0.35;
            } else if (this.isSneaking()) {
                this.velocityY = -0.35;
            }
            return;
        }

        // On multiplayer clients, survival simulation is authoritative on the server;
        // client only runs Ghost flight physics & receives synced stats via HardcoreNetworking.
        if (this.world != null && this.world.isRemote) {
            return;
        }

        // Clamp current health strictly so it can never increase above its lowest reached value
        if (this.health > hsb$lastRecordedHealth) {
            this.health = hsb$lastRecordedHealth;
        } else {
            hsb$lastRecordedHealth = this.health;
        }

        if (!this.dead && this.health > 0) {
            PlayerEntity self = (PlayerEntity) (Object) this;
            long elapsedTicks = 1L;
            if (this.world != null) {
                long currentTime = this.world.getTime();
                if (this.hsb$lastWorldTime >= 0L && currentTime > this.hsb$lastWorldTime) {
                    long delta = currentTime - this.hsb$lastWorldTime;
                    if (delta <= 24000L) {
                        elapsedTicks = delta;
                    }
                }
                this.hsb$lastWorldTime = currentTime;
            }

            // Sample ambient Perlin temperature & precautions every 10 ticks (or immediately on time jump)
            if (this.hsb$ambientSampleCooldown <= 0 || elapsedTicks > 1L) {
                this.hsb$cachedAmbientTemp = hsb$computeAmbientTemperature();
                this.hsb$ambientSampleCooldown = 10;
            } else {
                this.hsb$ambientSampleCooldown--;
            }

            // Decay Nutrition (5 MC days), Hydration (3 MC days), and update Temperature
            this.hsb$nutrition = Math.max(0.0f, this.hsb$nutrition - HardcoreSurvivalMod.NUTRITION_DECAY_PER_TICK * elapsedTicks);
            this.hsb$hydration = Math.max(0.0f, this.hsb$hydration - HardcoreSurvivalMod.HYDRATION_DECAY_PER_TICK * elapsedTicks);
            hsb$applyTemperatureTicks(elapsedTicks, this.hsb$cachedAmbientTemp);

            // Dawn check when awake:
            // - Rest drops as if 0 hours were slept (-8.0); if Rest hits 0, lose 2 HP (sleep deprivation)
            // - If Nutrition is 0 at Dawn, lose 1 HP (starvation)
            if (this.world != null) {
                long currentDay = Math.floorDiv(this.world.getTime(), 24000L);
                if (this.hsb$lastDawnDay < 0L) {
                    this.hsb$lastDawnDay = currentDay;
                } else if (currentDay > this.hsb$lastDawnDay && !self.isSleeping()) {
                    long missedDawns = currentDay - this.hsb$lastDawnDay;
                    this.hsb$lastDawnDay = currentDay;
                    for (long d = 0; d < missedDawns; d++) {
                        boolean tookRestDmg = hsb$applyDawnRestUpdate(0L);
                        if (this.hsb$permadead || this.health <= 0) {
                            return;
                        }
                        boolean tookStarveDmg = hsb$applyDawnNutritionUpdate();
                        if (this.hsb$permadead || this.health <= 0) {
                            return;
                        }
                        String dmgNote = (tookRestDmg ? " \u00a7c(-2 HP sleep deprivation!)" : "")
                                + (tookStarveDmg ? " \u00a7c(-1 HP starvation!)" : "");
                        self.sendMessage(String.format(
                                Locale.US,
                                "\u00a7d[Survival] Dawn broke without sleep! (\u00a7c-8.0 Rest\u00a7d -> %.1f/20)%s",
                                this.hsb$rest, dmgNote
                        ));
                    }
                    HardcoreNetworking.sendSyncToClient(self);
                }
            }

            // Low-bar / extreme warnings
            if (this.hsb$nutrition <= 4.0f) {
                if (!this.hsb$lowNutritionWarned) {
                    this.hsb$lowNutritionWarned = true;
                    self.sendMessage("\u00a76[Survival] You are starving! Eat food to restore speed and avoid losing health at dawn.");
                }
            } else if (this.hsb$nutrition > 5.0f) {
                this.hsb$lowNutritionWarned = false;
            }

            if (this.hsb$hydration > 0.0f && this.hsb$hydration <= HardcoreSurvivalMod.LOW_BAR_CRITICAL_THRESHOLD) {
                if (!this.hsb$lowHydrationWarned) {
                    this.hsb$lowHydrationWarned = true;
                    self.sendMessage("\u00a7b[Survival] You are severely dehydrated! Drink water soon to restore speed and avoid death.");
                }
            } else if (this.hsb$hydration > HardcoreSurvivalMod.LOW_BAR_CRITICAL_THRESHOLD + 1.0f) {
                this.hsb$lowHydrationWarned = false;
            }

            if (this.hsb$rest <= HardcoreSurvivalMod.LOW_BAR_CRITICAL_THRESHOLD) {
                if (!this.hsb$lowRestWarned) {
                    this.hsb$lowRestWarned = true;
                    self.sendMessage("\u00a7d[Survival] You are severely fatigued! Sleep early tonight to recover Rest and speed.");
                }
            } else if (this.hsb$rest > HardcoreSurvivalMod.LOW_BAR_CRITICAL_THRESHOLD + 1.0f) {
                this.hsb$lowRestWarned = false;
            }

            // Two-tailed temperature critical warnings use TEMP_CRITICAL_MARGIN (4.0 / 2 = 2.0 from either lethal extreme)
            if (this.hsb$temperature > 0.0f && this.hsb$temperature <= HardcoreSurvivalMod.TEMP_CRITICAL_MARGIN) {
                if (!this.hsb$coldWarned) {
                    this.hsb$coldWarned = true;
                    self.sendMessage("\u00a7b[Survival] You are freezing! Seek fire, torches, shelter, or leather armor to restore speed and warmth.");
                }
            } else if (this.hsb$temperature > HardcoreSurvivalMod.TEMP_CRITICAL_MARGIN + 1.0f) {
                this.hsb$coldWarned = false;
            }

            if (this.hsb$temperature < HardcoreSurvivalMod.MAX_TEMPERATURE
                    && this.hsb$temperature >= HardcoreSurvivalMod.MAX_TEMPERATURE - HardcoreSurvivalMod.TEMP_CRITICAL_MARGIN) {
                if (!this.hsb$hotWarned) {
                    this.hsb$hotWarned = true;
                    self.sendMessage("\u00a7c[Survival] You are overheating! Seek shade, water, or underground shelter to restore speed and cool down.");
                }
            } else if (this.hsb$temperature < HardcoreSurvivalMod.MAX_TEMPERATURE - HardcoreSurvivalMod.TEMP_CRITICAL_MARGIN - 1.0f) {
                this.hsb$hotWarned = false;
            }

            // Instant-lethal checks (Water, Temperature extremes, Health; Nutrition & Rest deal Dawn damage at 0)
            if (this.hsb$hydration <= 0.0f) {
                hsb$triggerPermadeath("Died of dehydration");
                return;
            }
            if (this.hsb$temperature <= 0.0f) {
                hsb$triggerPermadeath("Froze to death (Hypothermia)");
                return;
            }
            if (this.hsb$temperature >= HardcoreSurvivalMod.MAX_TEMPERATURE) {
                hsb$triggerPermadeath("Died of heatstroke (Hyperthermia)");
                return;
            }
            if (this.health <= 0) {
                hsb$triggerPermadeath("Slain in hardcore mode");
                return;
            }

            // Periodic server -> client heartbeat sync in multiplayer
            if (this instanceof ServerPlayerHooks) {
                if (this.hsb$syncCooldown <= 0) {
                    HardcoreNetworking.sendSyncToClient(self);
                    this.hsb$syncCooldown = 10;
                } else {
                    this.hsb$syncCooldown--;
                }
            }
        }
    }

    // Block damage in Ghost Mode
    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void hsb$onDamage(Entity source, int amount, CallbackInfoReturnable<Boolean> cir) {
        if (hsb$ghostMode || hsb$permadead) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "onKilledBy", at = @At("HEAD"))
    private void hsb$onDeath(Entity killer, CallbackInfo ci) {
        if (!hsb$ghostMode) {
            this.hsb$permadead = true;
            this.hsb$deathTriggered = true;
            if (this.world != null) {
                this.hsb$daysSurvived = this.world.getTime() / 24000L;
            }
            if (!this.hsb$customDeathCauseSet) {
                this.hsb$deathCause = (killer != null) ? "Slain in combat" : "Died from fatal damage";
            }
            hsb$writeMemorialFile();
            PlayerEntity self = (PlayerEntity) (Object) this;
            HardcoreNetworking.sendSyncToClient(self);
            // In Multiplayer, ANY single player dying rolls back the entire shared world to the single checkpoint
            if (this.world != null && !this.world.isRemote && ServerWorldCheckpointBridge.handler != null) {
                ServerWorldCheckpointBridge.handler.triggerDeathRollback(self.name, this.hsb$deathCause);
            }
        }
    }

    @Inject(method = "isInsideWall", at = @At("HEAD"), cancellable = true)
    private void hsb$disableGhostWallOverlay(CallbackInfoReturnable<Boolean> cir) {
        if (hsb$ghostMode) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void hsb$blockGhostDropSelected(CallbackInfo ci) {
        if (hsb$ghostMode || hsb$permadead) {
            ci.cancel();
        }
    }

    @Inject(method = "dropItem(Lnet/minecraft/item/ItemStack;Z)V", at = @At("HEAD"), cancellable = true)
    private void hsb$blockGhostDropItem(ItemStack stack, boolean throwRandomly, CallbackInfo ci) {
        if (hsb$ghostMode) {
            ci.cancel();
        }
    }

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void hsb$blockGhostEntityInteract(Entity entity, CallbackInfo ci) {
        if (hsb$ghostMode) {
            ci.cancel();
        }
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void hsb$blockGhostAttack(Entity entity, CallbackInfo ci) {
        if (hsb$ghostMode) {
            ci.cancel();
        }
    }

    // Allow drinking directly from water source blocks ONLY with Sneak + Right-Click and an empty hand
    // (allowed when thirsty OR overheating above neutral temperature)
    @Override
    public boolean hsb$tryDrinkWaterSourceBlock() {
        boolean canDrink = hsb$hydration < HardcoreSurvivalMod.MAX_HYDRATION
                || hsb$temperature > HardcoreSurvivalMod.NEUTRAL_TEMPERATURE;
        if (hsb$ghostMode || hsb$permadead || hsb$drinkCooldown > 0
                || !canDrink
                || !this.isSneaking()) {
            return false;
        }
        PlayerEntity self = (PlayerEntity) (Object) this;
        ItemStack held = self.inventory.getSelectedItem();
        if (held != null) {
            return false;
        }

        float pitch = this.pitch;
        float yaw = this.yaw;
        Vec3d start = Vec3d.createCached(this.x, this.y + 1.62 - (double) this.standingEyeHeight, this.z);
        float cosYaw = MathHelper.cos(-yaw * 0.017453292F - (float) Math.PI);
        float sinYaw = MathHelper.sin(-yaw * 0.017453292F - (float) Math.PI);
        float cosPitch = -MathHelper.cos(-pitch * 0.017453292F);
        float sinPitch = MathHelper.sin(-pitch * 0.017453292F);
        Vec3d end = start.add((double) (sinYaw * cosPitch) * 4.5, (double) sinPitch * 4.5, (double) (cosYaw * cosPitch) * 4.5);

        HitResult hit = this.world.raycast(start, end, true);
        if (hit != null && hit.type == HitResultType.BLOCK) {
            int bx = hit.blockX;
            int by = hit.blockY;
            int bz = hit.blockZ;
            if (this.world.getMaterial(bx, by, bz) == Material.WATER && this.world.getBlockMeta(bx, by, bz) == 0) {
                if (!this.world.isRemote) {
                    hsb$drinkDirtyWater();
                    hsb$drinkCooldown = 10;
                    this.world.playSound(self, "random.splash", 0.45f, 1.35f);
                }
                return true;
            }
        }
        return false;
    }

    @Inject(method = "writeNbt", at = @At("TAIL"))
    private void hsb$writeNbt(NbtCompound nbt, CallbackInfo ci) {
        nbt.putFloat("HSB_Nutrition", this.hsb$nutrition);
        nbt.putFloat("HSB_Hydration", this.hsb$hydration);
        nbt.putFloat("HSB_Temperature", this.hsb$temperature);
        nbt.putFloat("HSB_Rest", this.hsb$rest);
        nbt.putLong("HSB_LastDawnDay", this.hsb$lastDawnDay);
        nbt.putBoolean("HSB_Permadead", this.hsb$permadead);
        nbt.putBoolean("HSB_GhostMode", this.hsb$ghostMode);
        nbt.putString("HSB_DeathCause", this.hsb$deathCause != null ? this.hsb$deathCause : "Slain in hardcore mode");
        nbt.putLong("HSB_DaysSurvived", this.hsb$daysSurvived);
        nbt.putInt("HSB_CleanWaterDrunk", this.hsb$cleanWaterDrunk);
        nbt.putInt("HSB_DirtyWaterDrunk", this.hsb$dirtyWaterDrunk);
        nbt.putInt("HSB_MealsEaten", this.hsb$mealsEaten);
        nbt.putInt("HSB_RainCollected", this.hsb$rainCollected);
        nbt.putInt("HSB_ExhaustionCollapses", this.hsb$exhaustionCollapses);
        nbt.putInt("HSB_NightmaresEndured", this.hsb$nightmaresEndured);
        nbt.putInt("HSB_PoisonDamageTaken", this.hsb$poisonDamageTaken);
        nbt.putInt("HSB_MobsSlain", this.hsb$mobsSlain);
    }

    @Inject(method = "readNbt", at = @At("TAIL"))
    private void hsb$readNbt(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains("HSB_Nutrition")) {
            this.hsb$nutrition = nbt.getFloat("HSB_Nutrition");
        }
        if (nbt.contains("HSB_Hydration")) {
            this.hsb$hydration = nbt.getFloat("HSB_Hydration");
        }
        if (nbt.contains("HSB_Temperature")) {
            this.hsb$temperature = nbt.getFloat("HSB_Temperature");
        }
        if (nbt.contains("HSB_Rest")) {
            this.hsb$rest = Math.max(0.0f, Math.min(HardcoreSurvivalMod.MAX_REST, nbt.getFloat("HSB_Rest")));
        }
        if (nbt.contains("HSB_LastDawnDay")) {
            this.hsb$lastDawnDay = nbt.getLong("HSB_LastDawnDay");
        } else {
            this.hsb$lastDawnDay = -1L;
        }
        if (nbt.contains("HSB_Permadead")) {
            this.hsb$permadead = nbt.getBoolean("HSB_Permadead");
        }
        if (nbt.contains("HSB_GhostMode")) {
            this.hsb$ghostMode = nbt.getBoolean("HSB_GhostMode");
        }
        if (nbt.contains("HSB_DeathCause")) {
            String savedCause = nbt.getString("HSB_DeathCause");
            if (savedCause != null && !savedCause.isEmpty()) {
                this.hsb$deathCause = savedCause;
                this.hsb$customDeathCauseSet = true;
            }
        }
        if (nbt.contains("HSB_DaysSurvived")) {
            this.hsb$daysSurvived = nbt.getLong("HSB_DaysSurvived");
        }
        if (nbt.contains("HSB_CleanWaterDrunk")) {
            this.hsb$cleanWaterDrunk = nbt.getInt("HSB_CleanWaterDrunk");
        }
        if (nbt.contains("HSB_DirtyWaterDrunk")) {
            this.hsb$dirtyWaterDrunk = nbt.getInt("HSB_DirtyWaterDrunk");
        }
        if (nbt.contains("HSB_MealsEaten")) {
            this.hsb$mealsEaten = nbt.getInt("HSB_MealsEaten");
        }
        if (nbt.contains("HSB_RainCollected")) {
            this.hsb$rainCollected = nbt.getInt("HSB_RainCollected");
        }
        if (nbt.contains("HSB_ExhaustionCollapses")) {
            this.hsb$exhaustionCollapses = nbt.getInt("HSB_ExhaustionCollapses");
        }
        if (nbt.contains("HSB_NightmaresEndured")) {
            this.hsb$nightmaresEndured = nbt.getInt("HSB_NightmaresEndured");
        }
        if (nbt.contains("HSB_PoisonDamageTaken")) {
            this.hsb$poisonDamageTaken = nbt.getInt("HSB_PoisonDamageTaken");
        }
        if (nbt.contains("HSB_MobsSlain")) {
            this.hsb$mobsSlain = nbt.getInt("HSB_MobsSlain");
        }
        this.hsb$lastRecordedHealth = this.health;
        this.hsb$lastWorldTime = -1L;
    }

    @Override
    public void hsb$applyServerSync(
            float nutrition, float hydration, float temperature, double ambientTemp, float rest,
            boolean permadead, boolean ghostMode,
            int cleanWater, int dirtyWater, int meals, int rain,
            int collapses, int nightmares, int poisonDmg, int mobsSlain,
            long daysSurvived,
            String deathCause
    ) {
        this.hsb$nutrition = nutrition;
        this.hsb$hydration = hydration;
        this.hsb$temperature = temperature;
        this.hsb$cachedAmbientTemp = ambientTemp;
        this.hsb$rest = rest;
        this.hsb$permadead = permadead;
        this.hsb$ghostMode = ghostMode;
        this.noClip = ghostMode;
        this.hsb$cleanWaterDrunk = cleanWater;
        this.hsb$dirtyWaterDrunk = dirtyWater;
        this.hsb$mealsEaten = meals;
        this.hsb$rainCollected = rain;
        this.hsb$exhaustionCollapses = collapses;
        this.hsb$nightmaresEndured = nightmares;
        this.hsb$poisonDamageTaken = poisonDmg;
        this.hsb$mobsSlain = mobsSlain;
        this.hsb$daysSurvived = daysSurvived;
        this.hsb$deathCause = deathCause != null ? deathCause : "Slain in hardcore mode";
    }
}
