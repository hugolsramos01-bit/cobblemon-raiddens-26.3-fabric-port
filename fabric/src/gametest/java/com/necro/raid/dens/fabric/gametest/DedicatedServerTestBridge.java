package com.necro.raid.dens.fabric.gametest;

import net.minecraft.server.MinecraftServer;

/** Test-only server lookup for Fabric's dedicated client GameTest. */
public final class DedicatedServerTestBridge {
    public static volatile MinecraftServer activeServer;
    private DedicatedServerTestBridge() {}
}
