package com.hardcoresurvival;

import net.minecraft.entity.player.PlayerEntity;

/**
 * Side-safe bridge implemented ONLY by ServerPlayNetworkHandlerMixin on dedicated servers.
 */
public interface ServerNetworkHooks {
    PlayerEntity hsb$respawnAndRebind(int dimensionId);
}
