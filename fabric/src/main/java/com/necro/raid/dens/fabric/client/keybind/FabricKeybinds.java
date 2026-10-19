package com.necro.raid.dens.fabric.client.keybind;

import com.necro.raid.dens.common.client.keybind.RaidDenKeybinds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

public class FabricKeybinds {
    public static void registerKeybinds() {
        KeyMappingHelper.registerKeyMapping(RaidDenKeybinds.MOUSE_KEYDOWN);
        KeyMappingHelper.registerKeyMapping(RaidDenKeybinds.ACCEPT_SHORTCUT);
        KeyMappingHelper.registerKeyMapping(RaidDenKeybinds.DENY_SHORTCUT);

        ClientTickEvents.END_CLIENT_TICK.register(client -> RaidDenKeybinds.handleKeyInput());
    }
}
