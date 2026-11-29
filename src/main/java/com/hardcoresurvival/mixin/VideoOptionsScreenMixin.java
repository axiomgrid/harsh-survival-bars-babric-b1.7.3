package com.hardcoresurvival.mixin;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.Option;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VideoOptionsScreen.class)
public abstract class VideoOptionsScreenMixin extends Screen {

    @Inject(method = "init", at = @At("TAIL"))
    private void hsb$disableRenderDistanceButton(CallbackInfo ci) {
        int renderDistId = Option.RENDER_DISTANCE.getId();
        for (Object obj : this.buttons) {
            if (obj instanceof ButtonWidget btn && btn.id == renderDistId) {
                btn.active = false;
                btn.text = "Render Distance: Tiny";
                break;
            }
        }
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
    private void hsb$blockRenderDistanceClick(ButtonWidget button, CallbackInfo ci) {
        if (button.id == Option.RENDER_DISTANCE.getId()) {
            ci.cancel();
        }
    }
}
