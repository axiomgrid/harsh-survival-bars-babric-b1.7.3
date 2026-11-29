package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreSurvivalMod;
import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BucketItem.class)
public abstract class BucketItemMixin {

    @Shadow
    private int fluidBlockId;

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void hsb$onUseBucket(ItemStack stack, World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
        if (user instanceof SurvivalStatsAccess stats) {
            if (stats.hsb$isGhostMode() || stats.hsb$isPermadead()) {
                cir.setReturnValue(stack);
                return;
            }
            // fluidBlockId == 8 (Flowing Water) or 9 (Still Water) -> Water Bucket
            // Normal right-click places water like vanilla; Sneak + Right-Click (when thirsty or overheating) drinks dirty water!
            boolean canDrink = stats.hsb$getHydration() < HardcoreSurvivalMod.MAX_HYDRATION
                    || stats.hsb$getTemperature() > HardcoreSurvivalMod.NEUTRAL_TEMPERATURE;
            if ((this.fluidBlockId == 8 || this.fluidBlockId == 9)
                    && user.isSneaking()
                    && canDrink) {
                stats.hsb$drinkDirtyWater();
                world.playSound(user, "random.splash", 0.45f, 1.15f);
                cir.setReturnValue(new ItemStack(Item.BUCKET));
                return;
            }

            // Empty Bucket (fluidBlockId == 0) in open rain fills into a vanilla Water Bucket
            // (as long as the player isn't aiming directly at a water or lava source block)
            if (this.fluidBlockId == 0 && world.isRaining()) {
                int px = MathHelper.floor(user.x);
                int py = MathHelper.floor(user.y);
                int pz = MathHelper.floor(user.z);
                if (world.hasSkyLight(px, py + 1, pz)) {
                    float pitch = user.pitch;
                    float yaw = user.yaw;
                    Vec3d start = Vec3d.createCached(user.x, user.y + 1.62 - (double) user.standingEyeHeight, user.z);
                    float cosYaw = MathHelper.cos(-yaw * 0.017453292F - (float) Math.PI);
                    float sinYaw = MathHelper.sin(-yaw * 0.017453292F - (float) Math.PI);
                    float cosPitch = -MathHelper.cos(-pitch * 0.017453292F);
                    float sinPitch = MathHelper.sin(-pitch * 0.017453292F);
                    Vec3d end = start.add((double) (sinYaw * cosPitch) * 4.5, (double) sinPitch * 4.5, (double) (cosYaw * cosPitch) * 4.5);
                    HitResult hit = world.raycast(start, end, true);
                    boolean aimingAtFluid = hit != null && hit.type == HitResultType.BLOCK
                            && (world.getMaterial(hit.blockX, hit.blockY, hit.blockZ) == Material.WATER
                                || world.getMaterial(hit.blockX, hit.blockY, hit.blockZ) == Material.LAVA);
                    if (!aimingAtFluid) {
                        world.playSound(user, "random.splash", 0.45f, 1.25f);
                        stats.hsb$recordRainCollected();
                        cir.setReturnValue(new ItemStack(Item.WATER_BUCKET));
                    }
                }
            }
        }
    }
}
