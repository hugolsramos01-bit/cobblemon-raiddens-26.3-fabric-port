package com.necro.raid.dens.fabric.gametest;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import com.necro.raid.dens.common.blocks.ModBlocks;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.dimensions.ModDimensions;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Opt-in client-to-dedicated-server check of a generated den's interaction. */
@SuppressWarnings("UnstableApiUsage")
final class RaidCrystalNetworkClientTest {
    static void verify(ClientGameTestContext context) {
        verifyCase(context, false, false);
        verifyCase(context, false, true);
        verifyCase(context, true, false);
    }

    private static void verifyCase(ClientGameTestContext context, boolean keyRequired, boolean heldItem) {
        var properties = new java.util.Properties();
        properties.setProperty("online-mode", "false");
        properties.setProperty("server-ip", "127.0.0.1");
        properties.setProperty("max-players", "1");
        properties.setProperty("spawn-protection", "0");
        properties.setProperty("level-name", "crystal-client-test-" + java.util.UUID.randomUUID());
        try (var socket = new java.net.ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            properties.setProperty("server-port", Integer.toString(socket.getLocalPort()));
        } catch (java.io.IOException e) {
            throw new AssertionError("Could not reserve loopback test port", e);
        }
        try (var dedicated = context.worldBuilder().createServer(properties)) {
            DedicatedServerTestBridge.activeServer = dedicated.computeOnServer(server -> server);
            try (var connection = dedicated.connect()) {
                context.waitFor(client -> client.player != null && client.level != null, 400);
                BlockPos pos = dedicated.computeOnServer(server -> {
                    ((com.necro.raid.dens.common.config.TierOneConfig)
                        com.necro.raid.dens.common.CobblemonRaidDens.TIER_CONFIG.get(
                            com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE)).requires_key = keyRequired;
                    var player = connection.getServerPlayer();
                    player.setGameMode(GameType.SURVIVAL);
                    player.level().setBlock(new BlockPos(0, 99, 0), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                    player.teleportTo(0.5, 100, 0.5);
                    player.getInventory().clearContent();
                    if (heldItem) player.setItemInHand(InteractionHand.MAIN_HAND,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
                    var party = PlayerExtensionsKt.party(player);
                    party.clearParty();
                    party.add(PokemonProperties.Companion.parse("bulbasaur level=10").create());
                    var at = player.blockPosition().offset(0, 0, 2);
                    player.level().setBlock(at.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                        "crd dens " + at.getX() + " " + at.getY() + " " + at.getZ()
                            + " boss cobblemonraiddens:zubat");
                    return at;
                });
                context.waitFor(client -> client.level != null
                    && client.level.getBlockState(pos).is(ModBlocks.RAID_CRYSTAL_BLOCK.value()), 600);
                if (heldItem) context.waitFor(client -> client.player != null
                    && client.player.getMainHandItem().is(net.minecraft.world.item.Items.STICK), 400);
                boolean ready = dedicated.computeOnServer(server -> {
                    var entity = server.overworld().getBlockEntity(pos);
                    return entity instanceof RaidCrystalBlockEntity crystal && crystal.getRaidBoss() != null;
                });
                if (!ready) throw new AssertionError("Generated Zubat den has no resolved raid boss");
                context.runOnClient(client -> {
                    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
                    var result = client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
                    System.out.println("[Crystal network diagnostic] client result=" + result + " position=" + pos
                        + " player=" + client.player.position());
                });
                connection.waitForServerboundPackets();
                context.waitTicks(100);
                String diagnostics = dedicated.computeOnServer(server -> {
                    var crystal = (RaidCrystalBlockEntity) server.overworld().getBlockEntity(pos);
                    var player = connection.getServerPlayer();
                    return "[Crystal network diagnostic] playerDimension=" + player.level().dimension()
                        + " state=" + crystal.getBlockState() + " boss=" + crystal.getRaidBoss()
                        + " inProgress=" + crystal.isInProgress() + " idle=" + crystal.isIdle()
                        + " activeSessions=" + com.necro.raid.dens.common.raids.helpers.RaidHelper.ACTIVE_RAIDS.size();
                });
                System.out.println(diagnostics);
                if (keyRequired) {
                    boolean notStarted = dedicated.computeOnServer(server -> {
                        var crystal = (RaidCrystalBlockEntity) server.overworld().getBlockEntity(pos);
                        return !crystal.isInProgress()
                            && !com.necro.raid.dens.common.raids.helpers.RaidHelper.ACTIVE_RAIDS.containsKey(crystal.getUuid());
                    });
                    if (!notStarted) throw new AssertionError("Empty hand bypassed the required raid key");
                    dedicated.runOnServer(server -> {
                        connection.getServerPlayer().setItemInHand(InteractionHand.MAIN_HAND,
                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
                        connection.getServerPlayer().containerMenu.broadcastChanges();
                    });
                    context.waitFor(client -> client.player != null && client.player.getMainHandItem()
                        .is(net.minecraft.world.item.Items.STICK), 400);
                    context.runOnClient(client -> client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
                    connection.waitForServerboundPackets();
                    context.waitTicks(20);
                    if (dedicated.computeOnServer(server -> ((RaidCrystalBlockEntity)
                        server.overworld().getBlockEntity(pos)).isInProgress()))
                        throw new AssertionError("Unrelated item bypassed the required raid key");
                    dedicated.runOnServer(server -> {
                        var key = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
                        key.set(com.necro.raid.dens.common.components.ModComponents.RAID_DEN_KEY.value(), true);
                        connection.getServerPlayer().setItemInHand(InteractionHand.MAIN_HAND, key);
                        connection.getServerPlayer().containerMenu.broadcastChanges();
                    });
                    context.waitFor(client -> client.player != null && client.player.getMainHandItem()
                        .getOrDefault(com.necro.raid.dens.common.components.ModComponents.RAID_DEN_KEY.value(), false), 400);
                    context.runOnClient(client -> client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
                    connection.waitForServerboundPackets();
                }
                context.waitFor(client -> client.level != null
                    && client.level.dimension().equals(ModDimensions.RAID_DIMENSION), 1200);
                if (keyRequired) {
                    boolean consumed = dedicated.computeOnServer(server -> connection.getServerPlayer().getMainHandItem().isEmpty());
                    if (!consumed) throw new AssertionError("Successful raid did not consume its required key");
                }
                if (heldItem && !dedicated.computeOnServer(server -> connection.getServerPlayer().getMainHandItem()
                    .is(net.minecraft.world.item.Items.STICK)))
                    throw new AssertionError("Key-free raid consumed an unrelated held item");
                System.out.println("[Raid Dens client test] generated Zubat den opened via client/server interaction, keyRequired=" + keyRequired + ", heldItem=" + heldItem);
            } finally {
                ((com.necro.raid.dens.common.config.TierOneConfig)
                    com.necro.raid.dens.common.CobblemonRaidDens.TIER_CONFIG.get(
                        com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE)).requires_key = false;
                DedicatedServerTestBridge.activeServer = null;
            }
        }
    }
}
