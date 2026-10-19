package com.necro.raid.dens.fabric.client;

import com.necro.raid.dens.common.client.gui.RaidDenGuiManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class FabricHud {
    private FabricHud() {}

    public static void render(GuiGraphicsExtractor guiGraphics, DeltaTracker delta) {
        if (!RaidDenGuiManager.hasOverlay()) return;

        Minecraft client = Minecraft.getInstance();
        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        RaidDenGuiManager.render(guiGraphics, width, height, delta.getGameTimeDeltaPartialTick(false));
    }
}
