package com.necro.raid.dens.common.blocks.model;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.entity.RaidHomeBlockEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class RaidHomeBlockModel extends GeoModel<RaidHomeBlockEntity> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "geo/raid_crystal_block");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/block/raid_crystal_block.png");
    }

    @Override
    public Identifier getAnimationResource(RaidHomeBlockEntity blockEntity) {
        return null;
    }
}
