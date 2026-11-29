package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreNetworking;
import com.hardcoresurvival.ServerNetworkHooks;
import com.hardcoresurvival.ServerPlayerHooks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.s2c.play.PlayerSleepUpdateS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Server-only mixin for ServerPlayerEntity.
 * Provides clean health/inventory sync, teleportation, ground-sleep packet broadcast,
 * and clears death-drop items cleanly prior to shared world rollback.
 */
@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin extends PlayerEntity implements ServerPlayerHooks {

    @Shadow
    public ServerPlayNetworkHandler networkHandler;

    @Shadow
    public MinecraftServer server;

    @Shadow
    public abstract void markHealthDirty();

    public ServerPlayerEntityMixin() {
        super(null);
    }

    @Override
    public void hsb$syncServerHealthAndInventory() {
        this.markHealthDirty();
        if (this.playerScreenHandler != null) {
            this.playerScreenHandler.sendContentUpdates();
        }
        HardcoreNetworking.sendSyncToClient(this);
    }

    @Override
    public void hsb$teleportServerPlayer(double x, double y, double z, float yaw, float pitch) {
        if (this.networkHandler != null) {
            this.networkHandler.teleport(x, y, z, yaw, pitch);
        } else {
            this.setPositionAndAngles(x, y, z, yaw, pitch);
        }
    }

    @Override
    public void hsb$broadcastGroundSleepStart(int bx, int by, int bz) {
        ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        PlayerSleepUpdateS2CPacket pkt = new PlayerSleepUpdateS2CPacket(self, 0, bx, by, bz);
        if (this.server != null) {
            this.server.getEntityTracker(this.dimensionId).sendToListeners(self, pkt);
        }
        if (this.networkHandler != null) {
            this.networkHandler.teleport(this.x, this.y, this.z, this.yaw, this.pitch);
            this.networkHandler.sendPacket(pkt);
        }
    }

    @Override
    public PlayerEntity hsb$respawnServerEntity(int dimensionId) {
        if (this.networkHandler instanceof ServerNetworkHooks hooks) {
            return hooks.hsb$respawnAndRebind(dimensionId);
        }
        return this;
    }

    // Prevent dropping death inventory on a dedicated server before the shared world rollback runs.
    @Redirect(
            method = "onKilledBy",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/player/PlayerInventory;dropInventory()V"
            )
    )
    private void hsb$preventMultiplayerDeathItemDupe(PlayerInventory inventory) {
        // Clear inventory cleanly instead of dropping dupable items
        for (int i = 0; i < inventory.main.length; i++) {
            inventory.main[i] = null;
        }
        for (int i = 0; i < inventory.armor.length; i++) {
            inventory.armor[i] = null;
        }
    }
}
