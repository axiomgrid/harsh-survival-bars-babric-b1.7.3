package com.hardcoresurvival.mixin;

import com.hardcoresurvival.ServerWorldCheckpointBridge;
import com.hardcoresurvival.WorldSnapshotIO;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.entity.EntityTracker;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.chunk.storage.RegionIo;
import net.minecraft.world.storage.WorldStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Server-only mixin managing the single shared co-op World Checkpoint:
 * - Auto-saves Initial Spawn checkpoint on first server world startup.
 * - Overwrites the single World Checkpoint ONLY when every online player sleeps in a Bed on the same night.
 * - If ANY single player dies, broadcasts a 3-second warning, disconnects clients cleanly,
 *   restores the entire world folder from the checkpoint, and hot-reloads the server worlds live.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin implements ServerWorldCheckpointBridge.Handler {

    @Shadow
    public static Logger LOGGER;

    @Shadow
    public ServerWorld[] worlds;

    @Shadow
    public PlayerManager playerManager;

    @Shadow
    public EntityTracker[] entityTrackers;

    @Shadow
    private void saveWorlds() {}

    @Shadow
    private void loadWorld(WorldStorageSource storageSource, String worldName, long seed) {}

    @Unique
    private WorldStorageSource hsb$storageSource = null;

    @Unique
    private String hsb$worldName = null;

    @Unique
    private long hsb$worldSeed = 0L;

    @Unique
    private boolean hsb$isReloadingWorld = false;

    @Unique
    private boolean hsb$pendingCheckpointSave = false;

    @Unique
    private long hsb$pendingCheckpointWorldTime = 0L;

    @Unique
    private int hsb$pendingCheckpointPlayers = 0;

    @Unique
    private int hsb$rollbackCountdownTicks = -1;

    @Unique
    private String hsb$rollbackDeadPlayer = "";

    @Unique
    private String hsb$rollbackCause = "";

    @Inject(method = "loadWorld", at = @At("HEAD"))
    private void hsb$captureLoadWorldArgs(WorldStorageSource storageSource, String worldName, long seed, CallbackInfo ci) {
        this.hsb$storageSource = storageSource;
        this.hsb$worldName = worldName;
        this.hsb$worldSeed = seed;
        ServerWorldCheckpointBridge.handler = this;
    }

    @Inject(method = "loadWorld", at = @At("TAIL"))
    private void hsb$ensureInitialWorldCheckpoint(WorldStorageSource storageSource, String worldName, long seed, CallbackInfo ci) {
        if (this.hsb$isReloadingWorld || this.hsb$worldName == null) {
            return;
        }
        File worldDir = new File(".", this.hsb$worldName);
        if (worldDir.isDirectory() && !WorldSnapshotIO.hasCheckpoint(worldDir)) {
            hsb$performSharedWorldSave("Initial Spawn", 0L, 0);
        }
    }

    @Override
    public void requestSharedBedCheckpoint(long worldTime, int bedSleeperCount) {
        if (this.hsb$rollbackCountdownTicks >= 0) {
            return;
        }
        // Require EVERY online player across all dimensions (including anyone in the Nether) to have slept in a Bed
        int totalOnline = (this.playerManager != null && this.playerManager.players != null)
                ? this.playerManager.players.size()
                : bedSleeperCount;
        if (bedSleeperCount <= 0 || bedSleeperCount < totalOnline) {
            broadcastChat("\u00a7e[HSB] World checkpoint NOT saved - every online player must sleep in a bed on the same night ("
                    + bedSleeperCount + "/" + totalOnline + ").");
            return;
        }
        this.hsb$pendingCheckpointSave = true;
        this.hsb$pendingCheckpointWorldTime = worldTime;
        this.hsb$pendingCheckpointPlayers = bedSleeperCount;
    }

    @Override
    public void triggerDeathRollback(String playerName, String deathCause) {
        if (this.hsb$rollbackCountdownTicks >= 0 || this.hsb$isReloadingWorld) {
            return;
        }
        this.hsb$pendingCheckpointSave = false;
        this.hsb$rollbackDeadPlayer = (playerName != null && !playerName.isEmpty()) ? playerName : "A player";
        this.hsb$rollbackCause = (deathCause != null && !deathCause.isEmpty()) ? deathCause : "died";
        this.hsb$rollbackCountdownTicks = 60; // 3 seconds so everyone sees who died before rollback

        broadcastChat("\u00a7c[HSB] " + this.hsb$rollbackDeadPlayer + " died (" + this.hsb$rollbackCause + ")!");
        broadcastChat("\u00a7e[HSB] Rolling the entire world back to the last shared Bed checkpoint in 3 seconds...");
    }

    @Override
    public void broadcastChat(String message) {
        if (this.playerManager != null && message != null) {
            this.playerManager.sendToAll(new ChatMessagePacket(message));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void hsb$processCheckpointAndRollback(CallbackInfo ci) {
        if (this.hsb$isReloadingWorld) {
            return;
        }
        if (this.hsb$rollbackCountdownTicks > 0) {
            this.hsb$rollbackCountdownTicks--;
            return;
        }
        if (this.hsb$rollbackCountdownTicks == 0) {
            this.hsb$rollbackCountdownTicks = -1;
            hsb$executeWorldRollback();
            return;
        }
        if (this.hsb$pendingCheckpointSave) {
            this.hsb$pendingCheckpointSave = false;
            String source = (this.hsb$pendingCheckpointPlayers > 1)
                    ? ("All " + this.hsb$pendingCheckpointPlayers + " Beds")
                    : "Bed";
            boolean ok = hsb$performSharedWorldSave(source, this.hsb$pendingCheckpointWorldTime, this.hsb$pendingCheckpointPlayers);
            if (ok) {
                broadcastChat("\u00a7a[HSB] Shared World Checkpoint updated (everyone slept in a bed)!");
            } else {
                broadcastChat("\u00a7c[HSB] Failed to update Shared World Checkpoint (check server log).");
            }
        }
    }

    @Unique
    private boolean hsb$performSharedWorldSave(String sourceLabel, long worldTime, int playerCount) {
        if (this.hsb$worldName == null) {
            return false;
        }
        File worldDir = new File(".", this.hsb$worldName);
        if (!worldDir.isDirectory()) {
            return false;
        }
        try {
            if (this.playerManager != null) {
                this.playerManager.savePlayers();
            }
            this.saveWorlds();
            RegionIo.flush();

            long now = System.currentTimeMillis();
            long day = worldTime / 24000L;
            String dateStr = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(now));
            String label = "Day " + day + " (" + new SimpleDateFormat("HH:mm:ss").format(new Date(now)) + ") - " + sourceLabel;

            Properties meta = new Properties();
            meta.setProperty("label", label);
            meta.setProperty("tag", "");
            meta.setProperty("createdAt", dateStr);
            meta.setProperty("timestamp", Long.toString(now));
            meta.setProperty("day", Long.toString(day));
            meta.setProperty("players", Integer.toString(playerCount));

            WorldSnapshotIO.writeWorldSnapshot(worldDir, meta);
            if (LOGGER != null) {
                LOGGER.info("[HSB] Saved shared world checkpoint: " + label);
            }
            return true;
        } catch (Throwable t) {
            if (LOGGER != null) {
                LOGGER.warning("[HSB] Failed to save shared world checkpoint: " + t.getMessage());
            }
            return false;
        }
    }

    @Unique
    @SuppressWarnings("unchecked")
    private void hsb$executeWorldRollback() {
        if (this.hsb$worldName == null || this.hsb$storageSource == null) {
            return;
        }
        File worldDir = new File(".", this.hsb$worldName);
        File checkpointDir = WorldSnapshotIO.getCheckpointDir(worldDir);
        if (checkpointDir == null || !WorldSnapshotIO.hasCheckpoint(worldDir)) {
            broadcastChat("\u00a7c[HSB] No shared world checkpoint found to roll back to!");
            return;
        }

        this.hsb$isReloadingWorld = true;
        try {
            // 1. Cleanly disconnect all players so no client keeps stale chunks or triggers mid-reload writes
            String kickMsg = "HSB World Rollback: " + this.hsb$rollbackDeadPlayer
                    + " died (" + this.hsb$rollbackCause
                    + "). World restored to last shared Bed checkpoint - reconnect!";
            if (this.playerManager != null && this.playerManager.players != null) {
                List<Object> snapshot = new ArrayList<>(this.playerManager.players);
                for (Object obj : snapshot) {
                    if (obj instanceof ServerPlayerEntity sp && sp.networkHandler != null) {
                        sp.networkHandler.disconnect(kickMsg);
                    }
                }
            }

            // 2. Release all open region file handles on disk before replacing files
            RegionIo.flush();
            System.gc();

            // 3. Restore the entire world folder (Overworld, Nether, level.dat, and all players/*.dat)
            WorldSnapshotIO.restoreWorldSnapshot(worldDir, checkpointDir);

            // 4. Hot-reload server worlds and entity trackers cleanly without shutting down the server
            MinecraftServer self = (MinecraftServer) (Object) this;
            this.entityTrackers = new EntityTracker[] {
                    new EntityTracker(self, 0),
                    new EntityTracker(self, -1)
            };
            this.loadWorld(this.hsb$storageSource, this.hsb$worldName, this.hsb$worldSeed);

            if (LOGGER != null) {
                LOGGER.info("[HSB] Shared world rolled back after " + this.hsb$rollbackDeadPlayer
                        + "'s death (" + this.hsb$rollbackCause + "). Server ready for reconnect!");
            }
        } catch (Throwable t) {
            if (LOGGER != null) {
                LOGGER.severe("[HSB] World rollback failed: " + t.getMessage());
            }
        } finally {
            this.hsb$isReloadingWorld = false;
        }
    }
}
