package com.hardcoresurvival.mixin;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Server-only mixin preventing Spectator Ghost Mode / permadead players from breaking blocks,
 * placing blocks, or interacting with world blocks/items on a dedicated server.
 */
@Mixin(ServerPlayerInteractionManager.class)
public abstract class ServerPlayerInteractionManagerMixin {

    @Shadow
    public PlayerEntity player;

    @Unique
    private boolean hsb$isBlocked() {
        return this.player instanceof SurvivalStatsAccess stats
                && (stats.hsb$isGhostMode() || stats.hsb$isPermadead());
    }

    @Inject(method = "onBlockBreakingAction", at = @At("HEAD"), cancellable = true)
    private void hsb$blockStartBreak(int x, int y, int z, int side, CallbackInfo ci) {
        if (hsb$isBlocked()) ci.cancel();
    }

    @Inject(method = "finishMining", at = @At("HEAD"), cancellable = true)
    private void hsb$blockFinishBreak(int x, int y, int z, CallbackInfo ci) {
        if (hsb$isBlocked()) ci.cancel();
    }

    @Inject(method = "tryBreakBlock", at = @At("HEAD"), cancellable = true)
    private void hsb$blockBreak(int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (hsb$isBlocked()) cir.setReturnValue(false);
    }

    @Inject(method = "interactItem", at = @At("HEAD"), cancellable = true)
    private void hsb$blockInteractItem(PlayerEntity p, World world, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (hsb$isBlocked()) cir.setReturnValue(false);
    }

    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void hsb$blockInteractBlock(PlayerEntity p, World world, ItemStack stack, int x, int y, int z, int side, CallbackInfoReturnable<Boolean> cir) {
        if (hsb$isBlocked()) cir.setReturnValue(false);
    }
}
