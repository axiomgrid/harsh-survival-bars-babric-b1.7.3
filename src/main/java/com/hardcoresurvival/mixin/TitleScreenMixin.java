package com.hardcoresurvival.mixin;

import com.hardcoresurvival.gui.SurvivalGuideScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {

    @Unique
    private static final int HSB_GUIDE_BUTTON_ID = 7001;

    @Unique
    private static final int HSB_EXIT_BUTTON_ID = 7003;

    @SuppressWarnings("unchecked")
    @Inject(method = "init", at = @At("TAIL"))
    private void hsb$addTitleButtons(CallbackInfo ci) {
        // Bottom-left Survival Guide button
        this.buttons.add(new ButtonWidget(HSB_GUIDE_BUTTON_ID, 6, this.height - 26, 98, 20, "Survival Guide"));

        // Find the bottom of the main centered button stack (and check if vanilla Quit Game id=4 exists)
        boolean hasVanillaQuit = false;
        int lowestCenterY = this.height / 4 + 132;
        for (Object obj : this.buttons) {
            if (obj instanceof ButtonWidget btn) {
                if (btn.id == 4) {
                    hasVanillaQuit = true;
                    btn.text = "Exit Game";
                } else if (btn.id != HSB_GUIDE_BUTTON_ID && btn.y > lowestCenterY) {
                    lowestCenterY = btn.y;
                }
            }
        }

        // If vanilla hid Quit Game (e.g. legacy/applet launch mode), add a full-width Exit Game button cleanly below Options
        if (!hasVanillaQuit) {
            int exitY = Math.min(lowestCenterY + 24, this.height - 32);
            this.buttons.add(new ButtonWidget(HSB_EXIT_BUTTON_ID, this.width / 2 - 100, exitY, 200, 20, "Exit Game"));
        }
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
    private void hsb$onTitleButtonClicked(ButtonWidget button, CallbackInfo ci) {
        if (button.id == HSB_GUIDE_BUTTON_ID) {
            this.minecraft.setScreen(new SurvivalGuideScreen(this));
            ci.cancel();
        } else if (button.id == HSB_EXIT_BUTTON_ID) {
            if (this.minecraft != null) {
                this.minecraft.scheduleStop();
            }
            ci.cancel();
        }
    }
}
