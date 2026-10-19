package com.necro.raid.dens.common.client.gui.buttons;

import com.necro.raid.dens.common.client.keybind.RaidDenKeybinds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public class PopupButton extends AbstractRaidButton {
    private final int index;

    public PopupButton(int width, int height, int index, Identifier texture, Identifier hover, MutableComponent label, OnPress onPress) {
        super(width, height, texture, hover, label, onPress);
        this.index = index;
    }

    @Override
    protected void render(GuiGraphicsExtractor guiGraphics, Identifier texture) {
        Minecraft minecraft = Minecraft.getInstance();
        guiGraphics.pose().pushMatrix();

        guiGraphics.pose().translate(this.getX(), this.getY());
        guiGraphics.blit(texture, 0, 0, this.width, this.height, 0, 0, 1, 1);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().scale(0.65f, 0.65f);
        Component component = this.getMessage().copy().append(this.getFormat());
        guiGraphics.centeredText(minecraft.font, component, (int) (this.width / 1.3), 9, 16777215);
        guiGraphics.pose().popMatrix();

        guiGraphics.pose().popMatrix();
    }

    private String getFormat() {
        KeyMapping key = this.index == 0 ? RaidDenKeybinds.ACCEPT_SHORTCUT : RaidDenKeybinds.DENY_SHORTCUT;
        String keyName = key.getTranslatedKeyMessage().getString();
        if (key.isUnbound() || keyName.length() > 3) return "";
        else return String.format(" [%s]", keyName);
    }
}
