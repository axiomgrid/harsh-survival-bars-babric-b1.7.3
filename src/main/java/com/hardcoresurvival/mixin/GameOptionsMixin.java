package com.hardcoresurvival.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.Option;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;

@Mixin(GameOptions.class)
public abstract class GameOptionsMixin {

    // Beta 1.7.3 viewDistance: 0 = Far, 1 = Normal, 2 = Short, 3 = Tiny
    @Unique
    private static final int HSB_TINY_RENDER_DISTANCE = 3;

    // Beta 1.7.3 difficulty: 0 = Peaceful, 1 = Easy, 2 = Normal, 3 = Hard
    @Unique
    private static final int HSB_HARD_DIFFICULTY = 3;

    @Shadow
    public int viewDistance;

    @Shadow
    public int difficulty;

    @Shadow
    public boolean debugHud;

    @Inject(method = "<init>(Lnet/minecraft/client/Minecraft;Ljava/io/File;)V", at = @At("TAIL"))
    private void hsb$lockOnInit(Minecraft minecraft, File file, CallbackInfo ci) {
        this.viewDistance = HSB_TINY_RENDER_DISTANCE;
        this.difficulty = HSB_HARD_DIFFICULTY;
        this.debugHud = false;
    }

    @Inject(method = "<init>()V", at = @At("TAIL"))
    private void hsb$lockOnDefaultInit(CallbackInfo ci) {
        this.viewDistance = HSB_TINY_RENDER_DISTANCE;
        this.difficulty = HSB_HARD_DIFFICULTY;
        this.debugHud = false;
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void hsb$lockOnLoad(CallbackInfo ci) {
        this.viewDistance = HSB_TINY_RENDER_DISTANCE;
        this.difficulty = HSB_HARD_DIFFICULTY;
        this.debugHud = false;
    }

    @Inject(method = "setInt", at = @At("TAIL"))
    private void hsb$lockOnSetInt(Option option, int value, CallbackInfo ci) {
        this.viewDistance = HSB_TINY_RENDER_DISTANCE;
        this.difficulty = HSB_HARD_DIFFICULTY;
        this.debugHud = false;
    }

    @Inject(method = "save", at = @At("HEAD"))
    private void hsb$lockOnSave(CallbackInfo ci) {
        this.viewDistance = HSB_TINY_RENDER_DISTANCE;
        this.difficulty = HSB_HARD_DIFFICULTY;
        this.debugHud = false;
    }
}
