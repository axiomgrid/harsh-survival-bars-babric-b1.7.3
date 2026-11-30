package com.hardcoresurvival.gui;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.lwjgl.input.Keyboard;

import java.io.File;

/**
 * Single-slot Death/Ghost Checkpoint screen for Singleplayer.
 * Reloads the full local world snapshot ({@code <world>/hsb_saves/sleep_save/}).
 * In Multiplayer, the server automatically rolls back the entire shared world upon any death.
 */
public class SaveFilesScreen extends Screen {

    private static final int BTN_LOAD = 10;
    private static final int BTN_SAVE_TAG = 11;
    private static final int BTN_DONE = 13;

    private final Screen parent;
    private File worldDir;
    private SaveSlotManager.SaveSlot slot;
    private boolean isMultiplayer = false;
    private String statusMessage = "";
    private TextFieldWidget tagField;
    private String pendingTagText = null;

    public SaveFilesScreen(Screen parent) {
        this.parent = parent;
    }

    private void refreshSlot() {
        this.isMultiplayer = (this.minecraft != null && this.minecraft.isWorldRemote());
        if (this.isMultiplayer) {
            this.slot = null;
            if (this.tagField != null) {
                this.tagField.setText("");
                this.tagField.setFocused(false);
            }
        } else {
            if (this.minecraft != null && this.minecraft.world != null) {
                this.worldDir = SaveSlotManager.resolveWorldDir(this.minecraft.world);
            }
            this.slot = SaveSlotManager.getSleepSave(this.worldDir);
            if (this.tagField != null) {
                if (this.slot != null) {
                    String val = (this.pendingTagText != null) ? this.pendingTagText : this.slot.tag;
                    this.tagField.setText(val);
                } else {
                    this.tagField.setText("");
                    this.tagField.setFocused(false);
                }
            }
        }
        rebuildButtons();
    }

    private boolean hasActiveSlot() {
        return !this.isMultiplayer && this.slot != null;
    }

    @Override
    public void init() {
        Keyboard.enableRepeatEvents(true);
        if (this.tagField != null) {
            this.pendingTagText = this.tagField.getText();
        }
        int centerX = this.width / 2;
        int panelW = Math.min(368, this.width - 16);
        int left = centerX - panelW / 2;
        int fieldW = panelW - 104;

        this.tagField = new TextFieldWidget(this, this.textRenderer, left + 12, 132, fieldW, 18, "");
        this.tagField.setMaxLength(SaveSlotManager.MAX_TAG_LENGTH);

        refreshSlot();
    }

    @Override
    public void removed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void tick() {
        if (this.tagField != null) {
            this.tagField.tick();
        }
    }

    @SuppressWarnings("unchecked")
    private void rebuildButtons() {
        this.buttons.clear();
        int centerX = this.width / 2;
        int panelW = Math.min(368, this.width - 16);
        int right = centerX + panelW / 2;

        boolean hasSlot = hasActiveSlot();

        ButtonWidget saveTagBtn = new ButtonWidget(BTN_SAVE_TAG, right - 84, 131, 72, 20, "Save Tag");
        saveTagBtn.active = hasSlot;
        this.buttons.add(saveTagBtn);

        ButtonWidget loadBtn = new ButtonWidget(BTN_LOAD, centerX - 100, 160, 200, 20, "\u00a7aReload Checkpoint Save");
        loadBtn.active = hasSlot;
        this.buttons.add(loadBtn);

        ButtonWidget doneBtn = new ButtonWidget(BTN_DONE, centerX - 60, this.height - 28, 120, 20, "Back");
        this.buttons.add(doneBtn);
    }

    private void commitTagSave() {
        if (!hasActiveSlot() || this.tagField == null) {
            return;
        }
        String text = this.tagField.getText();
        String clean = SaveSlotManager.sanitizeTag(text);
        String err = SaveSlotManager.updateSaveTag(this.slot, text);
        if (err == null) {
            this.pendingTagText = clean;
            this.tagField.setFocused(false);
            this.statusMessage = clean.isEmpty()
                    ? "\u00a7eDescription tag cleared."
                    : "\u00a7aTag updated to \"" + clean + "\".";
            refreshSlot();
        } else {
            this.statusMessage = "\u00a7c" + err;
        }
    }

