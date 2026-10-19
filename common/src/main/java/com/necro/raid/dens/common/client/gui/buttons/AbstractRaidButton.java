package com.necro.raid.dens.common.client.gui.buttons;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public abstract class AbstractRaidButton extends Button {
    private final Identifier texture;
    private final Identifier hover;

    public AbstractRaidButton(int width, int height, Identifier texture, Identifier hover, MutableComponent label, OnPress onPress) {
        super(0, 0, width, height, label, onPress, DEFAULT_NARRATION);
        this.texture = texture;
        this.hover = hover;
    }

    public void renderStatic(GuiGraphicsExtractor guiGraphics) {
        this.render(guiGraphics, this.texture);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics, int x, int y, float partialTick) {
        this.render(guiGraphics, this.isHoveredOrFocused() ? this.hover : this.texture);
    }

    protected abstract void render(GuiGraphicsExtractor guiGraphics, Identifier texture);

    public void setHover(boolean isHovered) {
        this.isHovered = isHovered;
    }

    public void setPos(int x, int y) {
        this.setX(x);
        this.setY(y);
    }
}
