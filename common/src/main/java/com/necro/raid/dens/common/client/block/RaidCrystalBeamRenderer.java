package com.necro.raid.dens.common.client.block;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Uses Minecraft's buffered beacon-beam submission path for raid-den beams. */
public final class RaidCrystalBeamRenderer {
    public static final Identifier BEAM_LOCATION = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/entity/raid_den_beam.png");
    public static final Identifier GLOW_LOCATION = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/entity/raid_den_glow.png");
    public static final Identifier ADVENTURE_BEAM_LOCATION = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/entity/raid_adventure_beam.png");
    public static final Identifier ADVENTURE_GLOW_LOCATION = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/entity/raid_adventure_glow.png");

    private RaidCrystalBeamRenderer() {}

    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, Identifier texture,
                              int height, int color, int alpha, float radius) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        RenderType renderType = RenderTypes.entityTranslucentEmissive(texture);
        collector.submitCustomGeometry(poseStack, renderType,
            (pose, consumer) -> addVertices(consumer, pose, radius, height, color, alpha));
        poseStack.popPose();
    }

    private static void addVertices(VertexConsumer consumer, PoseStack.Pose pose, float radius, float height, int color, int alpha) {
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        addQuad(consumer, pose, -radius, radius, 0.0f, 0.0f, height, red, green, blue, alpha);
        addQuad(consumer, pose, 0.0f, 0.0f, -radius, radius, height, red, green, blue, alpha);
    }

    private static void addQuad(VertexConsumer consumer, PoseStack.Pose pose, float x1, float x2, float z1, float z2,
                                float height, int red, int green, int blue, int alpha) {
        float normalX = x1 == x2 ? 1 : 0;
        float normalZ = z1 == z2 ? 1 : 0;
        vertex(consumer, pose, x1, 0, z1, 0, 1, red, green, blue, alpha, normalX, normalZ);
        vertex(consumer, pose, x2, 0, z2, 1, 1, red, green, blue, alpha, normalX, normalZ);
        vertex(consumer, pose, x2, height, z2, 1, 0, red, green, blue, alpha, normalX, normalZ);
        vertex(consumer, pose, x1, height, z1, 0, 0, red, green, blue, alpha, normalX, normalZ);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                               int red, int green, int blue, int alpha, float normalX, float normalZ) {
        consumer.addVertex(pose, x, y, z)
            .setColor(red, green, blue, alpha)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(pose, normalX, 0, normalZ);
    }
}
