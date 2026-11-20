package com.necro.raid.dens.common.client.block;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.necro.raid.dens.common.CobblemonRaidDensClient;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.blocks.model.RaidCrystalBlockModel;
import com.necro.raid.dens.common.util.RaidUtils;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import org.jetbrains.annotations.NotNull;

@Environment(EnvType.CLIENT)
public class RaidCrystalRenderer extends GeoBlockRenderer<RaidCrystalBlockEntity, BlockEntityRenderState> {
    private static final DataTicket<Boolean> SHOW_BEAM = DataTicket.create("cobblemonraiddens:show_beam", Boolean.class);
    private static final DataTicket<Boolean> LEGACY_BEAM = DataTicket.create("cobblemonraiddens:legacy_beam", Boolean.class);
    private static final DataTicket<Integer> BEAM_HEIGHT = DataTicket.create("cobblemonraiddens:beam_height", Integer.class);
    private static final DataTicket<Integer> BEAM_COLOR = DataTicket.create("cobblemonraiddens:beam_color", Integer.class);
    private static final DataTicket<Integer> BEAM_ALPHA = DataTicket.create("cobblemonraiddens:beam_alpha", Integer.class);
    private static final DataTicket<Boolean> ADVENTURE_BEAM = DataTicket.create("cobblemonraiddens:adventure_beam", Boolean.class);

    @SuppressWarnings("unused")
    public RaidCrystalRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new RaidCrystalBlockModel());
    }

    @Override
    public void extractRenderState(RaidCrystalBlockEntity blockEntity, BlockEntityRenderState renderState, float partialTick,
                                  Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        super.extractRenderState(blockEntity, renderState, partialTick, cameraPosition, crumblingOverlay);
        GeoRenderState geoState = (GeoRenderState) renderState;
        var level = blockEntity.getLevel();
        boolean showBeam = level != null && checkConfig(blockEntity) && blockEntity.canGenerateBoss(blockEntity.getBlockState());
        boolean legacyBeam = showBeam && CobblemonRaidDensClient.CLIENT_CONFIG.show_legacy_beacon && RaidUtils.hasSkyAccess(level, blockEntity.getBlockPos());

        geoState.addGeckolibData(SHOW_BEAM, showBeam && (legacyBeam || blockEntity.getBeamHeight() > 4));
        geoState.addGeckolibData(LEGACY_BEAM, legacyBeam);
        geoState.addGeckolibData(BEAM_HEIGHT, legacyBeam ? 1024 : blockEntity.getBeamHeight());
        geoState.addGeckolibData(BEAM_COLOR, getColor(blockEntity));
        geoState.addGeckolibData(BEAM_ALPHA, getAlpha(blockEntity));
        geoState.addGeckolibData(ADVENTURE_BEAM, blockEntity.getBlockState().getValue(RaidCrystalBlock.IS_ADVENTURE));
    }

    @Override
    public void submit(BlockEntityRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        super.submit(renderState, poseStack, collector, cameraState);

        GeoRenderState geoState = (GeoRenderState) renderState;
        if (!geoState.getOrDefaultGeckolibData(SHOW_BEAM, false)) return;

        boolean legacy = geoState.getOrDefaultGeckolibData(LEGACY_BEAM, false);
        int height = geoState.getOrDefaultGeckolibData(BEAM_HEIGHT, 0);
        int color = geoState.getOrDefaultGeckolibData(BEAM_COLOR, 0xFFFFFF);
        int alpha = geoState.getOrDefaultGeckolibData(BEAM_ALPHA, 255);
        boolean adventure = geoState.getOrDefaultGeckolibData(ADVENTURE_BEAM, false);

        if (legacy) {
            RaidCrystalBeamRenderer.submit(poseStack, collector, Identifier.withDefaultNamespace("textures/entity/beacon_beam.png"),
                height, color, 255, 0.25f);
        } else {
            RaidCrystalBeamRenderer.submit(poseStack, collector, adventure ? RaidCrystalBeamRenderer.ADVENTURE_BEAM_LOCATION : RaidCrystalBeamRenderer.BEAM_LOCATION,
                height, color, alpha, 0.25f);
            RaidCrystalBeamRenderer.submit(poseStack, collector, adventure ? RaidCrystalBeamRenderer.ADVENTURE_GLOW_LOCATION : RaidCrystalBeamRenderer.GLOW_LOCATION,
                5, color, alpha, 0.5f);
        }
    }

    private int getColor(BlockEntity blockEntity) {
        if (blockEntity.getBlockState().getValue(RaidCrystalBlock.IS_ADVENTURE)) return 16777215;
        else return blockEntity.getBlockState().getValue(RaidCrystalBlock.RAID_TYPE).getColor();
    }

    private int getAlpha(BlockEntity blockEntity) {
        if (blockEntity.getBlockState().getValue(RaidCrystalBlock.IS_ADVENTURE)) return CobblemonRaidDensClient.CLIENT_CONFIG.beam_strength_adventure;
        else return blockEntity.getBlockState().getValue(RaidCrystalBlock.RAID_TIER).getAlpha();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(RaidCrystalBlockEntity blockEntity, Vec3 cameraPosition) {
        return Vec3.atCenterOf(blockEntity.getBlockPos()).multiply(1.0, 0.0, 1.0)
            .closerThan(cameraPosition.multiply(1.0, 0.0, 1.0), this.getViewDistance());
    }

    public static boolean checkConfig(RaidCrystalBlockEntity blockEntity) {
        return blockEntity.getBlockState().getValue(RaidCrystalBlock.RAID_TIER).getAlpha() > 0;
    }
}
