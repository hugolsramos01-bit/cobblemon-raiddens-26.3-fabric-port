package com.necro.raid.dens.common.compat.jade;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import snownee.jade.api.ui.Element;

public class TeraTypeElement extends Element {
    private final Identifier texture;

    public TeraTypeElement(Identifier texture, int width, int height) {
        this.texture = texture;
        this.width = 8;
        this.height = 8;
    }

    @Override
    public Component getNarration() {
        return Component.empty();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int x, int y, float partialTick) {
        guiGraphics.blit(this.texture, x, y, 8, 8, 0.125f, 0.125f, 0.875f, 0.875f);
    }
}
