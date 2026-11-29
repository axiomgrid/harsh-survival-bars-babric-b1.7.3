package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreNetworking;
import com.hardcoresurvival.HardcoreSurvivalMod;
import com.hardcoresurvival.ServerWorldCheckpointBridge;
import com.hardcoresurvival.SurvivalStatsAccess;
import com.hardcoresurvival.WorldStorageAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.storage.WorldStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(World.class)
public abstract class WorldMixin implements WorldStorageAccess {

    @Shadow
    public List players;

    @Shadow
    public boolean isRemote;

    @Shadow
    public int difficulty;

    @Shadow
    private boolean allPlayersSleeping;

    @Shadow
    protected WorldProperties properties;

    @Shadow
    protected WorldStorage storage;

    @Override
    public WorldStorage hsb$getStorage() {
        return this.storage;
    }

    @Shadow
    public abstract boolean canSkipNight();

    @Shadow
    protected abstract void afterSkipNight();

    @Shadow
    public abstract boolean hasSkyLight(int x, int y, int z);

    // Exclude Ghost Mode & Permadead players from multiplayer "all players sleeping" requirement
    // so living teammates can sleep normally while dead players spectate.
    @Inject(method = "updateSleepingPlayers", at = @At("HEAD"), cancellable = true)
    private void hsb$ignoreGhostsWhenUpdatingSleepingPlayers(CallbackInfo ci) {
        this.allPlayersSleeping = false;
        int livingCount = 0;
        int sleepingLivingCount = 0;
        for (Object obj : this.players) {
            if (obj instanceof PlayerEntity p) {
                if (p instanceof SurvivalStatsAccess stats && (stats.hsb$isGhostMode() || stats.hsb$isPermadead())) {
                    continue;
                }
                livingCount++;
                if (p.isSleeping()) {
                    sleepingLivingCount++;
                }
            }
        }
        this.allPlayersSleeping = (livingCount > 0 && sleepingLivingCount == livingCount);
        ci.cancel();
    }

    @Inject(method = "canSkipNight", at = @At("HEAD"), cancellable = true)
    private void hsb$ignoreGhostsInCanSkipNight(CallbackInfoReturnable<Boolean> cir) {
        if (!this.allPlayersSleeping || this.isRemote) {
            cir.setReturnValue(false);
            return;
        }
        int livingCount = 0;
        for (Object obj : this.players) {
            if (obj instanceof PlayerEntity p) {
                if (p instanceof SurvivalStatsAccess stats && (stats.hsb$isGhostMode() || stats.hsb$isPermadead())) {
                    continue;
                }
                livingCount++;
                if (!p.isFullyAsleep()) {
                    cir.setReturnValue(false);
                    return;
                }
            }
        }
        cir.setReturnValue(livingCount > 0);
    }

    // Lock server/world difficulty to Hard (3) and run Dawn sleep:
    // - Sleep allowed at any time during night (tod >= 12,000), always waking at Dawn (24,000).
    // - Indoors (!hasSkyLight): always safe; linear Rest update relative to 8h baseline.
    // - Outdoors (hasSkyLight) overlapping night [13,000..23,000]: fatal attack in sleep (no nightmare mob).
    @Inject(method = "tick", at = @At("HEAD"))
    private void hsb$handleCappedBedSleep(CallbackInfo ci) {
        if (!this.isRemote && this.difficulty != 3) {
            this.difficulty = 3;
        }
        if (!this.canSkipNight()) {
            return;
        }

        long currentTime = this.properties.getTime();
        long tod = Math.floorMod(currentTime, 24000L);
        long plannedTicks = 24000L - tod;

        boolean overlapsNight = (tod >= 13000L && tod < 23000L)
                || (tod < 13000L && tod + plannedTicks >= 13000L);

        boolean anyOutdoorsFatal = false;
        for (Object obj : this.players) {
            if (obj instanceof PlayerEntity p && p.isSleeping()) {
                int bx = MathHelper.floor(p.x);
                int by = MathHelper.floor(p.y);
                int bz = MathHelper.floor(p.z);
                if (this.hasSkyLight(bx, by + 1, bz) && overlapsNight) {
                    anyOutdoorsFatal = true;
                    break;
                }
            }
        }

        long actualTicks = plannedTicks;
        if (anyOutdoorsFatal) {
            if (tod >= 13000L && tod < 23000L) {
                actualTicks = 0L;
            } else if (tod < 13000L && tod + plannedTicks >= 13000L) {
                actualTicks = 13000L - tod;
            }
        }

        if (actualTicks > 0L) {
            this.properties.setTime(currentTime + actualTicks);
        }

        int totalSleepers = 0;
        int bedSleeperCount = 0;
        boolean allSleepersInBeds = true;
        for (Object obj : this.players) {
            if (obj instanceof PlayerEntity p && p.isSleeping() && p instanceof SurvivalStatsAccess stats) {
                totalSleepers++;
                if (stats.hsb$isSleepingOnGround()) {
                    allSleepersInBeds = false;
                } else {
                    bedSleeperCount++;
                }
            }
        }

        // Notify sleeping players BEFORE waking so survival bars, Bed checkpoints, or fatal sleep attacks apply cleanly
        boolean anySleeperDied = false;
        for (Object obj : this.players) {
            if (obj instanceof PlayerEntity p && p.isSleeping() && p instanceof SurvivalStatsAccess stats) {
                boolean pOutdoors = this.hasSkyLight(MathHelper.floor(p.x), MathHelper.floor(p.y) + 1, MathHelper.floor(p.z));
                stats.hsb$onBedSleepFinished(actualTicks, pOutdoors && overlapsNight);
                if (stats.hsb$isPermadead() || p.health <= 0) {
                    anySleeperDied = true;
                }
            }
        }

        // Wake players and clear allPlayersSleeping so vanilla's dawn jump & indoor nightmare logic do not run
        this.afterSkipNight();

        // Push fresh post-sleep state to all clients
        for (Object obj : this.players) {
            if (obj instanceof PlayerEntity p) {
                HardcoreNetworking.sendSyncToClient(p);
            }
        }

        // Dedicated Server shared world checkpoint: ONLY update when every online player slept in a Bed and survived
        if (!this.isRemote && ServerWorldCheckpointBridge.handler != null && totalSleepers > 0 && !anySleeperDied) {
            if (allSleepersInBeds) {
                ServerWorldCheckpointBridge.handler.requestSharedBedCheckpoint(this.properties.getTime(), bedSleeperCount);
            } else {
                ServerWorldCheckpointBridge.handler.broadcastChat(
                        "\u00a7e[HSB] World checkpoint NOT saved - everyone must sleep in a bed on the same night."
                );
            }
        }
    }
}
