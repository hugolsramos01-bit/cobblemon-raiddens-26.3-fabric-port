package com.necro.raid.dens.common.compat.jade;

import com.necro.raid.dens.common.data.raid.RaidType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import snownee.jade.api.ui.Element;

public class ElementalTypeElement extends Element {
    private final Identifier texture;
    private final int index;

    public ElementalTypeElement(Identifier texture, int width, int height, RaidType type) {
        this.texture = texture;
        this.width = 8;
        this.height = 8;
        this.index = switch (type) {
            case NORMAL -> 0;
            case FIRE -> 1;
            case WATER -> 2;
            case GRASS -> 3;
            case ELECTRIC -> 4;
            case ICE -> 5;
            case FIGHTING -> 6;
            case POISON -> 7;
            case GROUND -> 8;
            case FLYING -> 9;
            case PSYCHIC -> 10;
            case BUG -> 11;
            case ROCK -> 12;
            case GHOST -> 13;
            case DRAGON -> 14;
            case DARK -> 15;
            case STEEL -> 16;
            case FAIRY -> 17;
            default -> 18;
        };
    }

    @Override
    public Component getNarration() {
        return Component.empty();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int x, int y, float partialTick) {
        int offset = 18 * this.index;
        guiGraphics.blit(this.texture, x, y, 8, 8,
            (float) offset / 324.0f, 0.0f, (float) (offset + 18) / 324.0f, 1.0f);
    }
}
