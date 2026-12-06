package com.necro.raid.dens.fabric.gametest.mixin;

import com.necro.raid.dens.common.network.packets.RaidChallengePacket;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RaidChallengePacket.class)
public abstract class RaidChallengeProbeMixin {
    @Inject(method = "handleServer", at = @At("HEAD"))
    private void traceChallenge(ServerPlayer player, CallbackInfo callback) {
        System.out.println("[Raid challenge diagnostic] server received challenge for " + player.getName().getString());
    }
}
