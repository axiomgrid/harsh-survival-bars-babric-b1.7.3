package com.hardcoresurvival.mixin;

import com.hardcoresurvival.HardcoreStats;
import com.hardcoresurvival.SurvivalStatsAccess;
import com.hardcoresurvival.gui.ClientHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Tessellator;
import net.minecraft.stat.Stats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.gui.screen.StatsScreen$GeneralStatsListWidget")
public abstract class GeneralStatsListWidgetMixin {

    @Inject(method = "getEntryCount", at = @At("RETURN"), cancellable = true)
    private void hsb$addSurvivalStatCount(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(cir.getReturnValue() + HardcoreStats.getCount());
    }

    @Inject(method = "renderEntry", at = @At("HEAD"), cancellable = true)
    private void hsb$renderSurvivalStatEntry(int index, int x, int y, int height, Tessellator tessellator, CallbackInfo ci) {
        int baseCount = Stats.GENERAL_STATS.size();
        if (index < baseCount) {
            return;
        }
        int offset = index - baseCount;
        if (offset >= 0 && offset < HardcoreStats.getCount()) {
            Minecraft mc = ClientHolder.minecraft;
            if (mc != null && mc.textRenderer != null) {
                SurvivalStatsAccess stats = (mc.player instanceof SurvivalStatsAccess s) ? s : null;
                String label = HardcoreStats.LABELS[offset];
                String value = HardcoreStats.getValue(offset, stats, mc.world);
                int color = (index % 2 == 0) ? 0xFFFFFF : 0x909090;
                mc.textRenderer.drawWithShadow(label, x + 2, y + 1, color);
                mc.textRenderer.drawWithShadow(value, x + 2 + 213 - mc.textRenderer.getWidth(value), y + 1, color);
            }
            ci.cancel();
        }
    }
}
