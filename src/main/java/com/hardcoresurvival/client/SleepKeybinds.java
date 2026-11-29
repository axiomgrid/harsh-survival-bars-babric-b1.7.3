package com.hardcoresurvival.client;

import com.hardcoresurvival.HardcoreNetworking;
import com.hardcoresurvival.SurvivalStatsAccess;
import com.hardcoresurvival.gui.ClientHolder;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.KeyBinding;
import net.modificationstation.stationapi.api.client.event.keyboard.KeyStateChangedEvent;
import net.modificationstation.stationapi.api.client.event.option.KeyBindingRegisterEvent;
import org.lwjgl.input.Keyboard;

public class SleepKeybinds {

    public static KeyBinding SLEEP_ON_GROUND_KEY;

    @EventListener
    public void registerKeyBindings(KeyBindingRegisterEvent event) {
        SLEEP_ON_GROUND_KEY = new KeyBinding("key.hardcoresurvival.sleep", Keyboard.KEY_Z);
        event.keyBindings.add(SLEEP_ON_GROUND_KEY);
    }

    @EventListener
    public void onKeyStateChanged(KeyStateChangedEvent event) {
        if (SLEEP_ON_GROUND_KEY == null) {
            return;
        }
        if (event.environment != KeyStateChangedEvent.Environment.IN_GAME) {
            return;
        }
        if (!Keyboard.getEventKeyState() || Keyboard.getEventKey() != SLEEP_ON_GROUND_KEY.code) {
            return;
        }
        Minecraft mc = ClientHolder.minecraft;
        if (mc != null && mc.currentScreen == null && mc.player instanceof SurvivalStatsAccess stats) {
            if (mc.isWorldRemote()) {
                HardcoreNetworking.sendGroundSleepRequest();
            } else {
                stats.hsb$trySleepOnGround();
            }
        }
    }
}
