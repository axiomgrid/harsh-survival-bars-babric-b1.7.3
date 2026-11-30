package com.hardcoresurvival.gui;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;

import java.util.ArrayList;
import java.util.List;

public class SurvivalGuideScreen extends Screen {

    private static final int BTN_PREV = 1;
    private static final int BTN_DONE = 2;
    private static final int BTN_NEXT = 3;

    private final Screen parent;
    private int currentPage = 0;

    private ButtonWidget prevButton;
    private ButtonWidget nextButton;

    private static final String[] PAGE_TITLES = new String[] {
            "1. Five Survival Bars & Rules",
            "2. Temperature & Precautions",
            "3. Rest, Night Sleep & Speeds",
            "4. Food, Hydration & Rain/Snow",
            "5. Water Purification & Checkpoints",
            "6. Co-op, Memorial & Ghost View"
    };

    private static final String[][] PAGE_LINES = new String[][] {
            new String[] {
                    "\u00a7fLeft HUD (Instant-Lethal Bars):",
                    "  \u00a7cHealth: \u00a77Never heals or regenerates (0 = death).",
                    "  \u00a7bWater (below Temp): \u00a77Drains in 3 MC days (0 = death).",
                    "  \u00a7eTemperature (top): \u00a77Starts at 10/20; 0 or 20 = death.",
                    "\u00a7fRight HUD (Dawn-Penalty Bars):",
                    "  \u00a76Nutrition: \u00a77Drains in 5 MC days; 0 at Dawn = \u00a7c-1 HP\u00a77.",
                    "  \u00a7dRest: \u00a77Linear Dawn update; 0 at Dawn (<8h) = \u00a7c-2 HP\u00a77.",
                    "",
                    "\u00a7fLocked: \u00a7cHard\u00a77, \u00a7fTiny \u00a77fog, & \u00a7cF3 Debug \u00a77disabled.",
                    "\u00a77ALL 5 bars linearly scale walk/swim & mining speeds!"
            },
            new String[] {
                    "\u00a7eDriven by Beta 1.7.3's Perlin Temperature Map:",
                    "  \u00a77- Starts at \u00a7f10/20\u00a77; extremes kill in ~3 MC hours.",
                    "  \u00a77- Two-tailed: drifting from 10 slows speed; shakes \u00a7b<=2\u00a77/\u00a7c>=18\u00a77.",
                    "  \u00a77- Center HUD: \u00a77Circle\u00a77=safe, \u00a7cFire\u00a77=hot, \u00a7bSnowflake\u00a77=cold.",
                    "",
                    "\u00a7bWarming: \u00a77Torches, Furnaces, Fire, Lava, shelter, stay dry.",
                    "\u00a7cCooling: \u00a7bDrink water \u00a77(-4 toward 10), swim, shade, night.",
                    "\u00a76Leather Armor: \u00a77-15% extreme drift per piece (up to 60%).",
                    "",
                    "\u00a7fThermometer (2 Glass over 1 Redstone):",
                    "  \u00a77- Hold for Celsius HUD (Air -20..50C, Body 32..42C)."
            },
            new String[] {
                    "\u00a7dLinear Rest Bar, Night Sleep & Speed Scaling:",
                    "  \u00a77- Sleep ANY time after dusk on \u00a7fGround \u00a77(\u00a7eZ\u00a77) or \u00a7fBed\u00a77.",
                    "  \u00a77- Always wakes at \u00a7fDawn\u00a77; \u00a7fBed \u00a77updates your checkpoint.",
                    "  \u00a77- \u00a7cOutdoors overlapping night\u00a77: killed in your sleep!",
                    "",
                    "\u00a7eDawn Rest Formula (1 pt/hr vs 8h baseline):",
                    "  \u00a77- \u00a7a12h (Dusk)\u00a77: +4 | \u00a7f8h (10pm)\u00a77: 0 | \u00a7e4h\u00a77: -4 | \u00a7c0h\u00a77: -8",
                    "  \u00a77- Staying awake past Dawn counts as \u00a7c0h slept (-8 Rest)\u00a77.",
                    "  \u00a77- At Dawn: \u00a7c0 Rest = -2 HP\u00a77; \u00a7c0 Nutrition = -1 HP\u00a77.",
                    "  \u00a77- All 5 bars scale speed: \u00a7fWalk 44-100%\u00a77, \u00a7fMine 33-100%\u00a77."
            },
            new String[] {
                    "\u00a76Food -> Nutrition (5-Day Drain; \u00a7f+1\u00a76 per food):",
                    "  \u00a77- Every food & Cake slice gives \u00a7f+1 Nutrition\u00a77 (max 20).",
                    "  \u00a77- Low Nutrition slows speed; \u00a7c0 at Dawn = -1 HP\u00a77.",
                    "  \u00a77- Raw Meat & Raw Fish deal \u00a7c-1 HP poison\u00a77 (cook to eat safely).",
                    "  \u00a77- Pigs, Sheep, Cows, Chickens & Squid all drop \u00a7fRaw Meat\u00a77.",
                    "  \u00a7aMushroom Stew: \u00a77+1 Nutrition + \u00a7bFull Water\u00a77 (safe!)",
                    "",
                    "\u00a7bCollecting & Drinking Water:",
                    "  \u00a77- \u00a7eDirty Water\u00a77: Full Water, \u00a7c-1 HP\u00a77 (\u00a7eSneak+RClick\u00a77 only).",
                    "  \u00a77- Normal right-click with Water Bucket places water.",
                    "  \u00a77- Fill Bowls/Buckets from sources, \u00a7bRain\u00a77, or \u00a7fSnow\u00a77."
            },
            new String[] {
                    "\u00a7aWater Purification (Safe Normal Right-Click):",
                    "  \u00a77- Shapeless craft Water Bucket or Bowl + any ONE of:",
                    "  \u00a7e    Sand, Gravel, Any Wool, Charcoal, or Sugar",
                    "  \u00a77- Furnace: smelt metal \u00a7fWater Bucket \u00a77-> \u00a7bClean Bucket\u00a77.",
                    "  \u00a77  (Wooden Water Bowls cannot be smelted.)",
                    "",
                    "\u00a7eSingle World Checkpoint (Death Reload Only):",
                    "  \u00a77- Auto-saved on first spawn; only \u00a7fBed sleep \u00a77updates it.",
                    "  \u00a77- Ground sleep or dying outdoors never overwrites it.",
                    "  \u00a77- Singleplayer: reload via \u00a7fLoad Save... \u00a77or Ghost ESC."
            },
            new String[] {
                    "\u00a7dCo-op Multiplayer Shared Checkpoint:",
                    "  \u00a77- Server maintains \u00a7f1 shared checkpoint \u00a77for all players.",
                    "  \u00a77- Updates only when \u00a7eeveryone \u00a77sleeps in beds same night.",
                    "  \u00a77- If \u00a7cany player dies\u00a77, the whole world rolls back in 3s.",
                    "",
                    "\u00a7eDeath Memorial, Stats & Spectator Ghost View:",
                    "  \u00a77- Death Screen displays exact cause & run Memorial.",
                    "  \u00a77- Saves \u00a7fhardcore_memorial.txt \u00a77in your world folder.",
                    "  \u00a77- Custom survival stats appear in \u00a7fStatistics -> General\u00a77.",
                    "  \u00a77- Ghost View: \u00a7fSpace\u00a77 Up | \u00a7fShift\u00a77 Down | \u00a7fESC\u00a77 Respawn/Quit."
            }
    };

