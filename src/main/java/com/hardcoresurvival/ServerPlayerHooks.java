package com.hardcoresurvival;

import net.minecraft.entity.player.PlayerEntity;

/**
 * Side-safe bridge implemented ONLY by ServerPlayerEntityMixin on dedicated servers,
 * so common code can call server-only player networking methods without loading ServerPlayerEntity on the client.
 */
public interface ServerPlayerHooks {
    void hsb$syncServerHealthAndInventory();
    void hsb$teleportServerPlayer(double x, double y, double z, float yaw, float pitch);
    void hsb$broadcastGroundSleepStart(int bx, int by, int bz);
    PlayerEntity hsb$respawnServerEntity(int dimensionId);
}
