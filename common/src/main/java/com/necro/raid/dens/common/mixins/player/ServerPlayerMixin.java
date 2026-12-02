package com.necro.raid.dens.common.mixins.player;

import com.mojang.serialization.Codec;
import com.mojang.authlib.GameProfile;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.util.IRaidTeleporter;
import com.necro.raid.dens.common.util.RaidUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin extends Player implements IRaidTeleporter {
    @Shadow
    @Final
    public MinecraftServer server;
    @Unique
    private Vec3 crd_homePos;

    @Unique
    private Identifier crd_homeLevel;

    public ServerPlayerMixin(Level level, GameProfile gameProfile) {
        super(level, gameProfile);
    }

    @Override
    public Vec3 crd_getHomePos() {
        if (this.crd_homePos == null || (this.crd_homeLevel != null
            && this.server.getLevel(ResourceKey.create(Registries.DIMENSION, this.crd_homeLevel)) == null))
            return Vec3.atBottomCenterOf(this.server.overworld().getRespawnData().pos());
        return this.crd_homePos;
    }

    @Override
    public void crd_setHomePos(Vec3 homePos) {
        this.crd_homePos = homePos;
    }

    @Override
    public ServerLevel crd_getHomeLevel() {
        if (this.crd_homeLevel == null) return this.server.overworld();
        ServerLevel saved = this.server.getLevel(ResourceKey.create(Registries.DIMENSION, this.crd_homeLevel));
        return saved == null ? this.server.overworld() : saved;
    }

    @Override
    public void crd_setHomeLevel(Identifier homeLevel) {
        this.crd_homeLevel = homeLevel;
    }

    @Override
    public void crd_clearHome() {
        this.crd_homePos = null;
        this.crd_homeLevel = null;
    }

    @Override
    public void crd_returnHome() {
        ServerLevel level = this.crd_getHomeLevel();
        if (level.getServer().isRunning()) {
            RaidUtils.teleportPlayerSafe((ServerPlayer) (Object) this, level, this.crd_getHomePos(), this.getYHeadRot(), this.getXRot());
            this.crd_clearHome();
        }
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void hurtServerInject(ServerLevel level, DamageSource damageSource, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!CobblemonRaidDens.CONFIG.player_invulnerability) return;
        if (!RaidUtils.isRaidDimension(level)) return;
        if (damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        cir.setReturnValue(false);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    public void addAdditionalSaveDataInject(ValueOutput output, CallbackInfo ci) {
        if (this.crd_homePos != null) {
            output.putDouble("crd_pos_x", this.crd_homePos.x());
            output.putDouble("crd_pos_y", this.crd_homePos.y());
            output.putDouble("crd_pos_z", this.crd_homePos.z());
        }

        if (this.crd_homeLevel != null) {
            output.putString("crd_level", this.crd_homeLevel.toString());
        }

        if (this.crd_homePos != null && this.crd_homeLevel != null && RaidUtils.isRaidDimension(this.level())) {
            ValueOutput.TypedOutputList<Double> pos = output.list("Pos", Codec.DOUBLE);
            pos.add(this.crd_homePos.x());
            pos.add(this.crd_homePos.y());
            pos.add(this.crd_homePos.z());
            output.putString("Dimension", this.crd_homeLevel.toString());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    public void readAdditionalSaveDataInject(ValueInput input, CallbackInfo ci) {
        if (input.read("crd_pos_x", Codec.DOUBLE).isPresent()) {
            double x = input.getDoubleOr("crd_pos_x", 0.0D);
            double y = input.getDoubleOr("crd_pos_y", 0.0D);
            double z = input.getDoubleOr("crd_pos_z", 0.0D);
            this.crd_homePos = new Vec3(x, y, z);
        }

        if (input.getString("crd_level").isPresent()) {
            this.crd_homeLevel = Identifier.parse(input.getStringOr("crd_level", ""));
        }
    }
}
