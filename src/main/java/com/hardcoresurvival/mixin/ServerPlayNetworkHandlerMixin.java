package com.hardcoresurvival.mixin;

import com.hardcoresurvival.ServerNetworkHooks;
import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.play.PlayerRespawnPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Server-only mixin for ServerPlayNetworkHandler.
 * Blocks vanilla respawn bypass packets while permadead (multiplayer rolls back the shared world instead).
 */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin implements ServerNetworkHooks {

    @Shadow
    private MinecraftServer server;

    @Shadow
    private ServerPlayerEntity player;

    @Override
    public PlayerEntity hsb$respawnAndRebind(int dimensionId) {
        if (this.server != null && this.server.playerManager != null && this.player != null) {
            this.player = this.server.playerManager.respawnPlayer(this.player, dimensionId);
        }
        return this.player;
    }

    @Inject(method = "onPlayerRespawn", at = @At("HEAD"), cancellable = true)
    private void hsb$blockVanillaRespawnBypass(PlayerRespawnPacket packet, CallbackInfo ci) {
        if (this.player instanceof SurvivalStatsAccess stats && (stats.hsb$isPermadead() || this.player.health <= 0)) {
            // Block vanilla respawn while dead — HSB rolls back the shared world checkpoint instead
            ci.cancel();
        }
    }
}
