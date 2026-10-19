package com.necro.raid.dens.common.items.model;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidType;
import com.necro.raid.dens.common.items.item.RaidCrystalBlockItem;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoItemRenderer;

import java.util.Objects;

public class RaidCrystalItemModel extends GeoModel<RaidCrystalBlockItem> {
    private static final DataTicket<Identifier> TEXTURE = DataTicket.create("cobblemonraiddens:crystal_item_texture", Identifier.class);

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "geo/raid_crystal_block");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(TEXTURE, Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/block/raid_crystal_block_stellar.png"));
    }

    @Override
    public void addAdditionalStateData(RaidCrystalBlockItem item, Object relatedObject, GeoRenderState renderState) {
        if (!(relatedObject instanceof GeoItemRenderer.RenderData renderData)) return;

        RaidType type = renderData.itemStack().get(ModComponents.TYPE_COMPONENT.value());
        if (type == null || type == RaidType.NONE) return;

        renderState.addGeckolibData(TEXTURE, Identifier.fromNamespaceAndPath(
            CobblemonRaidDens.MOD_ID,
            "textures/block/raid_crystal_block_" + type.getSerializedName() + ".png"
        ));
    }

    @Override
    public Identifier getAnimationResource(RaidCrystalBlockItem item) {
        return null;
    }
}
