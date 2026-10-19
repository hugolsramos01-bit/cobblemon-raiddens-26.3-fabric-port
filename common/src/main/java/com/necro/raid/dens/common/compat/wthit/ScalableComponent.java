package com.necro.raid.dens.common.compat.wthit;

import mcp.mobius.waila.api.ITooltipComponent;
import mcp.mobius.waila.api.component.WrappedComponent;
import mcp.mobius.waila.api.component.ItemComponent;
import mcp.mobius.waila.api.component.ItemComponent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ScalableComponent implements ITooltipComponent {
    private final ITooltipComponent component;
    private float scale;

    public ScalableComponent(ITooltipComponent component, float scale) {
        super();
        this.component = component;
        this.scale = scale;
    }

    public ScalableComponent(ItemStack stack, float scale) {
        this(new ItemComponent(stack), scale);
    }

    public ScalableComponent(Component component, float scale) {
        this(new WrappedComponent(component), scale);
    }

    public ScalableComponent scale(float scale) {
        this.scale = scale;
        return this;
    }

    @Override
    public int getWidth() {
        return this.component.getWidth();
    }

    @Override
    public int getHeight() {
        return this.component.getHeight();
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, DeltaTracker delta) {
        this.component.render(ctx, x, y, delta);
    }
}
