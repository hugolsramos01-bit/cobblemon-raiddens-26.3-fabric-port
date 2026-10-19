package com.necro.raid.dens.common.items.model;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.items.item.RaidHomeBlockItem;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class RaidHomeItemModel extends GeoModel<RaidHomeBlockItem> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "geo/raid_crystal_block");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/block/raid_crystal_block.png");
    }

    @Override
    public Identifier getAnimationResource(RaidHomeBlockItem item) {
        return null;
    }
}
