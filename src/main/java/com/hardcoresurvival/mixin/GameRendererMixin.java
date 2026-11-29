package com.hardcoresurvival.mixin;

import com.hardcoresurvival.client.TemperatureFieldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Shadow
    private Minecraft client;

    @Inject(
            method = "renderFrame",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/GameRenderer;renderSnow(F)V",
                    shift = At.Shift.AFTER
            )
    )
    private void hsb$renderTemperatureFieldDebug(float tickDelta, long renderTime, CallbackInfo ci) {
        TemperatureFieldRenderer.render(this.client, tickDelta);
    }
}
