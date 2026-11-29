package com.hardcoresurvival.mixin;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.Option;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {

    @Inject(method = "init", at = @At("TAIL"))
    private void hsb$disableDifficultyButton(CallbackInfo ci) {
        int diffId = Option.DIFFICULTY.getId();
        for (Object obj : this.buttons) {
            if (obj instanceof ButtonWidget btn && btn.id == diffId) {
                btn.active = false;
                btn.text = "Difficulty: Hard";
                break;
            }
        }
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
    private void hsb$blockDifficultyClick(ButtonWidget button, CallbackInfo ci) {
        if (button.id == Option.DIFFICULTY.getId()) {
            ci.cancel();
        }
    }
}
