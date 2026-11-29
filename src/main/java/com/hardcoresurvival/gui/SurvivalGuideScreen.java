package com.hardcoresurvival.gui;

import com.hardcoresurvival.SurvivalStatsAccess;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;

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
            "3. Rest, Sleep Debt & Outdoor Danger",
            "4. Food, Hydration & Rain/Snow",
            "5. Purification, Ghost View & Stats"
    };

    private static final String[][] PAGE_LINES = new String[][] {
            new String[] {
                    "\u00a7cHealth (10 Hardcore Hearts): \u00a77Never heals or regenerates.",
                    "\u00a76Nutrition (10 Drumsticks): \u00a77Drains in 3 Minecraft weeks (7h).",
                    "\u00a7bHydration (10 Droplets): \u00a77Drains in 3 Minecraft days (1h).",
                    "\u00a7eTemperature (10 Thermometers): \u00a77Starts at 10/20; 0 or 20 kills!",
                    "\u00a7dRest (10 Moons): \u00a77Drains in 18 Minecraft hours (15m).",
                    "",
                    "\u00a7fLocked Hardcore Settings:",
                    "  \u00a77- Difficulty locked to \u00a7cHard\u00a77.",
                    "  \u00a77- Render Distance locked to \u00a7fTiny\u00a77.",
                    "  \u00a77- Sleeping advances Nutrition, Hydration & Temperature.",
                    "",
                    "\u00a7ePermadeath: \u00a77Health/Nutrition/Hydration at 0, or Temp at 0/20."
            },
            new String[] {
                    "\u00a7eDriven by Beta 1.7.3's Perlin Noise Temperature Map:",
                    "  \u00a77- Starts at half (\u00a7f10/20\u00a77). Extreme cold/heat kills in ~3 in-game hrs.",
                    "  \u00a77- Center HUD: \u00a77Circle\u00a77=safe, \u00a7cFire\u00a77=overheating, \u00a7bSnowflake\u00a77=cold.",
                    "",
                    "\u00a7bWarming: \u00a77Torches, Lit Furnaces, Fire, Lava, shelter, avoid rain/water.",
                    "\u00a7cCooling: \u00a7bDrink water \u00a77(-4 temp toward 10), swim, shade, or night.",
                    "\u00a76Leather Armor: \u00a77Each piece slows extreme temp drift by 15% (up to 60%).",
                    "",
                    "\u00a7fThermometer (Craft: 2 Glass vertically over 1 Redstone):",
                    "  \u00a77- Hold to see exact Celsius scale (Air -20..50C, Body 32..42C).",
                    "  \u00a77- Right-click to log a live Celsius reading in chat."
            },
            new String[] {
                    "\u00a7dLinear Rest Bar, Night Sleep & Speed Scaling:",
                    "  \u00a77- Sleep ANY time at night (after dusk) on \u00a7fGround \u00a77(\u00a7eZ\u00a77) or \u00a7fBed\u00a77.",
                    "  \u00a77- Always wakes at \u00a7fDawn\u00a77; \u00a7fBed \u00a77also updates your checkpoint.",
                    "  \u00a77- \u00a7cOutdoors overlapping night\u00a77: killed in your sleep!",
                    "",
                    "\u00a7eRealistic Dawn Rest Formula (1 Rest pt / hr vs 8h baseline):",
                    "  \u00a77- \u00a7a12h (Dusk->Dawn)\u00a77: +4 | \u00a7f8h (10pm->Dawn)\u00a77: 0 | \u00a7e4h\u00a77: -4 | \u00a7c0h\u00a77: -8",
                    "  \u00a77- Staying awake past Dawn counts as \u00a7c0 hours slept (-8 Rest)\u00a77.",
                    "  \u00a77- Reaching \u00a7c0 Rest at Dawn\u00a77 costs \u00a7c-1 permanent Heart (-2 HP)\u00a77!",
                    "  \u00a77- Speed scales with Rest: \u00a7fWalk/Swim 50-100%\u00a77, \u00a7fMining 40-100%\u00a77."
            },
            new String[] {
                    "\u00a76Food -> Nutrition (Every food restores \u00a7f+1 Nutrition\u00a76):",
                    "  \u00a77- All foods & Cake slices restore \u00a7f+1 pt\u00a77 (~1 MC day of food).",
                    "  \u00a77- Raw Porkchop & Raw Fish inflict \u00a7c-1 HP poison\u00a77.",
                    "  \u00a7aMushroom Stew: \u00a77+1 Nutrition + \u00a7bFull Hydration\u00a77 (safe!)",
                    "  \u00a77- Eating is blocked when Nutrition is already full (20/20).",
                    "",
                    "\u00a7bCollecting & Drinking Water:",
                    "  \u00a77- \u00a7eDirty Water \u00a77= Full Hydration, \u00a7c-1 HP\u00a77. Always requires \u00a7eSneak+RClick\u00a77.",
                    "  \u00a77- \u00a7fWater Bucket \u00a77normal right-click places water like vanilla.",
                    "  \u00a77- \u00a7fEmpty Bowl \u00a77on water source -> \u00a7bWater Bowl (Dirty)\u00a77.",
                    "  \u00a77- \u00a7bRain\u00a77: Right-click outdoors in rain with empty Bowl/Bucket.",
                    "  \u00a77- \u00a7fSnow\u00a77: Craft Snowball/Snow Block + Bowl/Bucket -> Dirty Water."
            },
            new String[] {
                    "\u00a7aWater Purification (Zero Poisoning on Normal Right-Click):",
                    "  \u00a77- Shapeless craft Water Bucket or Water Bowl + any ONE of:",
                    "  \u00a7e    Sand, Gravel, Any Wool, Charcoal, or Sugar",
                    "  \u00a77- Furnace boiling: smelt metal \u00a7fWater Bucket \u00a77-> \u00a7bClean Bucket\u00a77.",
                    "  \u00a77  (Wooden Water Bowls cannot be smelted in a furnace.)",
                    "",
                    "\u00a7eDeath Memorial, Checkpoint Save, Statistics & Ghost View:",
                    "  \u00a77- First spawn auto-saves; \u00a7fBed sleep \u00a77updates your single checkpoint.",
                    "  \u00a77- Singleplayer: reload upon death (\u00a7fLoad Save...\u00a77 or Ghost ESC \u00a7fRespawn Save\u00a77).",
                    "  \u00a77- Multiplayer: \u00a7f1 shared world checkpoint\u00a77 (everyone sleeps in beds same night);",
                    "  \u00a77  any single player dying triggers an automatic \u00a7eworld rollback\u00a77.",
                    "  \u00a77- Death Screen shows a run Memorial & writes \u00a7fhardcore_memorial.txt\u00a77.",
                    "  \u00a77- Custom survival stats appear in \u00a7fStatistics -> General\u00a77.",
                    "  \u00a77- Ghost View: \u00a7fSpace\u00a77 Up | \u00a7fShift\u00a77 Down | \u00a7fESC\u00a77 Quit."
            }
    };

    public SurvivalGuideScreen(Screen parent) {
        this.parent = parent;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void init() {
        this.buttons.clear();
        int btnY = this.height - 28;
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

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        this.renderBackground();

        int centerX = this.width / 2;
        int panelW = Math.min(350, this.width - 20);
        int left = centerX - panelW / 2;
        int right = centerX + panelW / 2;
        int top = 26;
        int bottom = this.height - 36;

        this.fill(left - 1, top - 1, right + 1, bottom + 1, 0xFF4A5568);
        this.fill(left, top, right, bottom, 0xCC0F141B);

        this.drawCenteredTextWithShadow(
                this.textRenderer,
                "\u00a7eHSB (Harsh Survival Bars) \u00a77- Guide (" + (this.currentPage + 1) + "/" + PAGE_TITLES.length + ")",
                centerX,
                10,
                0xFFFFFF
        );

        int y = top + 8;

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
            this.drawCenteredTextWithShadow(this.textRenderer, status, centerX, y, 0xFFFFFF);
            y += 13;
            this.fill(left + 10, y, right - 10, y + 1, 0x6694A3B8);
            y += 6;
        }

        this.drawCenteredTextWithShadow(this.textRenderer, "\u00a7f" + PAGE_TITLES[this.currentPage], centerX, y, 0xFFFFFF);
        y += 14;

        String[] lines = PAGE_LINES[this.currentPage];
        int textX = left + 10;
        for (String line : lines) {
            if (y + 9 > bottom - 4) {
                break;
            }
            if (!line.isEmpty()) {
                this.drawTextWithShadow(this.textRenderer, line, textX, y, 0xFFFFFF);
            }
            y += line.isEmpty() ? 5 : 10;
        }

        super.render(mouseX, mouseY, delta);
    }
}
