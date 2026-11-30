package com.hardcoresurvival.mixin;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.SquidEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Unique
    private boolean hsb$droppedRawMeat = false;

    // Prevent ANY form of health increase on players (healing items, sleeping, etc.)
    @Inject(method = "heal", at = @At("HEAD"), cancellable = true)
    private void hsb$blockPlayerHealing(int amount, CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntity) {
            ci.cancel();
        }
    }

    // Scale walking, strafing, air control, and swimming speed linearly across all 5 survival bars (44%..100%)
    @Redirect(
            method = "travel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;moveNonSolid(FFF)V")
    )
    private void hsb$scaleMovementSpeedByRest(LivingEntity self, float strafe, float forward, float speed) {
        if (self instanceof SurvivalStatsAccess stats && !stats.hsb$isGhostMode() && !stats.hsb$isPermadead()) {
            speed *= stats.hsb$getWalkSpeedMultiplier();
        }
        self.moveNonSolid(strafe, forward, speed);
    }

    // Pigs always drop 1-2 Raw Meat (renamed from Raw Porkchop) instead of vanilla 0-2 porkchop
    @Inject(method = "dropItems", at = @At("HEAD"), cancellable = true)
    private void hsb$pigAlwaysDropsRawMeat(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof PigEntity && self.world != null && !self.world.isRemote) {
            int count = 1 + self.world.random.nextInt(2);
            for (int i = 0; i < count; i++) {
                self.dropItem(Item.RAW_PORKCHOP.id, 1);
            }
            ci.cancel();
        }
    }

    // Sheep, Cows, Chickens, and Squid also drop Raw Meat (alongside their normal Wool/Leather/Feather/Ink drops)
    @Inject(method = "onKilledBy", at = @At("TAIL"))
    private void hsb$passiveMobsDropRawMeat(Entity killer, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (this.hsb$droppedRawMeat || self.world == null || self.world.isRemote) {
            return;
        }
        int meatCount = 0;
        if (self instanceof CowEntity || self instanceof SheepEntity) {
            meatCount = 1 + self.world.random.nextInt(2);
        } else if (self instanceof ChickenEntity || self instanceof SquidEntity) {
            meatCount = 1;
        }
        if (meatCount > 0) {
            this.hsb$droppedRawMeat = true;
            for (int i = 0; i < meatCount; i++) {
                self.dropItem(Item.RAW_PORKCHOP.id, 1);
            }
        }
    }
}
