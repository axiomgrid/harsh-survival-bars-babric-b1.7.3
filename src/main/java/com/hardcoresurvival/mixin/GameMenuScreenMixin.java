package com.hardcoresurvival.mixin;

import com.hardcoresurvival.SurvivalStatsAccess;
import com.hardcoresurvival.gui.SaveFilesScreen;
import com.hardcoresurvival.gui.SurvivalGuideScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {

    @Unique
    private static final int HSB_GUIDE_BUTTON_ID = 7001;

    @Unique
    private static final int HSB_CHECKPOINT_BUTTON_ID = 7002;

    @SuppressWarnings("unchecked")
    @Inject(method = "init", at = @At("TAIL"))
    private void hsb$addSurvivalGuideButton(CallbackInfo ci) {
        // Place "Survival Guide" (and "Respawn Save" ONLY when in Spectator Ghost Mode / permadead)
        // directly above "Save and quit to title" (id 1).
        int rowY = this.height / 4 + 104;
        for (Object obj : this.buttons) {
            if (obj instanceof ButtonWidget btn && btn.id == 1) {
                rowY = btn.y;
                btn.y += 24;
                break;
            }
        }
        boolean isGhostOrDead = this.minecraft != null
                && !this.minecraft.isWorldRemote()
                && this.minecraft.player instanceof SurvivalStatsAccess stats
                && (stats.hsb$isGhostMode() || stats.hsb$isPermadead());

        if (isGhostOrDead) {
            this.buttons.add(new ButtonWidget(HSB_GUIDE_BUTTON_ID, this.width / 2 - 100, rowY, 98, 20, "Survival Guide"));
            ButtonWidget respawnBtn = new ButtonWidget(HSB_CHECKPOINT_BUTTON_ID, this.width / 2 + 2, rowY, 98, 20, "\u00a7aRespawn Save");
            this.buttons.add(respawnBtn);
        } else {
            this.buttons.add(new ButtonWidget(HSB_GUIDE_BUTTON_ID, this.width / 2 - 100, rowY, 200, 20, "Survival Guide"));
        }
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
    private void hsb$onCustomMenuButtonClicked(ButtonWidget button, CallbackInfo ci) {
        if (button.id == HSB_GUIDE_BUTTON_ID) {
            this.minecraft.setScreen(new SurvivalGuideScreen(this));
            ci.cancel();
        } else if (button.id == HSB_CHECKPOINT_BUTTON_ID) {
            this.minecraft.setScreen(new SaveFilesScreen(this));
            ci.cancel();
        }
    }
}
