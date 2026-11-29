package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreSurvivalMod;
import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class BowlItemMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void hsb$onUseEmptyBowl(ItemStack stack, World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
        Item self = (Item) (Object) this;
        if (self != Item.BOWL) {
            return;
        }
        if (user instanceof SurvivalStatsAccess stats && (stats.hsb$isGhostMode() || stats.hsb$isPermadead())) {
            cir.setReturnValue(stack);
            return;
        }

        float pitch = user.pitch;
        float yaw = user.yaw;
        Vec3d start = Vec3d.createCached(user.x, user.y + 1.62 - (double) user.standingEyeHeight, user.z);
        float cosYaw = MathHelper.cos(-yaw * 0.017453292F - (float) Math.PI);
        float sinYaw = MathHelper.sin(-yaw * 0.017453292F - (float) Math.PI);
        float cosPitch = -MathHelper.cos(-pitch * 0.017453292F);
        float sinPitch = MathHelper.sin(-pitch * 0.017453292F);
        Vec3d end = start.add((double) (sinYaw * cosPitch) * 4.5, (double) sinPitch * 4.5, (double) (cosYaw * cosPitch) * 4.5);

        HitResult hit = world.raycast(start, end, true);
        if (hit != null && hit.type == HitResultType.BLOCK) {
            int bx = hit.blockX;
            int by = hit.blockY;
            int bz = hit.blockZ;
            if (world.getMaterial(bx, by, bz) == Material.WATER && world.getBlockMeta(bx, by, bz) == 0) {
                world.playSound(user, "random.splash", 0.4f, 1.2f);
                if (stack.count <= 1) {
                    cir.setReturnValue(new ItemStack(HardcoreSurvivalMod.WATER_BOWL));
                } else {
                    stack.count--;
                    if (!user.inventory.addStack(new ItemStack(HardcoreSurvivalMod.WATER_BOWL))) {
                        user.dropItem(new ItemStack(HardcoreSurvivalMod.WATER_BOWL), false);
                    }
                    cir.setReturnValue(stack);
                }
                return;
            }
        }

        // Catching rain in an empty Bowl when standing outdoors in the rain -> Dirty Water Bowl
        int px = MathHelper.floor(user.x);
        int py = MathHelper.floor(user.y);
        int pz = MathHelper.floor(user.z);
        if (world.isRaining() && world.hasSkyLight(px, py + 1, pz)) {
            world.playSound(user, "random.splash", 0.4f, 1.3f);
            if (user instanceof SurvivalStatsAccess stats) {
                stats.hsb$recordRainCollected();
            }
            if (stack.count <= 1) {
                cir.setReturnValue(new ItemStack(HardcoreSurvivalMod.WATER_BOWL));
            } else {
                stack.count--;
                if (!user.inventory.addStack(new ItemStack(HardcoreSurvivalMod.WATER_BOWL))) {
                    user.dropItem(new ItemStack(HardcoreSurvivalMod.WATER_BOWL), false);
                }
                cir.setReturnValue(stack);
            }
        }
    }
}
