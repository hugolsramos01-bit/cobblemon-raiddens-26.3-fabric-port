package com.necro.raid.dens.common.client.gui.screens;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.CobblemonRaidDensClient;
import com.necro.raid.dens.common.client.gui.RaidScreenComponents;
import com.necro.raid.dens.common.client.gui.buttons.AbstractRaidButton;
import com.necro.raid.dens.common.client.keybind.RaidDenKeybinds;
import com.necro.raid.dens.common.mixins.client.KeyMappingAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public class RaidRequestOverlay extends AbstractOverlay {
    private static final Identifier OVERLAY = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/gui/popup/overlay.png");
    private static final int WIDTH = 100;
    private static final int HEIGHT = 70;

    private final String player;
    private final java.util.UUID requestId;

    public RaidRequestOverlay(String player, java.util.UUID requestId) {
        this.player = player;
        this.requestId = requestId;
    }

    @Override
    public void render(GuiGraphicsExtractor guiGraphics, int maxX, int maxY, float partialTick) {
        Font font = Minecraft.getInstance().font;
//        int x = (maxX - WIDTH) / 2;
//        int y = (int) (maxY * 0.55);
        int x = (int) ((maxX - WIDTH) * CobblemonRaidDensClient.CLIENT_CONFIG.raid_popup_x / 100.0);
        int y = (int) ((maxY - HEIGHT) * CobblemonRaidDensClient.CLIENT_CONFIG.raid_popup_y / 100.0);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(x, y);
        guiGraphics.blit(OVERLAY, 0, 0, WIDTH, HEIGHT, 0, 0, 1, 1);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().scale(0.85f, 0.85f);
        guiGraphics.centeredText(font, Component.translatable("screen.cobblemonraiddens.request.title").withStyle(ChatFormatting.GOLD), (int) (WIDTH / 1.7), 12, 16777215);
        guiGraphics.pose().popMatrix();

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().scale(0.5f, 0.5f);
        Component component = Component.translatable("screen.cobblemonraiddens.request.description", this.player);
        List<FormattedCharSequence> wrapped = font.split(component, WIDTH * 2 - 16);
        int textY = wrapped.size() > 1 ? 44 : 52;
        for (FormattedCharSequence text : wrapped) {
            guiGraphics.centeredText(font, text, WIDTH, textY, 16777215);
            textY += font.lineHeight + 1;
        }
        guiGraphics.pose().popMatrix();

        if (!RaidDenKeybinds.MOUSE_KEYDOWN.isUnbound()) {
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().scale(0.5f, 0.5f);
            Component key = getShorthand(((KeyMappingAccessor) RaidDenKeybinds.MOUSE_KEYDOWN).getKey()).copy();
            guiGraphics.text(font, Component.translatable("screen.cobblemonraiddens.footer", key), 10, 119, 10197915, false);
            guiGraphics.pose().popMatrix();
        }

        guiGraphics.pose().popMatrix();

        RaidScreenComponents.ACCEPT_REQUEST_BUTTON.setPos(x + 4, y + 40);
        RaidScreenComponents.ACCEPT_REQUEST_BUTTON.renderStatic(guiGraphics);

        RaidScreenComponents.DENY_REQUEST_BUTTON.setPos(x + 51, y + 40);
        RaidScreenComponents.DENY_REQUEST_BUTTON.renderStatic(guiGraphics);

    }

    @Override
    public List<AbstractRaidButton> getButtons() {
        return List.of(RaidScreenComponents.DENY_REQUEST_BUTTON, RaidScreenComponents.ACCEPT_REQUEST_BUTTON);
    }

    public String getPlayer() {
        return this.player;
    }

    public java.util.UUID getRequestId() { return this.requestId; }
}