    @Override
    protected void buttonClicked(ButtonWidget button) {
        if (!button.active) {
            return;
        }
        if (button.id == BTN_LOAD) {
            if (hasActiveSlot()) {
                String err = SaveSlotManager.loadSave(this.minecraft, this.worldDir, this.slot);
                if (err != null) {
                    this.statusMessage = "\u00a7c" + err;
                }
            }
        } else if (button.id == BTN_SAVE_TAG) {
            commitTagSave();
        } else if (button.id == BTN_DONE) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (this.tagField != null && hasActiveSlot()) {
            this.tagField.mouseClicked(mouseX, mouseY, button);
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void keyPressed(char character, int keyCode) {
        if (keyCode == 1) { // ESC
            this.minecraft.setScreen(this.parent);
            return;
        }
        if (this.tagField != null && hasActiveSlot() && this.tagField.focused) {
            if (keyCode == 28 || keyCode == 156) { // Enter
                commitTagSave();
                return;
            }
            this.tagField.keyPressed(character, keyCode);
            this.pendingTagText = this.tagField.getText();
            return;
        }
        super.keyPressed(character, keyCode);
    }

    private String fitText(String text, int maxWidth) {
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
        int panelW = Math.min(368, this.width - 16);
        int left = centerX - panelW / 2;
        int right = centerX + panelW / 2;
        int top = 34;
        int bottom = Math.max(198, this.height - 38);
        int innerW = panelW - 28;

        this.drawCenteredTextWithShadow(
                this.textRenderer,
                fitText("\u00a7eCheckpoint Save \u00a77(Death Reload Only)", this.width - 12),
                centerX,
                14,
                0xFFFFFF
        );

        // Panel background
        this.fill(left - 1, top - 1, right + 1, bottom + 1, 0xFF4A5568);
        this.fill(left, top, right, bottom, 0xCC0F141B);

        if (this.isMultiplayer) {
            this.drawCenteredTextWithShadow(
                    this.textRenderer,
                    fitText("\u00a7eMultiplayer uses a single shared server world checkpoint.", innerW),
                    centerX,
                    top + 28,
                    0xFFFF55
            );
            this.drawCenteredTextWithShadow(
                    this.textRenderer,
                    fitText("\u00a77Updated when everyone sleeps in a bed on the same night.", innerW),
                    centerX,
                    top + 44,
                    0xAAAAAA
            );
            this.drawCenteredTextWithShadow(
                    this.textRenderer,
                    fitText("\u00a77Any player dying automatically rolls the entire world back.", innerW),
                    centerX,
                    top + 60,
                    0xAAAAAA
            );
        } else if (this.slot == null) {
            this.drawCenteredTextWithShadow(
                    this.textRenderer,
                    fitText("\u00a77No checkpoint save found yet.", innerW),
                    centerX,
                    top + 30,
                    0xAAAAAA
            );
            this.drawCenteredTextWithShadow(
                    this.textRenderer,
                    fitText("\u00a77Checkpoints auto-save at initial spawn and on every Bed sleep.", innerW),
                    centerX,
                    top + 46,
                    0xAAAAAA
            );
        } else {
            this.fill(left + 10, top + 8, right - 10, top + 84, 0x991C2430);

            int y = top + 14;
            String header = (this.slot.tag == null || this.slot.tag.isEmpty())
                    ? "\u00a7f" + this.slot.label
                    : "\u00a7b[" + this.slot.tag + "] \u00a7f" + this.slot.label;
            this.drawCenteredTextWithShadow(this.textRenderer, fitText(header, innerW), centerX, y, 0xFFFFFF);
            y += 14;

            String meta = "\u00a77Saved: " + this.slot.createdAt + "  Pos: (" + this.slot.x + ", " + this.slot.y + ", " + this.slot.z + ")";
            this.drawCenteredTextWithShadow(this.textRenderer, fitText(meta, innerW), centerX, y, 0xCCCCCC);
            y += 16;

            String bars = "\u00a7cHP:" + this.slot.hp + "/20"
                    + "  \u00a7eTemp:" + this.slot.temp + "/20"
                    + "  \u00a76Nut:" + this.slot.nut + "/20"
                    + "  \u00a7bHyd:" + this.slot.hyd + "/20"
                    + "  \u00a7dRest:" + this.slot.rest + "/20";
            this.drawCenteredTextWithShadow(this.textRenderer, fitText(bars, innerW), centerX, y, 0xFFFFFF);
            y += 16;

            this.drawCenteredTextWithShadow(
                    this.textRenderer,
                    fitText("\u00a77Auto-created on first spawn; overwritten only by Bed sleep.", innerW),
                    centerX,
                    y,
                    0x94A3B8
            );

            if (this.tagField != null) {
                this.tagField.render();
                if (!this.tagField.focused && this.tagField.getText().isEmpty()) {
                    this.drawTextWithShadow(this.textRenderer, fitText("Optional description tag...", panelW - 114), left + 17, 137, 0x777777);
                }
            }
        }

        if (this.statusMessage != null && !this.statusMessage.isEmpty()) {
            this.drawCenteredTextWithShadow(this.textRenderer, fitText(this.statusMessage, innerW), centerX, bottom - 13, 0xFFFFFF);
        }

        super.render(mouseX, mouseY, delta);
    }
}
