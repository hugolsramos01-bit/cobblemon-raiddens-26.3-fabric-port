package com.necro.raid.dens.common.compat.wthit;

import mcp.mobius.waila.api.ITooltipComponent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class TeraTypeComponent implements ITooltipComponent {
    private final Identifier texture;
    private final int width;
    private final int height;

    public TeraTypeComponent(Identifier texture, int width, int height) {
        this.texture = texture;
        this.width = width;
        this.height = height;
    }

    @Override
    public int getWidth() {
        return 8;
    }

    @Override
    public int getHeight() {
        return 8;
    }

    @Override
    public void render(GuiGraphicsExtractor guiGraphics, int x, int y, DeltaTracker delta) {
        guiGraphics.blit(this.texture, x, y, 8, 8, 0.125f, 0.125f, 0.875f, 0.875f);
    }
}
