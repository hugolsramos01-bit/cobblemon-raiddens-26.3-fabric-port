package com.necro.raid.dens.fabric.gametest.mixin;

import com.cobblemon.mod.fabric.CobblemonFabric;
import com.necro.raid.dens.fabric.gametest.DedicatedServerTestBridge;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CobblemonFabric.class, remap = false)
public abstract class CobblemonServerBridgeMixin {
    @Inject(method = "server", at = @At("RETURN"), cancellable = true, remap = false)
    private void raidGametest$dedicatedServer(CallbackInfoReturnable<MinecraftServer> cir) {
        if (cir.getReturnValue() == null && DedicatedServerTestBridge.activeServer != null)
            cir.setReturnValue(DedicatedServerTestBridge.activeServer);
    }
}
