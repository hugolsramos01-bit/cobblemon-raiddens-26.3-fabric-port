package com.necro.raid.dens.common.client.gui.buttons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public class RaidButton extends AbstractRaidButton {
    public RaidButton(int width, int height, Identifier texture, Identifier hover, MutableComponent label, Button.OnPress onPress) {
        super(width, height, texture, hover, label, onPress);
    }

    @Override
    protected void render(GuiGraphicsExtractor guiGraphics, Identifier texture) {
        Minecraft minecraft = Minecraft.getInstance();
        guiGraphics.pose().pushMatrix();

        guiGraphics.pose().translate(this.getX(), this.getY());
        guiGraphics.blit(texture, 0, 0, this.width, this.height, 0, 0, 1, 1);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().scale(0.5f, 0.5f);
        guiGraphics.centeredText(minecraft.font, this.getMessage(), this.width, 8, 16777215);
        guiGraphics.pose().popMatrix();

        guiGraphics.pose().popMatrix();
    }
}
