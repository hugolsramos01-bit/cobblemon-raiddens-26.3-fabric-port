package com.necro.raid.dens.common.mixins.client;

import com.cobblemon.mod.common.client.render.models.blockbench.pokemon.PokemonRenderState;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.CobblemonRaidDensClient;
import com.necro.raid.dens.common.util.IRaidAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(com.cobblemon.mod.common.client.render.pokemon.PokemonRenderer.class)
public abstract class PokemonRendererMixin extends EntityRenderer<PokemonEntity, PokemonRenderState> {
    @Unique
    private static final Identifier CRD_TEXTURE = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "textures/gui/raid/health_bar.png");

    protected PokemonRendererMixin(EntityRendererProvider.Context context) {
        super(context);
    }

    @Inject(method = "submit(Lcom/cobblemon/mod/common/client/render/models/blockbench/pokemon/PokemonRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("TAIL"), remap = false)
    private void crd_submitHealthBar(PokemonRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        PokemonEntity entity = state.getPokemonEntity();
        if (entity == null || !this.crd_shouldRenderHpBar(entity)) return;

        Minecraft minecraft = Minecraft.getInstance();
        double distance = minecraft.getEntityRenderDispatcher().distanceToSqr(entity);
        if (distance > 4096.0) return;

        double scale = Math.min(1.5, Math.max(0.65, remap(distance, -16.0, 96.0)));
        double normalizedScale = remap(scale, 0.65, 1.5);
        double sizeScale = Mth.lerp(normalizedScale, 0.5, 1.0);
        double offsetScale = normalizedScale;
        double entityHeight = entity.getBoundingBox().getYsize() + 0.5;
        poseStack.pushPose();
        poseStack.translate(0.0, entityHeight, 0.0);
        poseStack.rotate(camera.orientation);
        poseStack.translate(0.0, offsetScale / 2.0, -(scale + offsetScale));
        poseStack.scale((float) (0.02 * sizeScale), (float) (-0.02 * sizeScale), (float) sizeScale);

        float healthRatio = entity.getPokemon().getCurrentHealth() / (float) entity.getPokemon().getMaxHealth();
        healthRatio = Mth.clamp(healthRatio, 0.0F, 1.0F);
        Component label = Component.literal(String.format("%d%%", Math.round(healthRatio * 100.0F)));
        this.crd_submitBar(collector, poseStack, healthRatio);
        float textX = -minecraft.font.width(label) / 2.0F;
        collector.submitText(poseStack, textX, -16.0F, label.getVisualOrderText(), false, DisplayMode.NORMAL, 0x00F000F0, 0xFFFFFFFF, 0, 0);
        poseStack.popPose();
    }

    @Unique
    private boolean crd_shouldRenderHpBar(PokemonEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null
            && CobblemonRaidDensClient.CLIENT_CONFIG.enable_health_bars
            && !minecraft.player.getUUID().equals(entity.getOwnerUUID())
            && ((IRaidAccessor) entity).crd_shouldRenderHpBar()
            && !((IRaidAccessor) entity).crd_isRaidBoss();
    }

    @Unique
    private void crd_submitBar(SubmitNodeCollector collector, PoseStack poseStack, float healthRatio) {
        float width = 102.0F;
        float halfWidth = width / 2.0F;
        float y0 = -18.0F;
        float y1 = -6.0F;
        float filledX = -halfWidth + width * healthRatio;
        RenderType renderType = RenderTypes.entityTranslucent(CRD_TEXTURE);
        collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
            crd_vertex(consumer, pose, -halfWidth, y0, -0.003F, 0, 0);
            crd_vertex(consumer, pose, -halfWidth, y1, -0.003F, 0, 0.5F);
            crd_vertex(consumer, pose, halfWidth, y1, -0.003F, 1, 0.5F);
            crd_vertex(consumer, pose, halfWidth, y0, -0.003F, 1, 0);
            crd_vertex(consumer, pose, -halfWidth, y0, -0.002F, 0, 0.5F);
            crd_vertex(consumer, pose, -halfWidth, y1, -0.002F, 0, 1);
            crd_vertex(consumer, pose, filledX, y1, -0.002F, healthRatio, 1);
            crd_vertex(consumer, pose, filledX, y0, -0.002F, healthRatio, 0.5F);
        });
    }

    @Unique
    private static void crd_vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setUv(u, v).setColor(-1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0x00F000F0).setNormal(pose, 0, 1, 0);
    }

    @Unique
    private static double remap(double value, double start, double end) {
        return Mth.clamp((value - start) / (end - start), 0.0, 1.0);
    }
}
