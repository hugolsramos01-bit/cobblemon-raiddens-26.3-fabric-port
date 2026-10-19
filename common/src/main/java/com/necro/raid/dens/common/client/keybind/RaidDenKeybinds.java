package com.necro.raid.dens.common.client.keybind;

import com.necro.raid.dens.common.client.gui.RaidDenGuiManager;
import com.necro.raid.dens.common.client.gui.buttons.AbstractRaidButton;
import com.necro.raid.dens.common.client.gui.screens.ClickHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;

import java.util.List;

public class RaidDenKeybinds {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("cobblemonraiddens", "raid_dens")
    );

    public static final KeyMapping MOUSE_KEYDOWN = new KeyMapping(
        "key.cobblemonraiddens.mouse", InputConstants.Type.KEYBOARD, InputConstants.KEY_LALT, CATEGORY
    );

    public static final KeyMapping ACCEPT_SHORTCUT = new KeyMapping(
        "key.cobblemonraiddens.accept", InputConstants.Type.KEYBOARD, InputConstants.KEY_Y, CATEGORY
    );

    public static final KeyMapping DENY_SHORTCUT = new KeyMapping(
        "key.cobblemonraiddens.deny", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, CATEGORY
    );

    public static boolean wasPressed = false;

    public static void handleKeyInput() {
        if (!RaidDenGuiManager.hasOverlay()) return;

        if (MOUSE_KEYDOWN.consumeClick()) {
            Minecraft.getInstance().setScreenAndShow(ClickHandler.SCREEN);
        }

        if (!RaidDenGuiManager.hasOverlayQueue()) return;

        if (ACCEPT_SHORTCUT.isDown() && !wasPressed) {
            ACCEPT_SHORTCUT.consumeClick();
            List<AbstractRaidButton> buttons = RaidDenGuiManager.getOverlayButtons();
            if (buttons.size() < 2) return;
            buttons.get(1).onPress(new KeyEvent(InputConstants.KEY_Y, InputConstants.KEY_Y, 0));
        }
        else if (DENY_SHORTCUT.isDown() && !wasPressed) {
            DENY_SHORTCUT.consumeClick();
            List<AbstractRaidButton> buttons = RaidDenGuiManager.getOverlayButtons();
            if (buttons.isEmpty()) return;
            buttons.getFirst().onPress(new KeyEvent(InputConstants.KEY_N, InputConstants.KEY_N, 0));
        }

        wasPressed = ACCEPT_SHORTCUT.isDown() || DENY_SHORTCUT.isDown();
    }
}
