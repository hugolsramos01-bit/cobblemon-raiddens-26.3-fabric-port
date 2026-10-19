package com.necro.raid.dens.common.blocks.model;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;

public class RaidCrystalBlockModel extends GeoModel<RaidCrystalBlockEntity> {
    private static final DataTicket<Identifier> TEXTURE = DataTicket.create("cobblemonraiddens:crystal_texture", Identifier.class);

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "geo/raid_crystal_block");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(TEXTURE, Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/block/raid_crystal_block.png"));
    }

    @Override
    public void addAdditionalStateData(RaidCrystalBlockEntity blockEntity, Object relatedObject, GeoRenderState renderState) {
        if (!blockEntity.getBlockState().getValue(RaidCrystalBlock.ACTIVE)) {
            renderState.addGeckolibData(TEXTURE, Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/block/raid_crystal_block.png"));
            return;
        }

        String colour = blockEntity.getBlockState().getValue(RaidCrystalBlock.RAID_TYPE).getSerializedName();
        Identifier texture = colour.equals("none")
            ? Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/block/raid_crystal_block.png")
            : Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, String.format("textures/block/raid_crystal_block_%s.png", colour));
        renderState.addGeckolibData(TEXTURE, texture);
    }

    @Override
    public Identifier getAnimationResource(RaidCrystalBlockEntity blockEntity) {
        return Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_den_sparkle.animation");
    }
}
