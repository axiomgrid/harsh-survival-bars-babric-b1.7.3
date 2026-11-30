package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreSurvivalMod;
import com.hardcoresurvival.SurvivalStatsAccess;
import com.hardcoresurvival.TemperatureField;
import com.hardcoresurvival.client.TemperatureFieldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.ScreenScaler;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;
import java.util.Random;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin extends DrawContext {

    @Shadow
    private Minecraft minecraft;

    @Shadow
    private int ticks;

    @Unique
    private final Random hsb$random = new Random();

    @Inject(method = "render", at = @At("TAIL"))
    private void hsb$renderSurvivalBars(float tickDelta, boolean screenOpen, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        if (!(this.minecraft.player instanceof SurvivalStatsAccess stats)) {
            return;
        }

        ScreenScaler scaler = new ScreenScaler(this.minecraft.options, this.minecraft.displayWidth, this.minecraft.displayHeight);
        int width = scaler.getScaledWidth();
        int height = scaler.getScaledHeight();

        if (stats.hsb$isGhostMode()) {
            String banner = "\u00a7e[SPECTATOR GHOST VIEW] \u00a7fPress ESC to Respawn at Checkpoint or Quit";
            int textW = this.minecraft.textRenderer.getWidth(banner);
            if (textW <= width - 12) {
                this.minecraft.textRenderer.drawWithShadow(banner, (width - textW) / 2, 10, 0xFFFFFF);
            } else {
                String line1 = "\u00a7e[SPECTATOR GHOST VIEW]";
                String line2 = "\u00a7fPress ESC to Respawn Save or Quit";
                int w1 = this.minecraft.textRenderer.getWidth(line1);
                int w2 = this.minecraft.textRenderer.getWidth(line2);
                this.minecraft.textRenderer.drawWithShadow(line1, (width - w1) / 2, 6, 0xFFFFFF);
                this.minecraft.textRenderer.drawWithShadow(line2, (width - w2) / 2, 17, 0xFFFFFF);
            }
            return;
        }

        int texId = this.minecraft.textureManager.getTextureId("/assets/hardcoresurvival/textures/gui/survival_icons.png");
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);

        // 1. LEFT SIDE (y = height - 32): Angry Hardcore Hearts pixel-for-pixel over vanilla hearts
        int health = this.minecraft.player.health;
        int leftEdge = width / 2 - 91;
        int heartBaseY = height - 32;
        this.hsb$random.setSeed(this.ticks * 312871L);
        for (int i = 0; i < 10; i++) {
            int heartX = leftEdge + i * 8;
            int heartY = heartBaseY;
            if (health <= 4) {
                heartY += this.hsb$random.nextInt(2);
            }
            this.drawTexture(heartX, heartY, 0, 18, 9, 9);

            int threshold = i * 2 + 1;
            if (health > threshold) {
                this.drawTexture(heartX, heartY, 9, 18, 9, 9);
            } else if (health == threshold) {
                this.drawTexture(heartX, heartY, 18, 18, 9, 9);
            }
        }

        // 2. LEFT SIDE ABOVE HEALTH (shifted up 10px underwater above Air Bubbles):
        //    - Water / Hydration (height - 42 - airOffset), below Temperature
        //    - Temperature (height - 52 - airOffset), above Water
        int airOffset = this.minecraft.player.isSubmergedInWater() ? 10 : 0;
        int hydrationBaseY = height - 42 - airOffset;
        int tempBaseY = height - 52 - airOffset;

        int hydration = (int) Math.ceil(stats.hsb$getHydration());
        this.hsb$random.setSeed(this.ticks * 312871L + 37L);
        for (int i = 0; i < 10; i++) {
            int iconX = leftEdge + i * 8;
            int iconY = hydrationBaseY + (hydration <= 4 ? this.hsb$random.nextInt(3) - 1 : 0);
            this.drawTexture(iconX, iconY, 0, 9, 9, 9);

            int threshold = i * 2 + 1;
            if (hydration > threshold) {
                this.drawTexture(iconX, iconY, 9, 9, 9, 9);
            } else if (hydration == threshold) {
                // Left-filled half droplet (u=27, v=9) for left-side left-to-right fill
                this.drawTexture(iconX, iconY, 27, 9, 9, 9);
            }
        }

        // Temperature Bar (10 thermometer icons, 20 points, starts at 10)
        // Display only shows 0 at exact hypothermia death (<= 0) and 20 at exact heatstroke death (>= 20).
        float rawTemp = stats.hsb$getTemperature();
        int temp;
        if (rawTemp <= 0.0f) {
            temp = 0;
        } else if (rawTemp >= 20.0f) {
            temp = 20;
        } else {
            temp = Math.max(1, Math.min(19, Math.round(rawTemp)));
        }
        // Two-tailed critical shake threshold is half of the one-tailed <= 4 threshold (<= 2 cold or >= 18 hot)
        boolean tempExtreme = (temp <= 2 || temp >= 18);
        int fullTempU = (temp <= 6) ? 27 : (temp >= 14 ? 45 : 9);
        int halfTempU = (temp <= 6) ? 36 : (temp >= 14 ? 54 : 18);

        this.hsb$random.setSeed(this.ticks * 312871L + 53L);
        for (int i = 0; i < 10; i++) {
            int iconX = leftEdge + i * 8;
            int iconY = tempBaseY + (tempExtreme ? this.hsb$random.nextInt(3) - 1 : 0);

            // Empty thermometer (u=0, v=27)
            this.drawTexture(iconX, iconY, 0, 27, 9, 9);

            int threshold = i * 2 + 1;
            if (temp > threshold) {
                this.drawTexture(iconX, iconY, fullTempU, 27, 9, 9);
            } else if (temp == threshold) {
                this.drawTexture(iconX, iconY, halfTempU, 27, 9, 9);
            }
        }

        // 2b. CENTER INDICATOR BETWEEN HEARTS AND DRUMSTICKS (width / 2 - 4, height - 32):
        // Grey circle (u=0) when comfortable, Fire (u=9) while overheating, Snowflake (u=18) when too cold
        double ambient = stats.hsb$getAmbientTemperature();
        int indicatorU;
        if (ambient > HardcoreSurvivalMod.TEMP_COMFORT_MAX) {
            indicatorU = 9;  // Fire (overheating)
        } else if (ambient < HardcoreSurvivalMod.TEMP_COMFORT_MIN) {
            indicatorU = 18; // Snowflake (too cold)
        } else {
            indicatorU = 0;  // Grey circle (comfortable)
        }
        int indicatorX = width / 2 - 4;
        int indicatorY = height - 32 + (tempExtreme ? this.hsb$random.nextInt(3) - 1 : 0);
        this.drawTexture(indicatorX, indicatorY, indicatorU, 45, 9, 9);

        // 3. RIGHT SIDE: Nutrition and Rest (the two speed-scaling / Dawn-penalty bars; shifted up 10px with armor)
        int nutrition = (int) Math.ceil(stats.hsb$getNutrition());
        int rest = (int) Math.ceil(stats.hsb$getRest());

        int armorOffset = this.minecraft.player.inventory.getTotalArmorDurability() > 0 ? 10 : 0;
        int rightEdge = width / 2 + 91;
        int nutritionBaseY = height - 32 - armorOffset;
        int restBaseY = height - 42 - armorOffset;

        this.hsb$random.setSeed(this.ticks * 312871L + 101L);

        // Nutrition Bar (10 drumsticks, loses left half first)
        for (int i = 0; i < 10; i++) {
            int iconX = rightEdge - i * 8 - 9;
            int iconY = nutritionBaseY + (nutrition <= 4 ? this.hsb$random.nextInt(3) - 1 : 0);
            this.drawTexture(iconX, iconY, 0, 0, 9, 9);

            int threshold = i * 2 + 1;
            if (nutrition > threshold) {
                this.drawTexture(iconX, iconY, 9, 0, 9, 9);
            } else if (nutrition == threshold) {
                this.drawTexture(iconX, iconY, 18, 0, 9, 9);
            }
        }

        // Rest Bar (10 sleep/moon icons above Nutrition, loses left half first; shakes when <= 4)
        for (int i = 0; i < 10; i++) {
            int iconX = rightEdge - i * 8 - 9;
            int iconY = restBaseY + (rest <= 4 ? this.hsb$random.nextInt(3) - 1 : 0);
            this.drawTexture(iconX, iconY, 0, 36, 9, 9);

            int threshold = i * 2 + 1;
            if (rest > threshold) {
                this.drawTexture(iconX, iconY, 9, 36, 9, 9);
            } else if (rest == threshold) {
                this.drawTexture(iconX, iconY, 18, 36, 9, 9);
            }
        }

        // 4. PRECISION CELSIUS THERMOMETER SCALE (only visible while holding the Thermometer item)
        ItemStack held = this.minecraft.player.inventory != null
                ? this.minecraft.player.inventory.getSelectedItem()
                : null;
        if (held != null && HardcoreSurvivalMod.THERMOMETER != null && held.getItem() == HardcoreSurvivalMod.THERMOMETER) {
            hsb$renderThermometerOverlay(width, stats);
        }

        // 5. DEBUG 3D TEMPERATURE FIELD GRADIENT LEGEND (only visible when Debug: 3D Temp Field is ON)
        if (TemperatureFieldRenderer.isEnabled()) {
            hsb$renderTempFieldDebugLegend(width);
        }

        // Restore vanilla icons texture binding
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        int vanillaIcons = this.minecraft.textureManager.getTextureId("/gui/icons.png");
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, vanillaIcons);
    }

    @Unique
    private void hsb$renderThermometerOverlay(int width, SurvivalStatsAccess stats) {
        double ambient = stats.hsb$getAmbientTemperature();
        double clampedAmbient = Math.max(0.0, Math.min(1.0, ambient));
        double airC = HardcoreSurvivalMod.ambientToCelsius(clampedAmbient);
        double bodyC = HardcoreSurvivalMod.bodyToCelsius(stats.hsb$getTemperature());

        int borderColor;
        String airColor;
        if (clampedAmbient < HardcoreSurvivalMod.TEMP_COMFORT_MIN) {
            borderColor = 0xFF38BDF8;
            airColor = "\u00a7b";
        } else if (clampedAmbient > HardcoreSurvivalMod.TEMP_COMFORT_MAX) {
            borderColor = 0xFFF97316;
            airColor = "\u00a7c";
        } else {
            borderColor = 0xFF64748B;
            airColor = "\u00a7a";
        }

        String bodyColor;
        if (bodyC <= 35.0) {
            bodyColor = "\u00a7b";
        } else if (bodyC >= 39.0) {
            bodyColor = "\u00a7c";
        } else {
            bodyColor = "\u00a7e";
        }

        // Row 1: Precise 0.1 C readout for Air & Body temperature
        String readout = String.format(
                Locale.US,
                "\u00a77Air: %s%.1f C  \u00a78|  \u00a77Body: %s%.1f C",
                airColor, airC, bodyColor, bodyC
        );
        int readoutW = this.minecraft.textRenderer.getWidth(readout);
        int panelW = Math.max(178, readoutW + 16);
        int panelH = 39;
        int left = (width - panelW) / 2;
        int top = 6;
        int right = left + panelW;
        int bottom = top + panelH;

        // Glass-styled instrument backing
        this.fill(left - 1, top - 1, right + 1, bottom + 1, borderColor);
        this.fill(left, top, right, bottom, 0xCC0D131C);

        this.minecraft.textRenderer.drawWithShadow(readout, left + (panelW - readoutW) / 2, top + 4, 0xFFFFFF);

        // Row 2: Precision graduated Celsius scale bar (-20 C .. 50 C)
        int barW = 150;
        int barX = left + (panelW - barW) / 2;
        int barY = top + 17;
        int barH = 6;

        int coldEndX = barX + (int) Math.round(HardcoreSurvivalMod.TEMP_COMFORT_MIN * barW);
        int safeEndX = barX + (int) Math.round(HardcoreSurvivalMod.TEMP_COMFORT_MAX * barW);

        this.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xFF334155);
        this.fill(barX, barY, coldEndX, barY + barH, 0xFF1D4ED8);      // Cold zone (-20..4.5 C)
        this.fill(coldEndX, barY, safeEndX, barY + barH, 0xFF15803D);  // Safe zone (4.5..29.0 C)
        this.fill(safeEndX, barY, barX + barW, barY + barH, 0xFFDC2626); // Hot zone (29.0..50 C)

        // Subtle glass highlight strip along top pixel of scale bar
        this.fill(barX, barY, barX + barW, barY + 1, 0x44FFFFFF);

        // 10 C graduation ticks (-20, -10, 0, 10, 20, 30, 40, 50)
        for (int i = 0; i <= 7; i++) {
            int tx = barX + (int) Math.round((i * barW) / 7.0);
            int tickTop = (i == 2) ? barY - 1 : barY + 2; // Slightly taller tick at 0 C
            this.fill(tx, tickTop, tx + 1, barY + barH + 1, 0xCCFFFFFF);
        }

        // Live redstone-mercury needle showing exact ambient temperature
        int needleX = barX + (int) Math.round(clampedAmbient * (barW - 1));
        this.fill(needleX - 1, barY - 2, needleX + 2, barY + barH + 2, 0xFFFFFFFF);
        this.fill(needleX, barY - 1, needleX + 1, barY + barH + 1, 0xFFEF4444);

        // Row 3: Celsius scale labels (-20C, 0C, 20C, 50C)
        int labelY = top + 27;
        int zeroTickX = barX + (int) Math.round((2 * barW) / 7.0);
        int twentyTickX = barX + (int) Math.round((4 * barW) / 7.0);
        String lblMin = "\u00a79-20C";
        String lblZero = "\u00a7b0C";
        String lblTwenty = "\u00a7a20C";
        String lblMax = "\u00a7c50C";

        this.minecraft.textRenderer.drawWithShadow(lblMin, barX - 2, labelY, 0xFFFFFF);
        this.minecraft.textRenderer.drawWithShadow(lblZero, zeroTickX - this.minecraft.textRenderer.getWidth(lblZero) / 2, labelY, 0xFFFFFF);
        this.minecraft.textRenderer.drawWithShadow(lblTwenty, twentyTickX - this.minecraft.textRenderer.getWidth(lblTwenty) / 2, labelY, 0xFFFFFF);
        this.minecraft.textRenderer.drawWithShadow(lblMax, barX + barW - this.minecraft.textRenderer.getWidth(lblMax) + 2, labelY, 0xFFFFFF);
    }

    @Unique
    private void hsb$renderTempFieldDebugLegend(int width) {
        int panelW = 104;
        int panelH = 34;
        int right = width - 6;
        int left = right - panelW;
        int top = 6;
        int bottom = top + panelH;

        this.fill(left - 1, top - 1, right + 1, bottom + 1, 0xFF475569);
        this.fill(left, top, right, bottom, 0xCC0D131C);

        String title = "\u00a7f3D Temp Field";
        int tw = this.minecraft.textRenderer.getWidth(title);
        this.minecraft.textRenderer.drawWithShadow(title, left + (panelW - tw) / 2, top + 3, 0xFFFFFF);

        int barX = left + 7;
        int barW = panelW - 14;
        int barY = top + 14;
        int barH = 6;
        this.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xFF334155);
        for (int i = 0; i < barW; i++) {
            double frac = (double) i / (double) Math.max(1, barW - 1);
            int argb = TemperatureField.temperatureToArgb(frac, 0xFF);
            this.fill(barX + i, barY, barX + i + 1, barY + barH, argb);
        }

        int lblY = top + 23;
        this.minecraft.textRenderer.drawWithShadow("\u00a7bCold", barX, lblY, 0xFFFFFF);
        String safe = "\u00a7aSafe";
        this.minecraft.textRenderer.drawWithShadow(safe, barX + (barW - this.minecraft.textRenderer.getWidth(safe)) / 2, lblY, 0xFFFFFF);
        String hot = "\u00a7cHot";
        this.minecraft.textRenderer.drawWithShadow(hot, barX + barW - this.minecraft.textRenderer.getWidth(hot), lblY, 0xFFFFFF);
    }
}
