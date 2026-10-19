package com.necro.raid.dens.common.client.tooltip;

import com.necro.raid.dens.common.CobblemonRaidDens;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public record ProgressTooltip(double progress, double total) implements ClientTooltipComponent {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/gui/tooltip/progress_bar.png");

    @Override
    public int getWidth(@NotNull Font font) {
        return (int) Mth.absMax(101, font.width(Component.translatable("item.cobblemonraiddens.raid_shard.tooltip")));
    }

    @Override
    public int getHeight(@NotNull Font font) {
        return Minecraft.getInstance().hasShiftDown() ? 28 : 20;
    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, @NotNull Font font, int x, int y) {
        graphics.text(font, Component.translatable("item.cobblemonraiddens.raid_shard.tooltip"), x, y, 11184810, true);
        if (!Minecraft.getInstance().hasShiftDown()) return;
        graphics.text(font, String.format("%d / %d", (int) this.progress, (int) this.total), x, y + 18, -1, true);
    }

    @Override
    public void extractImage(@NotNull Font font, int x, int y, int width, int height, @NotNull GuiGraphicsExtractor guiGraphics) {
        double progress = Mth.clamp(this.progress / this.total, 0.0, 1.0);
        int filledWidth = (int) (101 * progress);

        guiGraphics.blit(TEXTURE, x, y + 10, 101, 5, 0, 0.5f, 1, 1);
        guiGraphics.blit(TEXTURE, x, y + 10, filledWidth, 5, 0, 0, filledWidth / 101.0f, 0.5f);
    }
}
