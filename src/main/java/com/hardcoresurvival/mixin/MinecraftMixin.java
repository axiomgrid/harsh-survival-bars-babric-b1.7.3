package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreNetworking;
import com.hardcoresurvival.SurvivalStatsAccess;
import com.hardcoresurvival.gui.ClientHolder;
import com.hardcoresurvival.gui.SaveFilesScreen;
import com.hardcoresurvival.gui.SaveSlotManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Shadow
    public World world;

    @Shadow
    public ClientPlayerEntity player;

    @Shadow
    public GameOptions options;

    @Shadow
    public Screen currentScreen;

    @Shadow
    public abstract void setScreen(Screen screen);

    @Shadow
    public abstract boolean isWorldRemote();

    @Unique
    private World hsb$checkedInitialSaveWorld = null;

    // Keep render distance locked to Tiny (3), difficulty locked to Hard (3),
    // automatically create the initial spawn save on first spawn,
    // automatically overwrite the single save checkpoint right after waking from a Bed sleep,
    // and ensure permadeath immediately opens DeathScreen even if another GUI is open
    @Inject(method = "tick", at = @At("HEAD"))
    private void hsb$lockTinyAndHard(CallbackInfo ci) {
        ClientHolder.minecraft = (Minecraft) (Object) this;
        if (this.options != null) {
            if (this.options.viewDistance != 3) {
                this.options.viewDistance = 3;
            }
            if (this.options.difficulty != 3) {
                this.options.difficulty = 3;
            }
            if (this.options.debugHud) {
                this.options.debugHud = false;
            }
        }
        if (this.world == null) {
            this.hsb$checkedInitialSaveWorld = null;
        }
        if (this.player instanceof SurvivalStatsAccess stats) {
            if (!stats.hsb$isGhostMode() && (stats.hsb$isPermadead() || this.player.health <= 0)) {
                this.player.health = 0;
                if (!(this.currentScreen instanceof DeathScreen) && !(this.currentScreen instanceof SaveFilesScreen)) {
                    this.setScreen(new DeathScreen());
                }
            } else if (this.world != null
                    && !this.isWorldRemote()
                    && !this.player.isSleeping()
                    && !stats.hsb$isGhostMode()
                    && !stats.hsb$isPermadead()
                    && this.player.health > 0) {
                // Auto-create initial spawn save the first time a new world is entered
                if (this.hsb$checkedInitialSaveWorld != this.world) {
                    this.hsb$checkedInitialSaveWorld = this.world;
                    File worldDir = SaveSlotManager.resolveWorldDir(this.world);
                    if (worldDir != null && SaveSlotManager.getSleepSave(worldDir) == null) {
                        String err = SaveSlotManager.saveSleepCheckpoint((Minecraft) (Object) this, "Initial Spawn");
                        if (err == null) {
                            this.player.sendMessage("\u00a7a[Survival] Initial spawn checkpoint saved (reloadable upon death).");
                        } else {
                            this.player.sendMessage("\u00a7c[Survival] Initial checkpoint failed: " + err);
                        }
                    }
                }

                // Overwrite checkpoint after a surviving Bed sleep
                String sleepType = stats.hsb$consumePendingSleepSave();
                if (sleepType != null) {
                    String err = SaveSlotManager.saveSleepCheckpoint((Minecraft) (Object) this, sleepType);
                    if (err == null) {
                        this.player.sendMessage("\u00a7a[Survival] Bed save checkpoint updated.");
                    } else {
                        this.player.sendMessage("\u00a7c[Survival] Save checkpoint failed: " + err);
                    }
                }
            }
        }
    }

    // Also suppress F3 debug HUD at tick TAIL so pressing F3 never flashes the debug overlay or lagometer
    @Inject(method = "tick", at = @At("TAIL"))
    private void hsb$disableF3DebugAfterTick(CallbackInfo ci) {
        if (this.options != null && this.options.debugHud) {
            this.options.debugHud = false;
        }
    }

    // Prevent block breaking and block placing while in Spectator Ghost Mode
    @Inject(method = "handleMouseClick", at = @At("HEAD"), cancellable = true)
    private void hsb$handleMouseActions(int button, CallbackInfo ci) {
        if (this.player instanceof SurvivalStatsAccess stats) {
            if (stats.hsb$isGhostMode() || stats.hsb$isPermadead()) {
                ci.cancel();
                return;
            }
            // Button 1 = Right Click -> allow drinking directly from a water source block,
            // or empty-hand Sneak + Right-Click on solid ground to sleep on the ground
            if (button == 1) {
                if (this.isWorldRemote()) {
                    if (this.player.isSneaking() && this.player.inventory.getSelectedItem() == null) {
                        if (stats.hsb$tryDrinkWaterSourceBlock()) {
                            HardcoreNetworking.sendDrinkSourceRequest();
                            ci.cancel();
                        } else if (stats.hsb$trySleepOnGroundBlock()) {
                            HardcoreNetworking.sendGroundSleepRequest();
                            ci.cancel();
                        }
                    }
                } else if (stats.hsb$tryDrinkWaterSourceBlock() || stats.hsb$trySleepOnGroundBlock()) {
                    ci.cancel();
                }
            }
        }
    }

    @Inject(method = "handleMouseDown", at = @At("HEAD"), cancellable = true)
    private void hsb$handleMouseDown(int button, boolean holdingAttack, CallbackInfo ci) {
        if (this.player instanceof SurvivalStatsAccess stats) {
            if (stats.hsb$isGhostMode() || stats.hsb$isPermadead()) {
                ci.cancel();
            }
        }
    }
}
