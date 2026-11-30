package com.hardcoresurvival.mixin;

import com.hardcoresurvival.SurvivalStatsAccess;
import com.hardcoresurvival.gui.SaveFilesScreen;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin extends Screen {

    @Unique
    private static final int HSB_LOAD_SAVE_BUTTON_ID = 7002;

    @Unique
    private int hsb$computeBoxTop() {
        int maxTop = Math.max(82, this.height - 122);
        return Math.min(Math.max(110, this.height / 4 + 28), maxTop);
    }

    @Unique
    private String hsb$fitText(String text, int maxWidth) {
        if (this.textRenderer.getWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int limit = maxWidth - this.textRenderer.getWidth(ellipsis);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\u00a7' && i + 1 < text.length()) {
                sb.append(ch).append(text.charAt(++i));
                continue;
            }
            if (this.textRenderer.getWidth(sb.toString() + ch) > limit) {
                break;
            }
            sb.append(ch);
        }
        return sb.append(ellipsis).toString();
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "init", at = @At("TAIL"))
    private void hsb$replaceRespawnWithSpectator(CallbackInfo ci) {
        // In Beta 1.7.3 DeathScreen: button id 1 = "Respawn", button id 2 = "Title menu"
        // Place "Spectator Ghost" (id 1) and "Load Save..." (id 7002) side-by-side above "Title menu"
        boolean remote = this.minecraft != null && this.minecraft.isWorldRemote();
        int boxBottom = hsb$computeBoxTop() + 68;
        int actionRowY = Math.min(Math.max(boxBottom + 6, this.height / 4 + 104), this.height - 48);
        int titleRowY = actionRowY + 24;
        int replaceIdx = -1;
        for (int i = 0; i < this.buttons.size(); i++) {
            Object obj = this.buttons.get(i);
            if (obj instanceof ButtonWidget btn) {
                if (btn.id == 1) {
                    replaceIdx = i;
                } else if (btn.id == 2) {
                    btn.y = titleRowY;
                }
            }
        }
        ButtonWidget ghostBtn = new ButtonWidget(1, this.width / 2 - 100, actionRowY, 98, 20, "Spectator Ghost");
        ghostBtn.active = !remote;
        if (replaceIdx >= 0) {
            this.buttons.set(replaceIdx, ghostBtn);
        } else {
            this.buttons.add(ghostBtn);
        }
        ButtonWidget loadSaveBtn = new ButtonWidget(HSB_LOAD_SAVE_BUTTON_ID, this.width / 2 + 2, actionRowY, 98, 20, "Load Save...");
        loadSaveBtn.active = !remote;
        this.buttons.add(loadSaveBtn);
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
    private void hsb$onDeathButtonClicked(ButtonWidget button, CallbackInfo ci) {
        if (button.id == 1) {
            if (this.minecraft != null && !this.minecraft.isWorldRemote()
                    && this.minecraft.player instanceof SurvivalStatsAccess stats) {
                stats.hsb$setPermadead(true);
                stats.hsb$setGhostMode(true);
                this.minecraft.setScreen(null);
            }
            ci.cancel();
        } else if (button.id == HSB_LOAD_SAVE_BUTTON_ID) {
            if (this.minecraft != null && !this.minecraft.isWorldRemote()) {
                this.minecraft.setScreen(new SaveFilesScreen(this));
            }
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void hsb$renderDeathMemorial(int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (this.minecraft != null && this.minecraft.player instanceof SurvivalStatsAccess stats) {
            String cause = stats.hsb$getDeathCause();
            if (cause == null || cause.isEmpty()) {
                cause = "Slain in hardcore mode";
            }
            long days = stats.hsb$getDaysSurvived();
            String dayLabel = (days == 1L) ? "1 Minecraft day" : (days + " Minecraft days");

            String causeLine = "\u00a7cCause: \u00a7f" + cause;
            String survivedLine = "\u00a7eSurvived: \u00a7f" + dayLabel + "  \u00a77|  \u00a7fMobs Slain: " + stats.hsb$getMobsSlain();
            String foodWaterLine = "\u00a76Meals: \u00a7f" + stats.hsb$getMealsEaten()
                    + "  \u00a77|  \u00a7bClean/Dirty Water: \u00a7f" + stats.hsb$getCleanWaterDrunk() + "/" + stats.hsb$getDirtyWaterDrunk();
            String hazardsLine = "\u00a7dDawn Harm: \u00a7f" + stats.hsb$getExhaustionCollapses()
                    + "  \u00a77|  \u00a7cOutdoor: \u00a7f" + stats.hsb$getNightmaresEndured()
                    + "  \u00a77|  \u00a7aRain: \u00a7f" + stats.hsb$getRainCollected();
            String footerLine = this.minecraft.isWorldRemote()
                    ? "\u00a7eMP: Rolling world back to shared Bed checkpoint..."
                    : "\u00a77Memorial saved to hardcore_memorial.txt";

            int maxLineW = Math.max(
                    Math.max(this.textRenderer.getWidth(causeLine), this.textRenderer.getWidth(survivedLine)),
                    Math.max(
                            Math.max(this.textRenderer.getWidth(foodWaterLine), this.textRenderer.getWidth(hazardsLine)),
                            this.textRenderer.getWidth(footerLine)
                    )
            );

            int centerX = this.width / 2;
            int boxTop = hsb$computeBoxTop();
            int boxW = Math.min(this.width - 12, Math.max(256, maxLineW + 24));
            int innerW = boxW - 16;
            int boxLeft = centerX - boxW / 2;
            int boxRight = centerX + boxW / 2;
            int boxBottom = boxTop + 68;

            // Subtle dark memorial card sized dynamically to fit all 5 lines with padding
            this.fill(boxLeft - 1, boxTop - 1, boxRight + 1, boxBottom + 1, 0xAA6B2121);
            this.fill(boxLeft, boxTop, boxRight, boxBottom, 0xB80E1015);

            int y = boxTop + 6;
            this.drawCenteredTextWithShadow(this.textRenderer, hsb$fitText(causeLine, innerW), centerX, y, 0xFFFFFF);
            y += 11;
            this.drawCenteredTextWithShadow(this.textRenderer, hsb$fitText(survivedLine, innerW), centerX, y, 0xFFFFFF);
            y += 11;
            this.drawCenteredTextWithShadow(this.textRenderer, hsb$fitText(foodWaterLine, innerW), centerX, y, 0xFFFFFF);
            y += 11;
            this.drawCenteredTextWithShadow(this.textRenderer, hsb$fitText(hazardsLine, innerW), centerX, y, 0xFFFFFF);
            y += 12;
            this.drawCenteredTextWithShadow(this.textRenderer, hsb$fitText(footerLine, innerW), centerX, y, 0xAAAAAA);
        }
    }
}