    public SurvivalGuideScreen(Screen parent) {
        this.parent = parent;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void init() {
        this.buttons.clear();
        int btnY = this.height - 26;
        int centerX = this.width / 2;

        this.prevButton = new ButtonWidget(BTN_PREV, centerX - 154, btnY, 90, 20, "< Previous");
        ButtonWidget doneButton = new ButtonWidget(BTN_DONE, centerX - 54, btnY, 108, 20, "Done");
        this.nextButton = new ButtonWidget(BTN_NEXT, centerX + 64, btnY, 90, 20, "Next >");

        this.buttons.add(this.prevButton);
        this.buttons.add(doneButton);
        this.buttons.add(this.nextButton);

        updateButtons();
    }

    private void updateButtons() {
        if (this.prevButton != null) {
            this.prevButton.active = this.currentPage > 0;
        }
        if (this.nextButton != null) {
            this.nextButton.active = this.currentPage < PAGE_TITLES.length - 1;
        }
    }

    @Override
    protected void buttonClicked(ButtonWidget button) {
        if (!button.active) {
            return;
        }
        if (button.id == BTN_PREV && this.currentPage > 0) {
            this.currentPage--;
            updateButtons();
        } else if (button.id == BTN_NEXT && this.currentPage < PAGE_TITLES.length - 1) {
            this.currentPage++;
            updateButtons();
        } else if (button.id == BTN_DONE) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    protected void keyPressed(char character, int keyCode) {
        if (keyCode == 1) { // ESC
            this.minecraft.setScreen(this.parent);
            return;
        }
        super.keyPressed(character, keyCode);
    }

    private String lastColorCode(String text) {
        String code = "";
        for (int i = 0; i < text.length() - 1; i++) {
            if (text.charAt(i) == '\u00a7') {
                code = text.substring(i, i + 2);
                i++;
            }
        }
        return code;
    }

    private List<String> wrapLine(String line, int maxWidth) {
        List<String> out = new ArrayList<>();
        if (line.isEmpty() || this.textRenderer.getWidth(line) <= maxWidth) {
            out.add(line);
            return out;
        }
        String indent = line.startsWith("  ") ? "    " : "";
        String[] words = line.split(" ");
        StringBuilder current = new StringBuilder();
        String activeColor = "";
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (current.length() == 0) {
                current.append(w);
                activeColor = lastColorCode(w);
            } else {
                String candidate = current + " " + w;
                if (this.textRenderer.getWidth(candidate) <= maxWidth) {
                    current.append(' ').append(w);
                    String c = lastColorCode(w);
                    if (!c.isEmpty()) {
                        activeColor = c;
                    }
                } else {
                    out.add(current.toString());
                    current.setLength(0);
                    current.append(indent).append(activeColor).append(w);
                    String c = lastColorCode(w);
                    if (!c.isEmpty()) {
                        activeColor = c;
                    }
                }
            }
        }
        if (current.length() > 0) {
            out.add(current.toString());
        }
        return out;
    }

    private String fitLine(String text, int maxWidth) {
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

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        this.renderBackground();

        int centerX = this.width / 2;
        int panelW = Math.min(370, this.width - 16);
        int left = centerX - panelW / 2;
        int right = centerX + panelW / 2;
        int top = 24;
        int bottom = this.height - 32;
        int innerW = panelW - 18;

        this.fill(left - 1, top - 1, right + 1, bottom + 1, 0xFF4A5568);
        this.fill(left, top, right, bottom, 0xCC0F141B);

        String topHeading = fitLine(
                "\u00a7eHSB (Harsh Survival Bars) \u00a77- Guide (" + (this.currentPage + 1) + "/" + PAGE_TITLES.length + ")",
                this.width - 12
        );
        this.drawCenteredTextWithShadow(this.textRenderer, topHeading, centerX, 9, 0xFFFFFF);

        int y = top + 7;

        if (this.minecraft != null && this.minecraft.player instanceof SurvivalStatsAccess stats) {
            int hp = this.minecraft.player.health;
            int temp = Math.round(stats.hsb$getTemperature());
            int nut = (int) Math.ceil(stats.hsb$getNutrition());
            int hyd = (int) Math.ceil(stats.hsb$getHydration());
            int rst = (int) Math.ceil(stats.hsb$getRest());
            int walkPct = Math.round(stats.hsb$getWalkSpeedMultiplier() * 100.0f);
            String speedPart = (walkPct < 100) ? (" \u00a77(" + walkPct + "% spd)") : "";
            String status = stats.hsb$isGhostMode()
                    ? "\u00a7eStatus: Spectator Ghost View (Permadead)"
                    : "\u00a7cHP:" + hp + " \u00a7eTemp:" + temp + " \u00a76Nut:" + nut + " \u00a7bHyd:" + hyd + " \u00a7dRest:" + rst + speedPart;
            this.drawCenteredTextWithShadow(this.textRenderer, fitLine(status, innerW), centerX, y, 0xFFFFFF);
            y += 12;
            this.fill(left + 10, y, right - 10, y + 1, 0x6694A3B8);
            y += 5;
        }

        this.drawCenteredTextWithShadow(this.textRenderer, fitLine("\u00a7f" + PAGE_TITLES[this.currentPage], innerW), centerX, y, 0xFFFFFF);
        y += 13;

        String[] lines = PAGE_LINES[this.currentPage];
        int textX = left + 9;
        for (String line : lines) {
            if (line.isEmpty()) {
                y += 5;
                continue;
            }
            for (String wrapped : wrapLine(line, innerW)) {
                if (y + 9 > bottom - 3) {
                    break;
                }
                this.drawTextWithShadow(this.textRenderer, wrapped, textX, y, 0xFFFFFF);
                y += 10;
            }
        }

        super.render(mouseX, mouseY, delta);
    }
}
