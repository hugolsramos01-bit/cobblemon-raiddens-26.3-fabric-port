package com.necro.raid.dens.fabric.gametest;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidResetContext;
import com.necro.raid.dens.common.data.raid.RaidSyncContext;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.common.items.item.RaidShardItem;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.RaidState;
import com.necro.raid.dens.common.blocks.ModBlocks;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.gametest.framework.GameTestHelper;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class RaidDensPortGameTests implements CustomTestMethodInvoker {
    @GameTest(maxTicks = 100)
    public void pendingRecoveryIndexCannotBeAllocated(GameTestHelper helper) throws Exception {
        var type = com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.class;
        var reservedField = type.getDeclaredField("RECOVERY_RESERVED");
        reservedField.setAccessible(true);
        @SuppressWarnings("unchecked")
        var reserved = (java.util.Set<Integer>) reservedField.get(null);
        var saved = new java.util.HashSet<>(reserved);
        int oldCap = CobblemonRaidDens.CONFIG.raid_cap;
        var next = type.getDeclaredMethod("getNextIndex");
        var random = type.getDeclaredMethod("getRandomIndex", net.minecraft.util.RandomSource.class);
        next.setAccessible(true);
        random.setAccessible(true);
        try {
            CobblemonRaidDens.CONFIG.raid_cap = 1;
            reserved.clear();
            helper.assertTrue((int) next.invoke(null) == 0, "Test requires an unused first region");
            reserved.add(0);
            helper.assertTrue((int) next.invoke(null) == -1, "Spiral allocation must skip pending recovery");
            helper.assertTrue((int) random.invoke(null, net.minecraft.util.RandomSource.create(42)) == -1,
                "Random allocation must skip pending recovery");
            reserved.remove(0);
            helper.assertTrue((int) next.invoke(null) == 0, "Cleaned region must become available again");
        } finally {
            CobblemonRaidDens.CONFIG.raid_cap = oldCap;
            reserved.clear();
            reserved.addAll(saved);
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void missingReturnDimensionUsesOverworldSpawn(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var teleporter = (com.necro.raid.dens.common.util.IRaidTeleporter) player;
        teleporter.crd_setHomePos(new net.minecraft.world.phys.Vec3(9999, 100, 9999));
        teleporter.crd_setHomeLevel(Identifier.parse("cobblemonraiddens:missing_test_dimension"));
        helper.assertTrue(teleporter.crd_getHomeLevel() == helper.getLevel().getServer().overworld(),
            "Missing return dimension must use overworld");
        helper.assertTrue(teleporter.crd_getHomePos().equals(net.minecraft.world.phys.Vec3.atBottomCenterOf(
                helper.getLevel().getServer().overworld().getRespawnData().pos())),
            "Missing return dimension must use overworld spawn rather than coordinates from another dimension");
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void recoverableRegionRecordPersistsAndClears(GameTestHelper helper) {
        var previous = RaidHelper.INSTANCE;
        var rewards = new java.util.HashMap<>(RaidHelper.REWARD_QUEUE);
        var raid = UUID.randomUUID();
        try {
            RaidHelper.INSTANCE = RaidHelper.create();
            RaidHelper.INSTANCE.setDirty(false);
            RaidHelper.trackRegion(raid, 123);
            helper.assertTrue(RaidHelper.INSTANCE.isDirty(), "Registering a region must mark saved data dirty");
            var tag = RaidHelper.INSTANCE.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess());
            var records = tag.getListOrEmpty("recoverable_regions");
            helper.assertTrue(records.size() == 1, "Region record must be serialized");
            RaidHelper.INSTANCE = RaidHelper.load(tag, helper.getLevel().registryAccess());
            RaidHelper.INSTANCE.setDirty(false);
            RaidHelper.forgetRegion(raid);
            helper.assertTrue(RaidHelper.INSTANCE.isDirty(), "Removing a region must mark saved data dirty");
            var after = RaidHelper.INSTANCE.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess());
            helper.assertTrue(after.getListOrEmpty("recoverable_regions").isEmpty(), "Removed region must not be serialized");
        } finally {
            RaidHelper.INSTANCE = previous;
            RaidHelper.REWARD_QUEUE.clear();
            RaidHelper.REWARD_QUEUE.putAll(rewards);
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void failedRaidStartReleasesSession(GameTestHelper helper) throws Exception {
        var player = helper.makeMockServerPlayerInLevel();
        helper.setBlock(0, 1, 0, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState());
        var crystal = (RaidCrystalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        var session = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), crystal.getUuid(),
            createDeterministicTestBoss("gametest_failed_start"));
        RaidHelper.ACTIVE_RAIDS.put(crystal.getUuid(), session);
        var previous = com.necro.raid.dens.common.network.RaidDenNetworkMessages.JOIN_RAID;
        com.necro.raid.dens.common.network.RaidDenNetworkMessages.JOIN_RAID = (p, joining) -> {};
        try {
            var method = RaidCrystalBlock.class.getDeclaredMethod("failRaidStart", net.minecraft.server.level.ServerPlayer.class,
                RaidCrystalBlockEntity.class);
            method.setAccessible(true);
            method.invoke(ModBlocks.RAID_CRYSTAL_BLOCK.value(), player, crystal);
            helper.assertTrue(!RaidHelper.ACTIVE_RAIDS.containsKey(crystal.getUuid()),
                "Failed startup must remove the active session");
            helper.assertTrue(session.isFinished(), "Failed startup must stop the session");
            helper.assertTrue(!RaidHelper.hasRaidState(crystal.getUuid()), "Canceled startup must not mark the den cleared");
        } finally {
            com.necro.raid.dens.common.network.RaidDenNetworkMessages.JOIN_RAID = previous;
            RaidHelper.ACTIVE_RAIDS.remove(crystal.getUuid());
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void disconnectRemovesHostPendingRequest(GameTestHelper helper) {
        var host = helper.makeMockServerPlayerInLevel();
        var guest = helper.makeMockServerPlayerInLevel();
        helper.setBlock(0, 1, 0, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState());
        var crystal = (RaidCrystalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        RaidHelper.initRequest(host, crystal);
        RaidHelper.addRequest(host, guest);
        var key = new ItemStack(net.minecraft.world.item.Items.DIAMOND);
        guest.getInventory().clearContent();
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.addToQueue(guest, key, crystal.getUuid());
        try {
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.onPlayerDisconnect(guest);
            helper.assertTrue(!com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.isInQueue(guest),
                "Disconnect must remove the join request");
            helper.assertTrue(guest.getInventory().contains(key), "Disconnect must refund the key");
            helper.assertTrue(RaidHelper.getRequest(host).getPlayer(guest.getName().getString()) == null,
                "Disconnect must remove the host's pending reference");
        } finally {
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.removeFromQueue(guest, false);
            RaidHelper.removeRequests(host.getUUID());
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void joinKeyRefundRespectsCreativeMode(GameTestHelper helper) throws Exception {
        var host = helper.makeMockServerPlayerInLevel();
        var guest = helper.makeMockServerPlayerInLevel();
        helper.setBlock(0, 1, 0, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState());
        var crystal = (RaidCrystalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        var session = new com.necro.raid.dens.common.raids.RaidSession(host.getUUID(), crystal.getUuid(),
            createDeterministicTestBoss("gametest_key_modes"));
        RaidHelper.ACTIVE_RAIDS.put(crystal.getUuid(), session);
        RaidHelper.initRequest(host, crystal);
        var previous = com.necro.raid.dens.common.network.RaidDenNetworkMessages.REQUEST_PACKET;
        var emitted = new java.util.concurrent.atomic.AtomicReference<UUID>();
        com.necro.raid.dens.common.network.RaidDenNetworkMessages.REQUEST_PACKET = (recipient, name, id) -> emitted.set(id);
        try {
            var method = RaidCrystalBlock.class.getDeclaredMethod("requestJoinRaid", net.minecraft.world.entity.player.Player.class,
                RaidCrystalBlockEntity.class, ItemStack.class);
            method.setAccessible(true);
            for (var mode : new net.minecraft.world.level.GameType[]{net.minecraft.world.level.GameType.SURVIVAL,
                    net.minecraft.world.level.GameType.CREATIVE}) {
                guest.setGameMode(mode);
                guest.getInventory().clearContent();
                var key = new ItemStack(net.minecraft.world.item.Items.DIAMOND);
                guest.getInventory().setItem(0, key);
                emitted.set(null);
                helper.assertTrue((boolean) method.invoke(ModBlocks.RAID_CRYSTAL_BLOCK.value(), guest, crystal, key),
                    "Request should reach the host");
                helper.assertTrue(emitted.get() != null && emitted.get().equals(
                    com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.getRequestId(guest)),
                    "The host notification must contain the queued request ID");
                key.consume(1, guest);
                com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.removeFromQueue(guest, true);
                int count = 0;
                for (int i = 0; i < guest.getInventory().getContainerSize(); i++) {
                    var stack = guest.getInventory().getItem(i);
                    if (stack.is(net.minecraft.world.item.Items.DIAMOND)) count += stack.getCount();
                }
                helper.assertTrue(count == 1, "Refund must retain exactly one key in " + mode);
            }
        } finally {
            com.necro.raid.dens.common.network.RaidDenNetworkMessages.REQUEST_PACKET = previous;
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.removeFromQueue(guest, false);
            RaidHelper.removeRequests(host.getUUID());
            RaidHelper.ACTIVE_RAIDS.remove(crystal.getUuid());
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void serializedJoinDenialRefundsOnlyOnce(GameTestHelper helper) {
        var host = helper.makeMockServerPlayerInLevel();
        var guest = helper.makeMockServerPlayerInLevel();
        helper.setBlock(0, 1, 0, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState());
        var crystal = (RaidCrystalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        RaidHelper.initRequest(host, crystal);
        RaidHelper.addRequest(host, guest);
        var key = new ItemStack(net.minecraft.world.item.Items.DIAMOND);
        guest.getInventory().clearContent();
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.addToQueue(guest, key, crystal.getUuid());
        var id = com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.getRequestId(guest);
        var first = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        var second = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            new com.necro.raid.dens.common.network.packets.RequestPacket(guest.getName().getString(), id).write(first);
            var request = com.necro.raid.dens.common.network.packets.RequestPacket.read(first);
            new com.necro.raid.dens.common.network.packets.RequestResponsePacket(false, request.player(), request.requestId()).write(second);
            var response = com.necro.raid.dens.common.network.packets.RequestResponsePacket.read(second);
            response.handleServer(host);
            response.handleServer(host);
            helper.assertTrue(!com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.isInQueue(guest),
                "Denied request must leave the queue");
            int count = 0;
            for (int i = 0; i < guest.getInventory().getContainerSize(); i++) {
                var stack = guest.getInventory().getItem(i);
                if (stack.is(net.minecraft.world.item.Items.DIAMOND)) count += stack.getCount();
            }
            helper.assertTrue(count == 1, "Denial must return exactly one key, including on replay");
            helper.assertTrue(RaidHelper.getRequest(host).getPlayer(guest.getName().getString()) == null,
                "Denied request must leave the host's pending list");
        } finally {
            first.release();
            second.release();
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.removeFromQueue(guest, false);
            RaidHelper.removeRequests(host.getUUID());
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void requestPacketCodecsPreserveRequestIdentity(GameTestHelper helper) {
        var id = UUID.randomUUID();
        var outbound = new com.necro.raid.dens.common.network.packets.RequestPacket("TestPlayer", id);
        var inbound = new com.necro.raid.dens.common.network.packets.RequestResponsePacket(true, "TestPlayer", id);
        var first = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        var second = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            outbound.write(first);
            inbound.write(second);
            helper.assertTrue(outbound.equals(com.necro.raid.dens.common.network.packets.RequestPacket.read(first)),
                "Request packet must preserve player and request ID");
            helper.assertTrue(inbound.equals(com.necro.raid.dens.common.network.packets.RequestResponsePacket.read(second)),
                "Response packet must preserve choice, player and request ID");
        } finally {
            first.release();
            second.release();
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void oldResponseDoesNotCancelNewRequestToSameRaid(GameTestHelper helper) {
        var host = helper.makeMockServerPlayerInLevel();
        var guest = helper.makeMockServerPlayerInLevel();
        helper.setBlock(0, 1, 0, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState());
        var crystal = (RaidCrystalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        RaidHelper.initRequest(host, crystal);
        RaidHelper.addRequest(host, guest);
        var key = new ItemStack(net.minecraft.world.item.Items.DIAMOND);
        guest.getInventory().clearContent();
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.addToQueue(guest, key, crystal.getUuid());
        var old = new com.necro.raid.dens.common.network.packets.RequestResponsePacket(false, guest.getName().getString(),
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.getRequestId(guest));
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.removeFromQueue(guest, false);
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.addToQueue(guest, key, crystal.getUuid());
        RaidHelper.addRequest(host, guest);
        try {
            old.handleServer(host);
            helper.assertTrue(com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.isInQueue(guest),
                "An old response must not cancel a newer request to the same raid");
        } finally {
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.removeFromQueue(guest, false);
            RaidHelper.removeRequests(host.getUUID());
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void acceptanceAfterRaidClosedRefundsKey(GameTestHelper helper) {
        var host = helper.makeMockServerPlayerInLevel();
        var guest = helper.makeMockServerPlayerInLevel();
        helper.setBlock(0, 1, 0, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState());
        var crystal = (RaidCrystalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        RaidHelper.initRequest(host, crystal);
        RaidHelper.addRequest(host, guest);
        var key = new ItemStack(net.minecraft.world.item.Items.DIAMOND);
        guest.getInventory().clearContent();
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.addToQueue(guest, key, crystal.getUuid());
        try {
            new com.necro.raid.dens.common.network.packets.RequestResponsePacket(true, guest.getName().getString(),
                com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.getRequestId(guest)).handleServer(host);
            helper.assertTrue(!com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.isInQueue(guest), "Closed raid must release the request");
            helper.assertTrue(guest.getInventory().contains(key), "Closed raid must return the key");
            helper.assertTrue(RaidHelper.getRequest(host).getPlayer(guest.getName().getString()) == null,
                "Closed raid must remove its stale host reference");
        } finally {
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.removeFromQueue(guest, false);
            RaidHelper.removeRequests(host.getUUID());
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void staleHostResponseDoesNotCancelNewRequest(GameTestHelper helper) {
        var host = helper.makeMockServerPlayerInLevel();
        var guest = helper.makeMockServerPlayerInLevel();
        var state = ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState();
        helper.setBlock(0, 1, 0, state);
        var crystal = (RaidCrystalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        RaidHelper.initRequest(host, crystal);
        RaidHelper.addRequest(host, guest);
        var key = new ItemStack(net.minecraft.world.item.Items.DIAMOND);
        guest.getInventory().clearContent();
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.addToQueue(guest, key, UUID.randomUUID());
        try {
            new com.necro.raid.dens.common.network.packets.RequestResponsePacket(false, guest.getName().getString(),
                com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.getRequestId(guest)).handleServer(host);
            helper.assertTrue(com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.isInQueue(guest),
                "A stale host must not cancel a request for a different raid");
            helper.assertTrue(!guest.getInventory().contains(key), "A stale host must not refund a different request");
        } finally {
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.removeFromQueue(guest, false);
            RaidHelper.removeRequests(host.getUUID());
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void joinRefundDropsKeyWhenInventoryFull(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.snapTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            inventory.setItem(i, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
        var key = new ItemStack(net.minecraft.world.item.Items.NETHER_STAR);
        var request = new com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.JoinRequest(player, key);
        request.refundItem();
        request.refundItem();
        var drops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            player.getBoundingBox().inflate(4), entity -> entity.getItem().is(net.minecraft.world.item.Items.NETHER_STAR));
        helper.assertTrue(drops.size() == 1 && drops.getFirst().getItem().getCount() == 1,
            "A full inventory must drop the refunded key exactly once");
        drops.forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void expiredJoinRequestRefundsKey(GameTestHelper helper) throws Exception {
        var player = helper.makeMockServerPlayerInLevel();
        var host = helper.makeMockServerPlayerInLevel();
        helper.setBlock(0, 1, 0, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState());
        var crystal = (RaidCrystalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        RaidHelper.initRequest(host, crystal);
        RaidHelper.addRequest(host, player);
        player.getInventory().clearContent();
        var key = new ItemStack(net.minecraft.world.item.Items.DIAMOND);
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.addToQueue(player, key);
        try {
            var field = com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.class.getDeclaredField("JOIN_QUEUE");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            var queue = (java.util.Map<net.minecraft.world.entity.player.Player,
                com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.JoinRequest>) field.get(null);
            var request = queue.get(player);
            for (int i = 0; i < 1200; i++) helper.assertTrue(request.tick(), "Request expired too early");
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.serverTick();
            helper.assertTrue(!com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.isInQueue(player), "Expired request must leave the queue");
            helper.assertTrue(player.getInventory().contains(key), "Expired request must return the consumed key");
            helper.assertTrue(RaidHelper.getRequest(host).getPlayer(player.getName().getString()) == null,
                "Expired request must leave the host's pending list");
        } finally {
            com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.removeFromQueue(player, false);
            RaidHelper.removeRequests(host.getUUID());
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void closedRaidQueueMarksSavedDataDirty(GameTestHelper helper) {
        var previous = RaidHelper.INSTANCE;
        var isolated = RaidHelper.create();
        var raidId = UUID.randomUUID();
        var rewards = new java.util.HashMap<>(RaidHelper.REWARD_QUEUE);
        try {
            RaidHelper.INSTANCE = isolated;
            var session = new com.necro.raid.dens.common.raids.RaidSession(null, raidId,
                createDeterministicTestBoss("gametest_close_persistence"));
            RaidHelper.ACTIVE_RAIDS.put(raidId, session);
            isolated.setDirty(false);
            RaidHelper.closeRaid(raidId, RaidState.FAILED, helper.getLevel());
            helper.assertTrue(isolated.isDirty(), "Queuing a closed raid must mark saved data dirty");
            var saved = isolated.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess());
            var restored = RaidHelper.load(saved, helper.getLevel().registryAccess());
            RaidHelper.INSTANCE = restored;
            helper.assertTrue(RaidHelper.hasRaidState(raidId), "A closed raid must survive saved-data reload");
            restored.setDirty(false);
            helper.assertTrue(RaidHelper.getRaidState(raidId) == RaidState.FAILED, "The failure state must survive reload");
            helper.assertTrue(restored.isDirty(), "Consuming a closed raid must mark saved data dirty");
        } finally {
            RaidHelper.ACTIVE_RAIDS.remove(raidId);
            RaidHelper.INSTANCE = previous;
            RaidHelper.REWARD_QUEUE.clear();
            RaidHelper.REWARD_QUEUE.putAll(rewards);
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void forceClearClosesStartedSession(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        var boss = createDeterministicTestBoss("gametest_forceclear_session");
        var raidId = UUID.randomUUID();
        var pos = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        var session = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId, boss, pos, level);
        RaidHelper.ACTIVE_RAIDS.put(raidId, session);
        session.addPlayer(player);
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.addParticipant(player, raidId, true, false);
        session.start(level.getServer());
        var invoked = new java.util.concurrent.atomic.AtomicBoolean();
        helper.succeedWhen(() -> {
            session.tick();
            if (!invoked.get()) {
                var active = session.getActive();
                helper.assertTrue(active != null, "Waiting for the scheduled boss instance");
                try {
                    int result = level.getServer().getCommands().getDispatcher().execute(
                        "crd forceclear", level.getServer().createCommandSourceStack().withEntity(player));
                    helper.assertTrue(result == 1, "Force-clear must accept the active participant");
                    invoked.set(true);
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                    throw new AssertionError("Command failed", e);
                }
            }
            helper.assertTrue(session.isFinished(), "Session must finish after the instance ends");
            helper.assertTrue(session.getRaidState() == RaidState.SUCCESS, "Session must finish successfully");
            helper.assertTrue(!RaidHelper.ACTIVE_RAIDS.containsKey(raidId), "Completed raid must leave active registry");
            helper.assertTrue(com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.getParticipant(player) == null,
                "Completed raid must release its participant");
        });
    }

    @GameTest(maxTicks = 400)
    public void forceClearStopsActiveBattle(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        var party = com.cobblemon.mod.common.util.PlayerExtensionsKt.party(player);
        party.clearParty();
        var lead = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("pikachu level=30").create();
        party.add(lead);
        var boss = createDeterministicTestBoss("gametest_forceclear");
        boss.setBattleFormat(com.necro.raid.dens.common.data.raid.RaidBattleFormat.RAID);
        var raidId = UUID.randomUUID();
        var pos = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        var session = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId, boss, pos, level);
        RaidHelper.ACTIVE_RAIDS.put(raidId, session);
        session.addPlayer(player);
        com.necro.raid.dens.common.raids.helpers.RaidJoinHelper.addParticipant(player, raidId, true, false);
        var entity = boss.getBossEntity(level, session.raidSync());
        ((com.necro.raid.dens.common.util.IRaidAccessor) entity).crd_setRaidId(raidId);
        entity.snapTo(pos);
        level.addFreshEntity(entity);
        var active = new com.necro.raid.dens.common.raids.RaidInstance(session, entity, true, false);
        session.setActiveRaid(active);
        active.addPlayer(player);
        var start = com.necro.raid.dens.common.raids.RaidBuilder.build(player, entity, lead.getUuid(), boss, boss);
        if (!(start instanceof com.cobblemon.mod.common.battles.SuccessfulBattleStart success))
            throw new AssertionError("Could not start raid battle: " + start);
        var battle = success.getBattle();
        active.addBattle(player, battle);
        var source = level.getServer().createCommandSourceStack().withEntity(player);
        int result = level.getServer().getCommands().getDispatcher().execute("crd forceclear", source);
        helper.assertTrue(result == 1, "Force-clear must accept an active participant");
        helper.assertTrue(active.getRaidState() == RaidState.SUCCESS && battle.getEnded(),
            "Force-clear must finish the instance successfully and stop its battle");
        session.stopRaid(false);
        helper.assertTrue(!RaidHelper.ACTIVE_RAIDS.containsKey(raidId), "Test session must be cleaned up");
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void forceClearCommandAllowsConsoleTarget(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        var root = server.getCommands().getDispatcher().getRoot();
        var crd = root.getChild("crd");
        var forceClear = crd.getChild("forceclear");
        var console = server.createCommandSourceStack();
        helper.assertTrue(forceClear.canUse(console),
            "Console must be able to access forceclear when specifying a player");
        helper.assertTrue(forceClear.getChild("player").canUse(console),
            "Console must be able to access the player argument");
        helper.assertTrue(server.getCommands().getDispatcher().execute("crd forceclear", console) == 0,
            "Console without a target must safely report no action");
        var player = helper.makeMockServerPlayerInLevel();
        helper.assertTrue(!forceClear.canUse(player.createCommandSourceStack()),
            "An ordinary player must not gain access to forceclear");
        helper.succeed();
    }

    @GameTest(maxTicks = 20000)
    public void serializedRewardReloadsAndCanBeClaimed(GameTestHelper helper) {
        if (!Boolean.getBoolean("raiddens.test.rewardPersistence")) {
            System.out.println("[Raid Dens GameTest] SKIP reward reload: run isolated with -Draiddens.test.rewardPersistence=true");
            helper.succeed();
            return;
        }
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var registry = com.necro.raid.dens.common.registry.CustomRaidRegistries.RAID_REGISTRY;
        if (registry.getAll().isEmpty()) throw new AssertionError("No registered boss for persistence test");
        var bossFuture = registry.requestRaidBoss(registry.getAll().getFirst());
        var originalQueue = new java.util.HashMap<>(RaidHelper.REWARD_QUEUE);
        var stage = new java.util.concurrent.atomic.AtomicInteger();
        var rewardId = new java.util.concurrent.atomic.AtomicReference<UUID>();
        helper.succeedWhen(() -> {
            if (stage.get() == 0) {
                helper.assertTrue(bossFuture.isDone(), "Waiting for the registered raid boss");
                var boss = bossFuture.join().orElseThrow(() -> new AssertionError("Registered boss did not load"));
                var reward = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("snorlax level=20").create();
                rewardId.set(reward.getUuid());
                var handler = new com.necro.raid.dens.common.raids.rewards.RewardHandler(boss, player.getUUID(), reward, true, 1.0F);
                RaidHelper.REWARD_QUEUE.put(player.getUUID(), handler);
                var saved = RaidHelper.INSTANCE.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess());
                RaidHelper.load(saved, helper.getLevel().registryAccess());
                helper.assertTrue(RaidHelper.REWARD_QUEUE.containsKey(player.getUUID()), "Saved reward did not reload");
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(com.cobblemon.mod.common.CobblemonItems.POKE_BALL));
                new com.necro.raid.dens.common.network.packets.RewardResponsePacket(true).handleServer(player);
                stage.set(1);
            }
            helper.assertTrue(!RaidHelper.REWARD_QUEUE.containsKey(player.getUUID()), "Waiting for restored reward claim");
            boolean stored = java.util.stream.StreamSupport.stream(
                    com.cobblemon.mod.common.util.PlayerExtensionsKt.pc(player).spliterator(), false)
                .anyMatch(pokemon -> pokemon.getUuid().equals(rewardId.get())
                    && player.getUUID().toString().equals(pokemon.getOriginalTrainer()));
            RaidHelper.REWARD_QUEUE.clear();
            RaidHelper.REWARD_QUEUE.putAll(originalQueue);
            helper.assertTrue(stored, "Restored reward must be stored with the correct trainer");
        });
    }

    @GameTest(maxTicks = 20000)
    public void rewardQueueMutationsMarkSavedDataDirty(GameTestHelper helper) {
        if (!Boolean.getBoolean("raiddens.test.rewardPersistence")) {
            System.out.println("[Raid Dens GameTest] SKIP reward persistence: run isolated with -Draiddens.test.rewardPersistence=true");
            helper.succeed();
            return;
        }
        var previous = RaidHelper.INSTANCE;
        var isolated = RaidHelper.create();
        RaidHelper.INSTANCE = isolated;
        var player = helper.makeMockServerPlayerInLevel();
        var boss = createDeterministicTestBoss("gametest_persistence");
        var handler = new com.necro.raid.dens.common.raids.rewards.RewardHandler(boss, player.getUUID(), null, true, 0);
        isolated.setDirty(false);
        handler.sendRewardMessage(player);
        if (!isolated.isDirty()) {
            RaidHelper.REWARD_QUEUE.remove(player.getUUID());
            RaidHelper.INSTANCE = previous;
            throw new AssertionError("Adding a reward must mark saved data dirty");
        }
        helper.assertTrue(isolated.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess())
            .getListOrEmpty("reward_queue").size() == 1, "Saved data must contain the pending reward");
        isolated.setDirty(false);
        new com.necro.raid.dens.common.network.packets.RewardResponsePacket(false).handleServer(player);
        helper.succeedWhen(() -> {
            helper.assertTrue(!RaidHelper.REWARD_QUEUE.containsKey(player.getUUID()), "Waiting for the reward claim");
            boolean dirty = isolated.isDirty();
            boolean empty = isolated.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess())
                .getListOrEmpty("reward_queue").isEmpty();
            RaidHelper.INSTANCE = previous;
            helper.assertTrue(dirty, "Removing a claimed reward must mark saved data dirty");
            helper.assertTrue(empty, "Saved data must no longer contain the claimed reward");
        });
    }

    @GameTest(maxTicks = 20000)
    public void heldBossLootUsesReloadedTable(GameTestHelper helper) throws Exception {
        if (!Boolean.getBoolean("raiddens.test.reloadBossLoot")) {
            System.out.println("[Raid Dens GameTest] SKIP boss loot reload: run isolated with -Draiddens.test.reloadBossLoot=true");
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var server = level.getServer();
        var player = helper.makeMockServerPlayerInLevel();
        var pouch = ModItems.RAID_POUCH.value().getDefaultInstance();
        var id = Identifier.fromNamespaceAndPath("cobblemonraiddens_test", "raid/marker");
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, id);
        var custom = new com.necro.raid.dens.common.data.raid.BossLootTable(true, id);
        var before = custom.getRandomRewards(level, pouch, player, false);
        helper.assertTrue(before.size() == 1 && before.getFirst().is(net.minecraft.world.item.Items.DIAMOND),
            "Original test loot table must yield a diamond");
        var field = custom.getClass().getDeclaredField("cachedLootTable");
        field.setAccessible(true);
        var oldTable = field.get(custom);
        var resource = getClass().getClassLoader().getResource("data/cobblemonraiddens_test/loot_table/raid/marker.json");
        if (resource == null || !resource.getProtocol().equals("file")) {
            throw new AssertionError("Isolated reload test requires a writable build resource, not a packaged JAR");
        }
        var resourcePath = java.nio.file.Path.of(resource.toURI());
        if (!resourcePath.toAbsolutePath().normalize().toString().replace('\\', '/').contains("/build/resources/")) {
            throw new AssertionError("Refusing to modify a test resource outside the Gradle build directory: " + resourcePath);
        }
        byte[] original = java.nio.file.Files.readAllBytes(resourcePath);
        java.nio.file.Files.writeString(resourcePath,
            "{\"type\":\"minecraft:chest\",\"pools\":[{\"rolls\":1,\"entries\":[{\"type\":\"minecraft:item\",\"name\":\"minecraft:gold_ingot\"}]}]}");
        java.util.concurrent.CompletableFuture<Void> reload;
        try {
            reload = server.reloadResources(server.getPackRepository().getSelectedIds()).whenComplete((unused, error) -> {
                try { java.nio.file.Files.write(resourcePath, original); }
                catch (java.io.IOException restoreError) { throw new java.io.UncheckedIOException(restoreError); }
            });
        } catch (RuntimeException | Error failure) {
            java.nio.file.Files.write(resourcePath, original);
            throw failure;
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(reload.isDone(), "Waiting for datapack reload");
            reload.join();
            var currentTable = server.reloadableRegistries().getLootTable(key);
            helper.assertTrue(currentTable != oldTable, "Reload must actually replace the loot table object");
            var after = custom.getRandomRewards(level, pouch, player, false);
            helper.assertTrue(after.size() == 1 && after.getFirst().is(net.minecraft.world.item.Items.GOLD_INGOT),
                "The already-held boss must yield the updated gold reward after reload");
            try {
                helper.assertTrue(field.get(custom) == currentTable, "An already-held boss must use the reloaded loot table");
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
        });
    }

    @GameTest(maxTicks = 400)
    public void bossLootCanReplaceOrExtendDefaultPouch(GameTestHelper helper) throws Exception {
        var player = helper.makeMockServerPlayerInLevel();
        var pouch = ModItems.RAID_POUCH.value().getDefaultInstance();
        var tier = com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE;
        pouch.set(ModComponents.TIER_COMPONENT.value(), tier);
        pouch.set(ModComponents.FEATURE_COMPONENT.value(), "none");
        pouch.set(ModComponents.TYPE_COMPONENT.value(), com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
        var boss = createDeterministicTestBoss("gametest_custom_loot");
        var id = Identifier.fromNamespaceAndPath("cobblemonraiddens_test", "raid/marker");
        var method = com.necro.raid.dens.common.items.item.RaidPouchItem.class.getDeclaredMethod("getRewardItems",
            ItemStack.class, com.necro.raid.dens.common.data.raid.RaidBoss.class,
            com.necro.raid.dens.common.data.raid.RaidTier.class, net.minecraft.server.level.ServerLevel.class,
            net.minecraft.world.entity.player.Player.class, boolean.class);
        method.setAccessible(true);
        var pouchItem = ModItems.RAID_POUCH.value();
        boss.setLootTable(new com.necro.raid.dens.common.data.raid.BossLootTable(true, id));
        @SuppressWarnings("unchecked")
        var replacement = (List<ItemStack>) method.invoke(pouchItem, pouch, boss, tier, helper.getLevel(), player, false);
        helper.assertTrue(replacement.size() == 1 && replacement.getFirst().is(net.minecraft.world.item.Items.DIAMOND),
            "Replacement loot must contain exactly the custom diamond");
        boss.setLootTable(new com.necro.raid.dens.common.data.raid.BossLootTable(false, id));
        @SuppressWarnings("unchecked")
        var additive = (List<ItemStack>) method.invoke(pouchItem, pouch, boss, tier, helper.getLevel(), player, false);
        helper.assertTrue(additive.size() > 1 && additive.stream().anyMatch(item -> item.is(net.minecraft.world.item.Items.DIAMOND)),
            "Additive loot must retain default rewards and include the custom diamond");
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void defaultRewardPouchesOpenForEveryTier(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        for (var tier : com.necro.raid.dens.common.data.raid.RaidTier.values()) {
            player.getInventory().clearContent();
            var pouch = ModItems.RAID_POUCH.value().getDefaultInstance();
            pouch.set(ModComponents.TIER_COMPONENT.value(), tier);
            pouch.set(ModComponents.FEATURE_COMPONENT.value(), "none");
            pouch.set(ModComponents.TYPE_COMPONENT.value(), com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pouch);
            var result = ModItems.RAID_POUCH.value().use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
            helper.assertTrue(result == net.minecraft.world.InteractionResult.CONSUME, "Pouch must open for " + tier);
            helper.assertTrue(pouch.isEmpty(), "Opened pouch must be consumed for " + tier);
            boolean hasReward = java.util.stream.IntStream.range(0, player.getInventory().getContainerSize())
                .anyMatch(slot -> !player.getInventory().getItem(slot).isEmpty());
            helper.assertTrue(hasReward, "Default loot must provide at least one item for " + tier);
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void fullPcPreservesRaidRewardAndBall(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var pc = com.cobblemon.mod.common.util.PlayerExtensionsKt.pc(player);
        pc.resize(1, false, pokemon -> kotlin.Unit.INSTANCE);
        while (pc.getFirstAvailablePosition() != null) {
            var pokemon = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("pikachu level=5").create();
            if (!pc.add(pokemon)) throw new AssertionError("Could not fill the test PC");
        }
        var boss = createDeterministicTestBoss("gametest_full_pc");
        var reward = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("snorlax level=20").create();
        var handler = new com.necro.raid.dens.common.raids.rewards.RewardHandler(boss, player.getUUID(), reward, true, 1.0F);
        RaidHelper.REWARD_QUEUE.put(player.getUUID(), handler);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
            new ItemStack(com.cobblemon.mod.common.CobblemonItems.POKE_BALL, 1));
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(ModItems.CATCHING_CHARM));
        boolean claimed = handler.givePokemonToPlayer(player).join();
        helper.assertTrue(!claimed, "A full PC must prevent a claim instead of losing the Pokémon");
        helper.assertTrue(player.getMainHandItem().is(com.cobblemon.mod.common.CobblemonItems.POKE_BALL),
            "A full PC must not consume the Poké Ball");
        helper.assertTrue(player.getOffhandItem().is(ModItems.CATCHING_CHARM),
            "A full PC must not consume the catching charm");
        helper.assertTrue(RaidHelper.REWARD_QUEUE.get(player.getUUID()) == handler,
            "A full PC must preserve the queued reward");
        pc.remove(pc.iterator().next());
        helper.assertTrue(handler.givePokemonToPlayer(player).join(), "The reward must be claimable after freeing a slot");
        helper.assertTrue(java.util.stream.StreamSupport.stream(pc.spliterator(), false)
            .anyMatch(pokemon -> pokemon.getUuid().equals(reward.getUuid())), "Retry must store the reward Pokémon");
        RaidHelper.REWARD_QUEUE.remove(player.getUUID());
        helper.succeed();
    }

    @GameTest(maxTicks = 20000)
    public void unsuccessfulRewardClaimCanBeRetried(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var boss = createDeterministicTestBoss("gametest_reward_retry");
        var reward = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("snorlax level=20").create();
        var handler = new com.necro.raid.dens.common.raids.rewards.RewardHandler(boss, player.getUUID(), reward, true, 1.0F);
        RaidHelper.REWARD_QUEUE.put(player.getUUID(), handler);
        var response = new com.necro.raid.dens.common.network.packets.RewardResponsePacket(true);
        response.handleServer(player);
        helper.assertTrue(RaidHelper.REWARD_QUEUE.get(player.getUUID()) == handler,
            "Attempting to claim without a Poké Ball must preserve the reward");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
            new ItemStack(com.cobblemon.mod.common.CobblemonItems.POKE_BALL, 1));
        helper.succeedWhen(() -> {
            if (RaidHelper.REWARD_QUEUE.containsKey(player.getUUID())) response.handleServer(player);
            helper.assertTrue(!RaidHelper.REWARD_QUEUE.containsKey(player.getUUID()), "Retry must eventually claim the reward");
            boolean stored = java.util.stream.StreamSupport.stream(
                    com.cobblemon.mod.common.util.PlayerExtensionsKt.pc(player).spliterator(), false)
                .anyMatch(pokemon -> pokemon.getUuid().equals(reward.getUuid()));
            helper.assertTrue(stored, "A successful retry must store the Pokémon");
        });
    }

    @GameTest(maxTicks = 20000)
    public void duplicateRewardResponsesDoNotDuplicatePouches(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var boss = createDeterministicTestBoss("gametest_duplicate_reward");
        var handler = new com.necro.raid.dens.common.raids.rewards.RewardHandler(boss, player.getUUID(), null, true, 0);
        RaidHelper.REWARD_QUEUE.put(player.getUUID(), handler);
        var response = new com.necro.raid.dens.common.network.packets.RewardResponsePacket(false);
        response.handleServer(player);
        response.handleServer(player);
        helper.succeedWhen(() -> {
            helper.assertTrue(!RaidHelper.REWARD_QUEUE.containsKey(player.getUUID()), "Reward must be removed after collection");
            long pouches = java.util.stream.IntStream.range(0, player.getInventory().getContainerSize())
                .mapToLong(slot -> {
                    var stack = player.getInventory().getItem(slot);
                    return stack.is(ModItems.RAID_POUCH) ? stack.getCount() : 0;
                }).sum();
            helper.assertTrue(pouches == 1, "A reward can produce only one pouch, observed " + pouches);
        });
    }

    @GameTest(maxTicks = 20000)
    public void successfulRaidQueuesAndDeliversPokemonAndPouch(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var boss = createDeterministicTestBoss("gametest_reward_delivery");
        boss.setMaxCatches(-1);
        boss.setCatchRate(1.0F);
        var raidId = UUID.randomUUID();
        var pos = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        var session = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId, boss, pos, level);
        RaidHelper.ACTIVE_RAIDS.put(raidId, session);
        session.addPlayer(player);
        var entity = boss.getBossEntity(level, session.raidSync());
        ((com.necro.raid.dens.common.util.IRaidAccessor) entity).crd_setRaidId(raidId);
        entity.snapTo(pos);
        level.addFreshEntity(entity);
        var active = new com.necro.raid.dens.common.raids.RaidInstance(session, entity, true, true);
        session.setActiveRaid(active);
        active.addPlayer(player);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
            new ItemStack(com.cobblemon.mod.common.CobblemonItems.POKE_BALL, 1));
        session.stopRaid(true);
        var handler = RaidHelper.REWARD_QUEUE.get(player.getUUID());
        helper.assertTrue(handler != null, "Winning a raid must queue the reward for the player");
        new com.necro.raid.dens.common.network.packets.RewardResponsePacket(true).handleServer(player);
        helper.succeedWhen(() -> {
            helper.assertTrue(!RaidHelper.REWARD_QUEUE.containsKey(player.getUUID()), "A claimed reward must be removed from the queue");
            var pc = com.cobblemon.mod.common.util.PlayerExtensionsKt.pc(player);
            var captured = java.util.stream.StreamSupport.stream(pc.spliterator(), false)
                .filter(pokemon -> player.getUUID().toString().equals(pokemon.getOriginalTrainer()))
                .findFirst().orElseThrow(() -> new AssertionError("Reward Pokémon with the player as original trainer was not stored in the PC"));
            helper.assertTrue(captured.getSpecies().getName().equalsIgnoreCase("snorlax"), "Stored Pokémon must match the boss reward");
            boolean hasBall = java.util.stream.IntStream.range(0, player.getInventory().getContainerSize())
                .anyMatch(slot -> player.getInventory().getItem(slot).is(com.cobblemon.mod.common.CobblemonItems.POKE_BALL));
            helper.assertTrue(!hasBall, "Capturing the reward must consume the only Poké Ball");
            boolean hasPouch = java.util.stream.IntStream.range(0, player.getInventory().getContainerSize())
                .anyMatch(slot -> player.getInventory().getItem(slot).is(ModItems.RAID_POUCH));
            helper.assertTrue(hasPouch, "Winning a raid must also provide its reward pouch");
        });
    }

    @GameTest(maxTicks = 20000)
    public void raidNaturalKnockoutFailsSession(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var party = com.cobblemon.mod.common.util.PlayerExtensionsKt.party(player);
        party.clearParty();
        var lead = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("magikarp level=1").create();
        lead.getMoveSet().clear();
        lead.getMoveSet().setMove(0, com.cobblemon.mod.common.api.moves.Moves.INSTANCE.getByNameOrDummy("splash").create());
        lead.heal();
        party.add(lead);
        var boss = createDeterministicTestBoss("gametest_natural_defeat");
        boss.setLives(1);
        var raidId = UUID.randomUUID();
        var pos = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        player.setPos(pos.x - 1, pos.y, pos.z);
        var session = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId, boss, pos, level);
        RaidHelper.ACTIVE_RAIDS.put(raidId, session);
        session.addPlayer(player);
        var entity = boss.getBossEntity(level, session.raidSync());
        entity.getPokemon().getMoveSet().clear();
        entity.getPokemon().getMoveSet().setMove(0, com.cobblemon.mod.common.api.moves.Moves.INSTANCE.getByNameOrDummy("swift").create());
        ((com.necro.raid.dens.common.util.IRaidAccessor) entity).crd_setRaidId(raidId);
        entity.snapTo(pos);
        level.addFreshEntity(entity);
        var active = new com.necro.raid.dens.common.raids.RaidInstance(session, entity, true, true);
        session.setActiveRaid(active);
        active.addPlayer(player);
        var result = com.necro.raid.dens.common.raids.RaidBuilder.build(player, entity, lead.getUuid(), boss, boss);
        if (!(result instanceof com.cobblemon.mod.common.battles.SuccessfulBattleStart success)) {
            throw new AssertionError("Could not start natural knockout raid: " + result);
        }
        var battle = success.getBattle();
        active.addBattle(player, battle);
        var sent = new java.util.concurrent.atomic.AtomicBoolean();
        helper.succeedWhen(() -> {
            session.tick();
            var actor = battle.getSide1().getActors()[0];
            if (!sent.get() && actor.getMustChoose() && actor.getRequest() != null
                && battle.getDispatchResult().canProceed() && battle.getDispatches().isEmpty()) {
                actor.setActionResponses(List.of(new com.cobblemon.mod.common.battles.MoveActionResponse("splash", null, null)));
                battle.checkForInputDispatch();
                sent.set(true);
            }
            helper.assertTrue(battle.getEnded() && active.getRaidState() == RaidState.FAILED
                && session.failedPlayers().contains(player.getUUID()),
                "Waiting for knockout and failed raid: ended=" + battle.getEnded() + ", state=" + active.getRaidState()
                    + ", messages=" + battle.getShowdownMessages());
            helper.assertTrue(battle.getShowdownMessages().stream().flatMap(String::lines)
                .anyMatch(line -> line.startsWith("|faint|p1a:")), "The player's Pokémon must naturally faint");
        });
    }

    @GameTest(maxTicks = 400)
    public void stoppedRaidBattleFailsAndCleansUp(GameTestHelper helper) {
        verifyStoppedRaidBattle(helper, false);
    }

    @GameTest(maxTicks = 400)
    public void stoppedSharedRaidProcessesLateParticipant(GameTestHelper helper) {
        verifyStoppedRaidBattle(helper, true);
    }

    private void verifyStoppedRaidBattle(GameTestHelper helper, boolean shared) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var party = com.cobblemon.mod.common.util.PlayerExtensionsKt.party(player);
        party.clearParty();
        var lead = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("pikachu level=30").create();
        party.add(lead);
        var boss = createDeterministicTestBoss("gametest_stopped_battle");
        boss.setLives(1);
        if (shared) boss.setBattleFormat(com.necro.raid.dens.common.data.raid.RaidBattleFormat.RAID);
        var raidId = UUID.randomUUID();
        var pos = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        var session = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId, boss, pos, level);
        RaidHelper.ACTIVE_RAIDS.put(raidId, session);
        session.addPlayer(player);
        var entity = boss.getBossEntity(level, session.raidSync());
        ((com.necro.raid.dens.common.util.IRaidAccessor) entity).crd_setRaidId(raidId);
        entity.snapTo(pos);
        level.addFreshEntity(entity);
        var active = new com.necro.raid.dens.common.raids.RaidInstance(session, entity, true, true);
        session.setActiveRaid(active);
        active.addPlayer(player);
        var result = com.necro.raid.dens.common.raids.RaidBuilder.build(player, entity, lead.getUuid(), boss, boss);
        if (!(result instanceof com.cobblemon.mod.common.battles.SuccessfulBattleStart success)) {
            throw new AssertionError("Could not start raid battle: " + result);
        }
        var battle = success.getBattle();
        active.addBattle(player, battle);
        net.minecraft.server.level.ServerPlayer secondPlayer = null;
        if (shared) {
            secondPlayer = helper.makeMockServerPlayerInLevel();
            var actor = new com.cobblemon.mod.common.battles.actor.PlayerBattleActor(secondPlayer.getUUID(), List.of());
            helper.assertTrue(actor.getEntity() == secondPlayer, "Late player must be discoverable");
            session.addPlayer(secondPlayer);
            com.necro.asymmetric.battles.common.api.AsymmetricAPI.setRaidBattleActor(actor, battle);
            active.addBattle(secondPlayer, battle);
        }
        var latePlayer = secondPlayer;
        battle.stop();
        helper.succeedWhen(() -> {
            session.tick();
            helper.assertTrue(active.getRaidState() == RaidState.FAILED,
                "A stopped battle with no winner and one life must fail its active raid, got " + active.getRaidState());
            helper.assertTrue(session.failedPlayers().contains(player.getUUID()), "Original player must be marked failed");
            if (latePlayer != null) helper.assertTrue(session.failedPlayers().contains(latePlayer.getUUID()),
                "Late participant must be marked failed when the shared battle ends");
        });
    }

    @GameTest(maxTicks = 20000)
    public void raidBossExecutesTwoMovesInOneTurn(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var pos = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        player.setPos(pos.x - 1, pos.y, pos.z);
        var party = com.cobblemon.mod.common.util.PlayerExtensionsKt.party(player);
        party.clearParty();
        var lead = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("blissey level=100").create();
        lead.getMoveSet().clear();
        lead.getMoveSet().setMove(0, com.cobblemon.mod.common.api.moves.Moves.INSTANCE.getByNameOrDummy("splash").create());
        lead.heal();
        party.add(lead);

        var boss = createDeterministicTestBoss("gametest_two_moves");
        boss.setBattleFormat(com.necro.raid.dens.common.data.raid.RaidBattleFormat.RAID);
        boss.setAttacksPerTurn(2);
        var raidId = UUID.randomUUID();
        var session = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId, boss, pos, level);
        RaidHelper.ACTIVE_RAIDS.put(raidId, session);
        session.addPlayer(player);
        var entity = boss.getBossEntity(level, session.raidSync());
        entity.getPokemon().getMoveSet().clear();
        entity.getPokemon().getMoveSet().setMove(0, com.cobblemon.mod.common.api.moves.Moves.INSTANCE.getByNameOrDummy("splash").create());
        ((com.necro.raid.dens.common.util.IRaidAccessor) entity).crd_setRaidId(raidId);
        entity.snapTo(pos);
        level.addFreshEntity(entity);
        var active = new com.necro.raid.dens.common.raids.RaidInstance(session, entity, true, true);
        session.setActiveRaid(active);
        active.addPlayer(player);
        var start = com.necro.raid.dens.common.raids.RaidBuilder.build(player, entity, lead.getUuid(), boss, boss);
        if (!(start instanceof com.cobblemon.mod.common.battles.SuccessfulBattleStart success)) {
            throw new AssertionError("Could not start multi-attack raid battle: " + start);
        }
        var battle = success.getBattle();
        active.addBattle(player, battle);
        // A single simulated player normally sets this to one. Force two to test
        // the battle engine independently of actual multiplayer participation.
        com.cobblemon.mod.common.api.pokemon.feature.IntSpeciesFeature attacks = entity.getPokemon().getFeature("attacks_per_turn");
        attacks.setValue(2);
        var sent = new java.util.concurrent.atomic.AtomicBoolean();
        helper.succeedWhen(() -> {
            session.tick();
            var actor = battle.getSide1().getActors()[0];
            if (!sent.get() && actor.getMustChoose() && actor.getRequest() != null
                && battle.getDispatchResult().canProceed() && battle.getDispatches().isEmpty()) {
                actor.setActionResponses(List.of(new com.cobblemon.mod.common.battles.MoveActionResponse("splash", null, null)));
                battle.checkForInputDispatch();
                sent.set(true);
            }
            long moves = battle.getShowdownMessages().stream().flatMap(String::lines)
                .filter(line -> line.startsWith("|move|p2a:") && line.contains("|Splash|")).count();
            helper.assertTrue(moves >= 2, "Waiting for two boss moves in a turn; observed " + moves
                + ", turn=" + battle.getTurn() + ", messages=" + battle.getShowdownMessages());
            helper.assertTrue(battle.getTurn() <= 2, "Both boss moves must occur before the second player choice");
            session.stopRaid(false);
        });
    }

    @GameTest(maxTicks = 100)
    public void rctTrainerActorPreservesNormalAndMultiAttackCases(GameTestHelper helper) throws Exception {
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("rctapi")) {
            System.out.println("[Raid Dens GameTest] SKIP RCT actor integration: rctapi is not installed");
            helper.succeed();
            return;
        }
        var player = helper.makeMockServerPlayerInLevel();
        var bagClass = Class.forName("com.gitlab.srcmc.rctapi.api.trainer.TrainerBag");
        var npcClass = Class.forName("com.gitlab.srcmc.rctapi.api.trainer.TrainerNPC");
        var managerClass = Class.forName("com.gitlab.srcmc.rctapi.api.battle.BattleManager");
        var ai = Class.forName("com.gitlab.srcmc.rctapi.api.ai.RCTBattleAI").getConstructor().newInstance();
        var constructor = npcClass.getConstructor(com.cobblemon.mod.common.pokemon.Pokemon[].class, bagClass,
            com.cobblemon.mod.common.api.battles.model.ai.BattleAI.class, net.minecraft.world.entity.LivingEntity.class);
        var toActor = managerClass.getDeclaredMethod("toBattleActor", npcClass);
        toActor.setAccessible(true);
        var normal = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("pikachu level=30").create();
        var normalTrainer = constructor.newInstance(new com.cobblemon.mod.common.pokemon.Pokemon[]{normal},
            bagClass.getConstructor().newInstance(), ai, player);
        var normalActor = toActor.invoke(null, normalTrainer);
        helper.assertTrue(normalActor.getClass().getName().endsWith("BattleManager$TrainerEntityBattleActor"),
            "Ordinary RCT trainers must retain their standard battle actor");

        var multi = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("pikachu level=30").create();
        new com.cobblemon.mod.common.api.pokemon.feature.IntSpeciesFeature("attacks_per_turn", 2).apply(multi);
        var multiTrainer = constructor.newInstance(new com.cobblemon.mod.common.pokemon.Pokemon[]{multi},
            bagClass.getConstructor().newInstance(), ai, player);
        var multiActor = toActor.invoke(null, multiTrainer);
        helper.assertTrue(multiActor.getClass().getName().endsWith("MultiAttackTrainerEntityBattleActor"),
            "RCT trainers with a multi-attack Pokémon must receive the multi-attack actor");
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void raidFormatBuildsMultiAttackBossAndCleansUp(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var party = com.cobblemon.mod.common.util.PlayerExtensionsKt.party(player);
        party.clearParty();
        var lead = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("pikachu level=30").create();
        party.add(lead);

        var boss = createDeterministicTestBoss("gametest_multiattack");
        boss.setBattleFormat(com.necro.raid.dens.common.data.raid.RaidBattleFormat.RAID);
        boss.setAttacksPerTurn(2);
        boss.setMaxPlayers(2);
        var raidId = UUID.randomUUID();
        var pos = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        var session = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId, boss, pos, level);
        RaidHelper.ACTIVE_RAIDS.put(raidId, session);
        session.addPlayer(player);
        var entity = boss.getBossEntity(level, session.raidSync());
        ((com.necro.raid.dens.common.util.IRaidAccessor) entity).crd_setRaidId(raidId);
        entity.snapTo(pos);
        level.addFreshEntity(entity);
        var active = new com.necro.raid.dens.common.raids.RaidInstance(session, entity, true, true);
        session.setActiveRaid(active);
        active.addPlayer(player);

        var start = com.necro.raid.dens.common.raids.RaidBuilder.build(player, entity, lead.getUuid(), boss, boss);
        if (!(start instanceof com.cobblemon.mod.common.battles.SuccessfulBattleStart success)) {
            throw new AssertionError("Could not start multi-attack raid battle: " + start);
        }
        var battle = success.getBattle();
        helper.assertTrue(battle.getSide2().getActors()[0] instanceof
            com.necro.asymmetric.battles.common.api.actor.multi.MultiAttackPokemonBattleActor,
            "RAID format must use the multi-attack boss actor");
        com.cobblemon.mod.common.api.pokemon.feature.IntSpeciesFeature attacks = entity.getPokemon().getFeature("attacks_per_turn");
        helper.assertTrue(attacks != null && attacks.getValue() == 2,
            "Boss must receive its configured attack count before joining a battle");
        active.addBattle(player, battle);
        helper.assertTrue(attacks.getValue() == 1, "One active player must produce one boss attack in RAID format");
        var slots = battle.getSide1().getActors();
        var placeholders = slots.clone();
        helper.assertTrue(active.hasAvailableBattleSlot(), "One of two configured player slots should remain");
        slots[1] = new com.cobblemon.mod.common.battles.actor.PlayerBattleActor(UUID.randomUUID(), List.of());
        helper.assertTrue(!active.hasAvailableBattleSlot(), "Two players must fill a raid configured for two");
        boss.setMaxPlayers(-1);
        helper.assertTrue(active.hasAvailableBattleSlot(), "Unlimited configuration must allow unused physical slots");
        slots[2] = new com.cobblemon.mod.common.battles.actor.PlayerBattleActor(UUID.randomUUID(), List.of());
        slots[3] = new com.cobblemon.mod.common.battles.actor.PlayerBattleActor(UUID.randomUUID(), List.of());
        helper.assertTrue(!active.hasAvailableBattleSlot(), "A four-slot raid must reject a fifth player even when unlimited");
        System.arraycopy(placeholders, 0, slots, 0, slots.length);
        var secondPlayer = helper.makeMockServerPlayerInLevel();
        var secondActor = new com.cobblemon.mod.common.battles.actor.PlayerBattleActor(secondPlayer.getUUID(), List.of());
        helper.assertTrue(secondActor.getEntity() == secondPlayer, "The second simulated player must be discoverable by Cobblemon");
        session.addPlayer(secondPlayer);
        com.necro.asymmetric.battles.common.api.AsymmetricAPI.setRaidBattleActor(secondActor, battle);
        active.addBattle(secondPlayer, battle);
        helper.assertTrue(attacks.getValue() == 2, "Joining a second player must increase boss attacks to two");
        active.removePlayer(secondPlayer, battle, true);
        helper.assertTrue(attacks.getValue() == 1, "A departing player must reduce boss attacks to one");
        helper.assertTrue(slots[1] instanceof com.necro.asymmetric.battles.common.api.actor.DummyBattleActor,
            "A departing player must free the battle slot");
        session.stopRaid(false);
        helper.succeedWhen(() -> {
            session.tick();
            helper.assertTrue(session.isFinished() && !RaidHelper.ACTIVE_RAIDS.containsKey(raidId) && battle.getEnded(),
                "Stopping a RAID-format battle must clean up the session");
        });
    }

    @GameTest(maxTicks = 100)
    public void tierSelectionReadsUpdatedWeightsAndRejectsInvalidWeights(GameTestHelper helper) {
        var tiers = java.util.Arrays.stream(com.necro.raid.dens.common.data.raid.RaidTier.values())
            .filter(com.necro.raid.dens.common.data.raid.RaidTier::isPresent).toList();
        if (tiers.size() < 2) throw new AssertionError("Need at least two available raid tiers");
        var first = tiers.get(0);
        var second = tiers.get(1);
        String dimension = "cobblemonraiddens:gametest_weights";
        var weights = CobblemonRaidDens.CONFIG.dimension_tier_weights;
        double[] previous = weights.get(dimension);
        try {
            double[] values = new double[com.necro.raid.dens.common.data.raid.RaidTier.values().length];
            values[first.ordinal()] = 1;
            weights.put(dimension, values);
            var random = net.minecraft.util.RandomSource.create(128);
            for (int i = 0; i < 20; i++) {
                helper.assertTrue(com.necro.raid.dens.common.data.raid.RaidTier.getWeightedRandom(random, dimension, tiers) == first,
                    "Only the first tier has positive weight");
            }
            values[first.ordinal()] = Double.NaN;
            values[second.ordinal()] = 2;
            for (int i = 0; i < 20; i++) {
                helper.assertTrue(com.necro.raid.dens.common.data.raid.RaidTier.getWeightedRandom(random, dimension, tiers) == second,
                    "Updated weights must apply immediately and NaN must not be selected");
            }
            weights.put(dimension, new double[0]);
            helper.assertTrue(com.necro.raid.dens.common.data.raid.RaidTier.getWeightedRandom(random, dimension, tiers).isPresent(),
                "Empty configured weights must fall back to a present tier");
        } finally {
            if (previous == null) weights.remove(dimension); else weights.put(dimension, previous);
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void measureRaidWorldgenAttemptsAndCrystal(GameTestHelper helper) {
        if (!Boolean.getBoolean("raiddens.perf.worldgen")) { helper.succeed(); return; }
        var level = helper.getLevel();
        var config = CobblemonRaidDens.CONFIG;
        boolean previousEnabled = config.enable_spawning;
        Integer previousRate = config.dimension_spawn_rate.get("minecraft:overworld");
        BlockPos blocked = helper.absolutePos(new BlockPos(0, 1, 0));
        BlockPos target = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockState oldBlocked = level.getBlockState(blocked), oldTarget = level.getBlockState(target), oldFloor = level.getBlockState(target.below());
        try {
            if (java.util.Arrays.stream(com.necro.raid.dens.common.data.raid.RaidTier.values()).noneMatch(tier -> tier.isPresent())
                    || java.util.Arrays.stream(com.necro.raid.dens.common.data.raid.RaidType.values()).noneMatch(type -> type.isPresent()))
                throw new AssertionError("Raid tiers/types were not loaded; the performance run would measure an early exit");
            config.enable_spawning = true;
            level.setBlock(blocked, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            var feature = new com.necro.raid.dens.common.worldgen.RaidDenFeature(ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState());
            var generator = level.getChunkSource().getGenerator();
            for (int rate : new int[]{8192, 16384}) {
                config.dimension_spawn_rate.put("minecraft:overworld", rate);
                var random = net.minecraft.util.RandomSource.create(123456789L);
                int attempts = 100000;
                long start = System.nanoTime();
                for (int i = 0; i < attempts; i++)
                    if (feature.place(level, generator, random, blocked))
                        throw new AssertionError("A blocked location unexpectedly generated a crystal");
                long duration = System.nanoTime() - start;
                var sameSeed = net.minecraft.util.RandomSource.create(123456789L);
                int rolls = 0;
                for (int i = 0; i < attempts; i++) if (sameSeed.nextInt(rate) == 0) rolls++;
                System.out.printf(java.util.Locale.ROOT,
                        "[RAID-WORLDGEN-PERF] rate=%d attempts=%d elapsed_ms=%.3f ns_per_attempt=%.1f successful_rolls=%d blocked_location=true%n",
                        rate, attempts, duration / 1e6, (double)duration / attempts, rolls);
            }
            config.dimension_spawn_rate.put("minecraft:overworld", 1);
            level.setBlock(target.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(target, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            long start = System.nanoTime();
            boolean placed = feature.place(level, generator, net.minecraft.util.RandomSource.create(987654321L), target);
            long elapsed = System.nanoTime() - start;
            if (!placed || !(level.getBlockEntity(target) instanceof RaidCrystalBlockEntity))
                throw new AssertionError("Forced feature attempt did not create a Raid Crystal");
            System.out.printf(java.util.Locale.ROOT, "[RAID-CRYSTAL-PERF] forced_success_ms=%.4f%n", elapsed / 1e6);
            helper.succeed();
        } finally {
            config.enable_spawning = previousEnabled;
            if (previousRate == null) config.dimension_spawn_rate.remove("minecraft:overworld");
            else config.dimension_spawn_rate.put("minecraft:overworld", previousRate);
            level.setBlock(blocked, oldBlocked, 2); level.setBlock(target, oldTarget, 2); level.setBlock(target.below(), oldFloor, 2);
        }
    }
    @GameTest
    public void worldgenAvailabilityReflectsReloadedTierAndTypeFlags(GameTestHelper helper) throws Exception {
        var tiers = com.necro.raid.dens.common.data.raid.RaidTier.values();
        var types = com.necro.raid.dens.common.data.raid.RaidType.values();
        boolean[] oldTiers = new boolean[tiers.length], oldTypes = new boolean[types.length];
        for (int i = 0; i < tiers.length; i++) oldTiers[i] = tiers[i].isPresent();
        for (int i = 0; i < types.length; i++) oldTypes[i] = types[i].isPresent();
        try {
            var tierCheck = com.necro.raid.dens.common.worldgen.RaidDenFeature.class.getDeclaredMethod("hasPresentTier");
            var typeCheck = com.necro.raid.dens.common.worldgen.RaidDenFeature.class.getDeclaredMethod("hasPresentType");
            tierCheck.setAccessible(true); typeCheck.setAccessible(true);
            for (var tier : tiers) tier.setPresent(false);
            for (var type : types) type.setPresent(false);
            if ((boolean)tierCheck.invoke(null) || (boolean)typeCheck.invoke(null))
                throw new AssertionError("Worldgen accepted absent tiers or types");
            tiers[tiers.length - 1].setPresent(true);
            types[types.length - 1].setPresent(true);
            if (!(boolean)tierCheck.invoke(null) || !(boolean)typeCheck.invoke(null))
                throw new AssertionError("Worldgen missed a tier or type enabled after reload");
            helper.succeed();
        } finally {
            for (int i = 0; i < tiers.length; i++) tiers[i].setPresent(oldTiers[i]);
            for (int i = 0; i < types.length; i++) types[i].setPresent(oldTypes[i]);
        }
    }
    private static final String MOD_ID = CobblemonRaidDens.MOD_ID;

    @GameTest
    public void raidSelectionCacheRespectsAdventureFilter(GameTestHelper helper) {
        var registry = com.necro.raid.dens.common.registry.CustomRaidRegistries.RAID_REGISTRY;
        var random = net.minecraft.util.RandomSource.create(42L);
        boolean checked = false;
        for (var tier : com.necro.raid.dens.common.data.raid.RaidTier.values()) {
            var entries = registry.getBitSet(tier);
            if (entries == null) continue;
            var adventure = (java.util.BitSet) entries.clone();
            adventure.and(registry.adventureBitSet());
            var ordinary = (java.util.BitSet) entries.clone();
            ordinary.andNot(registry.adventureBitSet());
            if (adventure.isEmpty() || ordinary.isEmpty()) continue;
            checked = true;
            for (boolean wantAdventure : new boolean[]{false, true, false, true}) {
                var chosen = registry.getRandomRaidBoss(random, helper.getLevel(), List.of(tier), List.of(), null, wantAdventure);
                helper.assertTrue(chosen != null, "Expected a matching raid boss");
                var index = registry.getIndex(chosen);
                helper.assertTrue(index != null && registry.adventureBitSet().get(index) == wantAdventure,
                    "Cached boss selection ignored the adventure filter");
            }
            break;
        }
        helper.assertTrue(checked, "Test data must contain both ordinary and adventure raids in one tier");
        helper.succeed();
    }

    @GameTest
    public void raidCrystalRegistrationAndPlacement(GameTestHelper helper) {
        Identifier blockId = Identifier.fromNamespaceAndPath(MOD_ID, "raid_crystal_block");
        Identifier blockEntityId = Identifier.fromNamespaceAndPath(MOD_ID, "raid_crystal_block_entity");

        helper.assertTrue(BuiltInRegistries.BLOCK.getOptional(blockId).orElse(null) == ModBlocks.RAID_CRYSTAL_BLOCK.value(),
            "Raid Crystal block must be registered under its stable id");
        helper.assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(blockEntityId).orElse(null) == ModBlocks.RAID_CRYSTAL_BLOCK_ENTITY.value(),
            "Raid Crystal block entity type must be registered under its stable id");

        BlockState state = ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState()
            .setValue(RaidCrystalBlock.IS_NATURAL, false)
            .setValue(RaidCrystalBlock.CAN_RESET, false);
        helper.setBlock(0, 1, 0, state);
        helper.assertBlockPresent(ModBlocks.RAID_CRYSTAL_BLOCK.value(), 0, 1, 0);

        BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        helper.assertTrue(blockEntity instanceof RaidCrystalBlockEntity,
            "Placing the ported Raid Crystal must create its registered block entity");
        helper.succeed();
    }

    @GameTest
    public void wishingPieceRegistersTierRangeAndDenBudget(GameTestHelper helper) {
        var stack = com.necro.raid.dens.common.items.ModItems.WISHING_PIECE.value().getDefaultInstance();
        helper.assertTrue(stack.get(com.necro.raid.dens.common.components.ModComponents.MIN_TIER.value()) == com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE,
            "Wishing Piece must default to the lowest raid tier");
        helper.assertTrue(stack.get(com.necro.raid.dens.common.components.ModComponents.MAX_TIER.value()) == com.necro.raid.dens.common.data.raid.RaidTier.TIER_SEVEN,
            "Wishing Piece must default to the highest raid tier");
        var den = new RaidCrystalBlockEntity(ModBlocks.RAID_CRYSTAL_BLOCK_ENTITY.value(), BlockPos.ZERO, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState());
        den.setWishesLeft(0);
        helper.assertTrue(den.wishesLeft() == 0, "A den with an exhausted reroll budget must reject further rerolls");
        den.setWishesLeft(1);
        helper.assertTrue(den.wishesLeft() == 1, "The den reroll budget must be configurable per den");
        helper.succeed();
    }

    @GameTest
    public void cancelledWishingPieceRerollDoesNotMutateDen(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState initialState = ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState()
            .setValue(RaidCrystalBlock.IS_NATURAL, false)
            .setValue(RaidCrystalBlock.CAN_RESET, true);
        level.setBlock(pos, initialState, 3);
        var den = (RaidCrystalBlockEntity) level.getBlockEntity(pos);
        den.setWishesLeft(1);
        var boss = new com.necro.raid.dens.common.data.raid.RaidBoss();
        boss.setId(Identifier.fromNamespaceAndPath(MOD_ID, "gametest_cancelled"));
        boss.setReward(com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("pikachu"));
        boss.setTier(com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE);
        boss.setType(com.necro.raid.dens.common.data.raid.RaidType.ELECTRIC);
        boss.applyDefaults();

        java.util.function.Consumer<com.necro.raid.dens.common.events.SetRaidEvent> cancelSetRaid = event -> event.setRaid(null);
        var subscription = com.necro.raid.dens.common.events.RaidEvents.SET_RAID.subscribe(
            com.cobblemon.mod.common.api.Priority.HIGHEST, cancelSetRaid);
        try {
            helper.assertTrue(!den.tryGenerateRaidBoss(boss, level, pos, level.getBlockState(pos), true),
                "Cancelled SetRaidEvent must report that the reroll did not apply");
            helper.assertTrue(den.wishesLeft() == 1 && den.getRaidBossLocation() == null,
                "Cancelled reroll must preserve the den budget and boss selection");
            helper.assertTrue(level.getBlockState(pos).equals(initialState),
                "Cancelled reroll must not activate or otherwise change the Raid Crystal");
            helper.succeed();
        } finally {
            com.necro.raid.dens.common.events.RaidEvents.SET_RAID.unsubscribe(subscription);
        }
    }

    @GameTest(maxTicks = 200)
    public void wishingPieceConsumesOnceAndRejectsExhaustedDen(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var level = helper.getLevel();
        level.setBlock(pos, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState()
            .setValue(RaidCrystalBlock.IS_NATURAL, false)
            .setValue(RaidCrystalBlock.CAN_RESET, true), 3);
        var den = (RaidCrystalBlockEntity) level.getBlockEntity(pos);
        den.setWishesLeft(1);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var stack = new ItemStack(ModItems.WISHING_PIECE.value(), 2);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
        useWishingPieceOnCrystal(level, pos, player, stack, hit);
        helper.succeedWhen(() -> {
            helper.assertTrue(den.wishesLeft() == 0, "Successful reroll must consume one den use");
            helper.assertTrue(stack.getCount() == 1, "Successful reroll must consume one Wishing Piece");
            useWishingPieceOnCrystal(level, pos, player, stack, hit);
            helper.assertTrue(stack.getCount() == 1, "Exhausted den must not consume another Wishing Piece");
        });
    }

    private static void useWishingPieceOnCrystal(net.minecraft.server.level.ServerLevel level, BlockPos pos,
            net.minecraft.server.level.ServerPlayer player, ItemStack stack, net.minecraft.world.phys.BlockHitResult hit) {
        try {
            var method = RaidCrystalBlock.class.getDeclaredMethod("useItemOn", ItemStack.class, BlockState.class,
                net.minecraft.world.level.Level.class, BlockPos.class, net.minecraft.world.entity.player.Player.class,
                net.minecraft.world.InteractionHand.class, net.minecraft.world.phys.BlockHitResult.class);
            method.setAccessible(true);
            method.invoke(ModBlocks.RAID_CRYSTAL_BLOCK.value(), stack, level.getBlockState(pos), level, pos, player,
                net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Crystal item interaction failed", e);
        }
    }

    @GameTest
    public void naturalBossGenerationRestoresWishingBudget(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlock(pos, ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState(), 3);
        var den = (RaidCrystalBlockEntity) level.getBlockEntity(pos);
        var boss = new com.necro.raid.dens.common.data.raid.RaidBoss();
        boss.setId(Identifier.fromNamespaceAndPath(MOD_ID, "gametest_reset"));
        boss.setReward(com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("pikachu"));
        boss.setTier(com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE);
        boss.setType(com.necro.raid.dens.common.data.raid.RaidType.ELECTRIC);
        boss.applyDefaults();
        den.setWishesLeft(0);
        den.generateRaidBoss(boss, level, pos, level.getBlockState(pos), false);
        helper.assertTrue(den.wishesLeft() == CobblemonRaidDens.CONFIG.wish_uses,
            "Natural generation must restore the configured Wishing Piece budget");
        helper.assertTrue(boss.getId().equals(den.getRaidBossLocation()), "Natural generation must store the new boss");
        helper.succeed();
    }

    @GameTest
    public void raidInstanceUsesPreResolvedBossWhenRegistryCacheIsCold(GameTestHelper helper) {
        var level = helper.getLevel();
        var boss = createDeterministicTestBoss("gametest_cold_cache");
        var entity = boss.getBossEntity(level, null);
        helper.assertTrue(((com.necro.raid.dens.common.util.IRaidAccessor) entity).crd_getRaidBoss() == null,
            "Test setup must leave this boss absent from the registry cache");

        var session = new com.necro.raid.dens.common.raids.RaidSession(
            null, UUID.randomUUID(), boss, net.minecraft.world.phys.Vec3.ZERO, level);
        var raid = new com.necro.raid.dens.common.raids.RaidInstance(session, entity, false, true, boss);
        helper.assertTrue(raid.boss() == boss,
            "RaidInstance must use the boss already resolved asynchronously instead of requiring a synchronous cache lookup");
        helper.succeed();
    }

    @GameTest
    public void underchargedRaidShardDoesNotConvert(GameTestHelper helper) {
        int requiredEnergy = CobblemonRaidDens.CONFIG.required_energy;
        helper.assertTrue(requiredEnergy > 0, "Raid shard charge threshold must be positive for the test");

        ItemStack shard = ModItems.RAID_SHARD.value().getDefaultInstance();
        shard.set(ModComponents.RAID_ENERGY.value(), requiredEnergy - 1);

        ItemStack result = RaidShardItem.createConversionResult(shard);
        helper.assertTrue(result.isEmpty(), "An undercharged shard must not produce a Raid Crystal");
        helper.assertTrue(shard.is(ModItems.RAID_SHARD),
            "An undercharged shard must remain in the player's hand");
        helper.assertTrue(RaidShardItem.getRaidEnergy(shard) == requiredEnergy - 1,
            "Rejecting the use must not change shard energy");
        helper.succeed();
    }

    @GameTest
    public void fullyChargedRaidShardConvertsToCrystal(GameTestHelper helper) {
        int requiredEnergy = CobblemonRaidDens.CONFIG.required_energy;
        helper.assertTrue(requiredEnergy > 0, "Raid shard charge threshold must be positive for the test");

        ItemStack shard = ModItems.RAID_SHARD.value().getDefaultInstance();
        shard.set(ModComponents.RAID_ENERGY.value(), requiredEnergy);

        ItemStack result = RaidShardItem.createConversionResult(shard);
        helper.assertTrue(result.is(ModBlocks.RAID_CRYSTAL_BLOCK.value().asItem()),
            "A fully charged shard must turn into a Raid Crystal");
        helper.succeed();
    }

    @GameTest
    public void raidProgressAndResetStateSurviveSavedDataRoundTrip(GameTestHelper helper) {
        RaidHelper previous = RaidHelper.INSTANCE;
        UUID raidId = UUID.randomUUID();
        var player = helper.makeMockServerPlayerInLevel();
        try {
            RaidHelper.INSTANCE = RaidHelper.create();
            RaidHelper.clearRaid(raidId, List.of(player));
            RaidHelper.setGlobalCycle(12_345L);

            var saved = RaidHelper.INSTANCE.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess());
            var restored = RaidHelper.load(saved, helper.getLevel().registryAccess());
            RaidHelper.INSTANCE = restored;
            helper.assertTrue(RaidHelper.hasClearedRaid(raidId, player),
                    "Cleared-raid participation was lost across save/load");
            helper.assertTrue(RaidHelper.getGlobalCycle().gameTime() == 12_345L
                            && RaidHelper.getGlobalCycle().globalCycle() == 1,
                    "Global reset clock/cycle was lost across save/load");

            RaidResetContext reset = new RaidResetContext(99L, 123L, 7L);
            RaidResetContext restoredReset = RaidResetContext.load(reset.save(new net.minecraft.nbt.CompoundTag()));
            helper.assertTrue(reset.equals(restoredReset), "Per-den reset state did not round-trip");

            for (RaidState state : RaidState.values()) {
                helper.assertTrue(RaidState.fromString(state.getSerializedName()) == state,
                        "Persisted raid state did not decode: " + state.getSerializedName());
                helper.assertTrue(RaidState.fromString(state.name()) == state,
                        "Legacy enum raid state did not decode: " + state.name());
            }

            RaidSyncContext sync = new RaidSyncContext(Set.of("tera_water", "gmax"), List.of("surf", "protect"));
            RaidSyncContext restoredSync = RaidSyncContext.load(sync.save(new net.minecraft.nbt.CompoundTag()));
            helper.assertTrue(sync.aspects().equals(restoredSync.aspects()) && sync.moves().equals(restoredSync.moves()),
                    "Raid boss aspects/moves were not preserved by sync serialization");
            helper.succeed();
        } finally {
            RaidHelper.INSTANCE = previous;
        }
    }

    @GameTest
    public void showdownLoaderRecoversCorruptedSimIndexAndSupportsModCombinations(GameTestHelper helper) throws Exception {
        java.nio.file.Path tempRoot = java.nio.file.Files.createTempDirectory("raiddens-showdown-loader-test-");
        try {
            // 1. Existing installation with overwritten sim/index.js and custom file to preserve
            java.nio.file.Path existingShowdown = tempRoot.resolve("existing");
            java.nio.file.Path existingSim = existingShowdown.resolve("sim");
            java.nio.file.Files.createDirectories(existingSim);
            java.nio.file.Path preservedFile = existingShowdown.resolve("custom-adaptation.txt");
            java.nio.file.Files.writeString(preservedFile, "keep-me");
            String legacyIndexResource = "assets/asymmetricbattles/showdown/legacy-misplaced-index.js";
            byte[] legacyMisplacedIndex;
            try (var input = com.necro.asymmetric.battles.common.showdown.ShowdownLoader.class
                    .getClassLoader().getResourceAsStream(legacyIndexResource)) {
                helper.assertTrue(input != null, "Asymmetric Battles legacy index snapshot is missing from the runtime jar");
                legacyMisplacedIndex = input.readAllBytes();
            }
            java.nio.file.Files.write(existingSim.resolve("index.js"), legacyMisplacedIndex);

            var standaloneLoader = new com.necro.asymmetric.battles.common.showdown.ShowdownLoader() {
                @Override protected boolean isMegaShowdownLoaded() { return false; }
                @Override protected boolean isGenesisFormsLoaded() { return false; }
            };
            standaloneLoader.load(existingShowdown);

            helper.assertTrue(java.nio.file.Files.exists(preservedFile)
                && "keep-me".equals(java.nio.file.Files.readString(preservedFile)),
                "Recovering showdown/sim/index.js must not delete existing files in showdown/");
            java.nio.file.Path backupFile = existingSim.resolve("index.js.asymmetric-backup");
            helper.assertTrue(java.nio.file.Files.exists(backupFile)
                && java.util.Arrays.equals(legacyMisplacedIndex, java.nio.file.Files.readAllBytes(backupFile)),
                "Recognized legacy sim/index.js must be backed up byte-for-byte before recovery");
            String restoredSimIndex = java.nio.file.Files.readString(existingSim.resolve("index.js"));
            helper.assertTrue(restoredSimIndex.contains("sim_exports") && !restoredSimIndex.contains("function receiveConditionData"),
                "Overwritten showdown/sim/index.js must be restored from Cobblemon archive");
            standaloneLoader.load(existingShowdown);
            helper.assertTrue(java.util.Arrays.equals(legacyMisplacedIndex, java.nio.file.Files.readAllBytes(backupFile)),
                "Repeated recovery must not overwrite the preserved original backup");

            // Unknown user or third-party content must survive unchanged.
            java.nio.file.Path unknownShowdown = tempRoot.resolve("unknown");
            java.nio.file.Path unknownSim = unknownShowdown.resolve("sim");
            java.nio.file.Files.createDirectories(unknownSim);
            String unknownSimIndex = "// user-owned showdown sim index\nmodule.exports = { custom: true };\n";
            java.nio.file.Files.writeString(unknownSim.resolve("index.js"), unknownSimIndex);
            standaloneLoader.load(unknownShowdown);
            helper.assertTrue(unknownSimIndex.equals(java.nio.file.Files.readString(unknownSim.resolve("index.js")))
                && !java.nio.file.Files.exists(unknownSim.resolve("index.js.asymmetric-backup")),
                "Unrecognized showdown/sim/index.js must remain untouched and must not be backed up as a legacy file");

            // The normal Cobblemon simulator file is recognized as stock, so startup should not warn about it.
            java.nio.file.Path stockShowdown = tempRoot.resolve("stock");
            java.nio.file.Path stockSim = stockShowdown.resolve("sim");
            java.nio.file.Files.createDirectories(stockSim);
            byte[] stockSimIndex = null;
            try (var zipStream = com.necro.asymmetric.battles.common.showdown.ShowdownLoader.class
                    .getClassLoader().getResourceAsStream("data/cobblemon/showdown.zip")) {
                helper.assertTrue(zipStream != null, "Cobblemon Showdown archive is missing from the test runtime");
                try (var zip = new java.util.zip.ZipInputStream(zipStream)) {
                    java.util.zip.ZipEntry entry;
                    while ((entry = zip.getNextEntry()) != null) {
                        if ("sim/index.js".equals(entry.getName())) {
                            stockSimIndex = zip.readAllBytes();
                            break;
                        }
                    }
                }
            }
            helper.assertTrue(stockSimIndex != null, "Cobblemon Showdown archive does not contain sim/index.js");
            java.nio.file.Files.write(stockSim.resolve("index.js"), stockSimIndex);
            standaloneLoader.load(stockShowdown);
            helper.assertTrue(java.util.Arrays.equals(stockSimIndex, java.nio.file.Files.readAllBytes(stockSim.resolve("index.js")))
                && !java.nio.file.Files.exists(stockSim.resolve("index.js.asymmetric-backup")),
                "A stock Cobblemon sim/index.js must remain unchanged and must not be treated as a recovery case");
            String rootIndex = java.nio.file.Files.readString(existingShowdown.resolve("index.js"));
            helper.assertTrue(rootIndex.contains("function receiveConditionData") && rootIndex.contains("conditionCache.delete"),
                "Standalone Asymmetric Battles must write receiveConditionData with cache invalidation to showdown/index.js");

            // 2. Fresh installation with Genesis Forms enabled
            java.nio.file.Path genesisShowdown = tempRoot.resolve("genesis");
            var genesisLoader = new com.necro.asymmetric.battles.common.showdown.ShowdownLoader() {
                @Override protected boolean isMegaShowdownLoaded() { return false; }
                @Override protected boolean isGenesisFormsLoaded() { return true; }
            };
            genesisLoader.load(genesisShowdown);
            String genesisIndex = java.nio.file.Files.readString(genesisShowdown.resolve("index.js"));
            helper.assertTrue(genesisIndex.contains("GenesisForms Note") && genesisIndex.contains("function receiveConditionData")
                && genesisIndex.contains("conditionCache.delete"),
                "Genesis Forms mode must install genesisforms/index.js into showdown/index.js with conditionCache invalidation");

            // 3. Installation with Mega Showdown enabled (preserves MSD root index.js, installs MSD sim files)
            java.nio.file.Path msdShowdown = tempRoot.resolve("msd");
            java.nio.file.Files.createDirectories(msdShowdown);
            java.nio.file.Files.writeString(
                msdShowdown.resolve("index.js"),
                "// MSD_INDEX_MARKER\nfunction receiveCustomGmaxMove() {}\nfunction receiveConditionData(conditionId, conditionData) {\n  conditions.Conditions[conditionId] = eval(`(${conditionData})`);\n}\n"
            );
            var msdLoader = new com.necro.asymmetric.battles.common.showdown.ShowdownLoader() {
                @Override protected boolean isMegaShowdownLoaded() { return true; }
                @Override protected boolean isGenesisFormsLoaded() { return false; }
            };
            msdLoader.load(msdShowdown);
            String msdIndex = java.nio.file.Files.readString(msdShowdown.resolve("index.js"));
            helper.assertTrue(msdIndex.contains("MSD_INDEX_MARKER") && msdIndex.contains("conditionCache.delete"),
                "Mega Showdown mode must preserve Mega Showdown's showdown/index.js and ensure conditionCache invalidation");
            helper.assertTrue(java.nio.file.Files.exists(msdShowdown.resolve("sim/battle.js")),
                "Mega Showdown mode must install compat sim/battle.js");

            helper.succeed();
        } finally {
            try (var stream = java.nio.file.Files.walk(tempRoot)) {
                stream.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                    try { java.nio.file.Files.deleteIfExists(p); } catch (Exception ignored) {}
                });
            }
        }
    }

    @GameTest(maxTicks = 20000)
    public void raidBattleExecutesShowdownScriptsSharedDamageShieldReloadAndCleanup(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var playerPos = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        player.setPos(playerPos.x, playerPos.y, playerPos.z);

        var party = com.cobblemon.mod.common.util.PlayerExtensionsKt.party(player);
        party.clearParty();
        var lead = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse(
            "pikachu level=100 hp_iv=31 attack_iv=31 defence_iv=31 special_attack_iv=31 special_defence_iv=31 speed_iv=31"
        ).create();
        lead.getMoveSet().clear();
        lead.getMoveSet().setMove(0, com.cobblemon.mod.common.api.moves.Moves.INSTANCE.getByNameOrDummy("swift").create());
        lead.heal();
        party.add(lead);

        java.util.concurrent.atomic.AtomicReference<Throwable> asyncError = new java.util.concurrent.atomic.AtomicReference<>();
        java.util.concurrent.atomic.AtomicInteger step = new java.util.concurrent.atomic.AtomicInteger(0);
        java.util.concurrent.atomic.AtomicReference<Float> damage1Ref = new java.util.concurrent.atomic.AtomicReference<>(0f);
        java.util.concurrent.atomic.AtomicReference<Float> damage2Ref = new java.util.concurrent.atomic.AtomicReference<>(0f);
        java.util.concurrent.atomic.AtomicReference< com.necro.raid.dens.common.raids.RaidSession > session1Ref = new java.util.concurrent.atomic.AtomicReference<>();
        java.util.concurrent.atomic.AtomicReference< com.necro.raid.dens.common.raids.RaidSession > session2Ref = new java.util.concurrent.atomic.AtomicReference<>();
        java.util.concurrent.atomic.AtomicReference< com.cobblemon.mod.common.api.battles.model.PokemonBattle > battle1Ref = new java.util.concurrent.atomic.AtomicReference<>();
        java.util.concurrent.atomic.AtomicReference< com.cobblemon.mod.common.api.battles.model.PokemonBattle > battle2Ref = new java.util.concurrent.atomic.AtomicReference<>();
        java.util.concurrent.atomic.AtomicBoolean action1Sent = new java.util.concurrent.atomic.AtomicBoolean(false);
        java.util.concurrent.atomic.AtomicBoolean action2Sent = new java.util.concurrent.atomic.AtomicBoolean(false);

        // Verify all 4 conditions exist in Showdown before starting Battle 1
        com.cobblemon.mod.common.Cobblemon.INSTANCE.getShowdownThread().queue(service -> {
            try {
                var graal = (com.cobblemon.mod.common.battles.runner.graal.GraalShowdownService) service;
                var check = graal.getContext().eval("js", """
                    (() => {
                        const dex = Dex.mod('cobblemon');
                        return ['raidboss', 'shield', 'cheerattack', 'cheerdefense']
                            .every(id => dex.conditions.get(id).exists === true);
                    })()
                    """);
                if (!check.asBoolean()) {
                    asyncError.set(new AssertionError("The 4 raid status scripts were not loaded into Showdown Dex"));
                } else {
                    step.set(1);
                }
            } catch (Throwable t) {
                asyncError.set(t);
            }
            return kotlin.Unit.INSTANCE;
        });

        helper.succeedWhen(() -> {
            if (asyncError.get() != null) {
                throw new AssertionError("Async Showdown verification failed", asyncError.get());
            }

            int currentStep = step.get();
            helper.assertTrue(currentStep >= 1, "Waiting for initial Showdown script verification");

            if (currentStep == 1) {
                // Start Raid Session 1 & Battle 1
                var boss = createDeterministicTestBoss("gametest_raid_boss_1");
                UUID raidId1 = UUID.randomUUID();
                var spawnPos = player.position().add(2.0, 0.0, 0.0);
                var session1 = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId1, boss, spawnPos, level);
                RaidHelper.ACTIVE_RAIDS.put(raidId1, session1);
                session1.addPlayer(player);

                var bossEntity1 = boss.getBossEntity(level, session1.raidSync());
                bossEntity1.getPokemon().getMoveSet().clear();
                bossEntity1.getPokemon().getMoveSet().setMove(0, com.cobblemon.mod.common.api.moves.Moves.INSTANCE.getByNameOrDummy("splash").create());
                ((com.necro.raid.dens.common.util.IRaidAccessor) bossEntity1).crd_setRaidId(raidId1);
                bossEntity1.snapTo(spawnPos);
                level.addFreshEntity(bossEntity1);

                var active1 = new com.necro.raid.dens.common.raids.RaidInstance(session1, bossEntity1, true, true);
                session1.setActiveRaid(active1);
                active1.addPlayer(player);

                var startResult = com.necro.raid.dens.common.raids.RaidBuilder.build(player, bossEntity1, lead.getUuid(), boss, boss);
                if (!(startResult instanceof com.cobblemon.mod.common.battles.SuccessfulBattleStart success)) {
                    throw new AssertionError("Failed to start Raid Battle 1: " + startResult);
                }
                var battle1 = success.getBattle();
                active1.addBattle(player, battle1);
                new com.necro.raid.dens.common.showdown.events.ShowdownEvents.ShieldAddShowdownEvent().send(battle1);
                new com.necro.raid.dens.common.showdown.events.ShowdownEvents.CheerAttackShowdownEvent("gametest").send(battle1);

                session1Ref.set(session1);
                battle1Ref.set(battle1);
                step.set(2);
                helper.assertTrue(false, "Waiting for Battle 1 turn");
            }

            if (currentStep == 2) {
                var session1 = session1Ref.get();
                var active1 = session1.getActive();
                var battle1 = battle1Ref.get();
                session1.tick();

                var playerActor = battle1.getSide1().getActors()[0];
                if (!action1Sent.get() && playerActor.getMustChoose() && playerActor.getRequest() != null
                    && battle1.getDispatchResult().canProceed() && battle1.getDispatches().isEmpty()) {
                    playerActor.setActionResponses(List.of(new com.cobblemon.mod.common.battles.MoveActionResponse("swift", null, null)));
                    battle1.checkForInputDispatch();
                    action1Sent.set(true);
                }

                float dmg1 = active1.getMaxHealth() - active1.getCurrentHealth();
                var target1 = battle1.getSide2().getActivePokemon().getFirst().getBattlePokemon();
                helper.assertTrue(dmg1 > 0f,
                    "Waiting for -raiddamage in Battle 1 (started=" + battle1.getStarted()
                        + ", ended=" + battle1.getEnded()
                        + ", raidActive=" + (session1.getActive() == active1)
                        + ", battleSession=" + (((com.necro.raid.dens.common.util.IRaidBattle) battle1).crd_getRaidSession() == session1)
                        + ", target=" + (target1 == null ? "null" : target1.getName().getString())
                        + ", targetEntity=" + (target1 == null ? "null" : target1.getEntity())
                        + ", targetIsRaidBoss=" + (target1 != null && target1.getEntity() != null
                            && ((com.necro.raid.dens.common.util.IRaidAccessor) target1.getEntity()).crd_isRaidBoss())
                        + ", mustChoose=" + playerActor.getMustChoose()
                        + ", request=" + playerActor.getRequest()
                        + ", responseSent=" + action1Sent.get()
                        + ", dispatches=" + battle1.getDispatches().size()
                        + ", dispatchReady=" + battle1.getDispatchResult().canProceed()
                        + ", dispatchResult=" + battle1.getDispatchResult().getClass().getName()
                        + ", messages=" + battle1.getShowdownMessages().stream().skip(Math.max(0, battle1.getShowdownMessages().size() - 12)).toList() + ")");

                // Verify shield.js onStart emitted |-status|...|shield and raidboss.js protected vanilla HP
                var bossBattlePokemon = battle1.getSide2().getActivePokemon().getFirst().getBattlePokemon();
                helper.assertTrue(bossBattlePokemon != null && bossBattlePokemon.getEffectedPokemon().getCurrentHealth() > 0,
                    "raidboss.js must intercept damage so boss does not faint in Showdown before shared HP reaches 0");
                helper.assertTrue(battle1.getShowdownMessages().stream().anyMatch(m -> m.contains("|-status|") && m.contains("|shield")),
                    "shield.js onStart must emit |-status|...|shield in Showdown");

                damage1Ref.set(dmg1);

                // Finish Raid 1 by reducing remaining shared health to 0 and completing session
                active1.syncHealth(player, battle1, active1.getCurrentHealth());
                session1.stopRaid(true);
                step.set(3);
                helper.assertTrue(false, "Waiting for Raid 1 cleanup");
            }

            if (currentStep == 3) {
                var session1 = session1Ref.get();
                session1.tick();
                helper.assertTrue(session1.isFinished() && !RaidHelper.ACTIVE_RAIDS.containsKey(session1.getRaid()) && battle1Ref.get().getEnded(),
                    "Waiting for Raid 1 session & battle to finish and clean up");
                helper.assertTrue(session1.getRaidState() == RaidState.SUCCESS, "Defeating raid boss must mark session as SUCCESS");

                // Step 3 -> 4: Reload cheerattack (which is now cached in conditionCache from Battle 1!) with a 4.0x multiplier
                step.set(4);
                com.cobblemon.mod.common.Cobblemon.INSTANCE.getShowdownThread().queue(service -> {
                    try {
                        var graal = (com.cobblemon.mod.common.battles.runner.graal.GraalShowdownService) service;
                        boolean wasCached = graal.getContext().eval("js", "Dex.mod('cobblemon').conditions.conditionCache.has('cheerattack')").asBoolean();
                        if (!wasCached) {
                            asyncError.set(new AssertionError("Expected cheerattack to be cached in conditionCache after Battle 1"));
                            return kotlin.Unit.INSTANCE;
                        }
                        var receiver = graal.getContext().getBindings("js").getMember("receiveConditionData");
                        receiver.execute("cheerattack", """
                            {
                                name: 'cheerattack',
                                onModifyAtkPriority: 1,
                                onModifyAtk(atk) { return this.chainModify(4.0); },
                                onModifySpAPriority: 1,
                                onModifySpA(spa) { return this.chainModify(4.0); }
                            }
                            """);
                        boolean stillCached = graal.getContext().eval("js", "Dex.mod('cobblemon').conditions.conditionCache.has('cheerattack')").asBoolean();
                        if (stillCached) {
                            asyncError.set(new AssertionError("receiveConditionData did not invalidate conditionCache for cheerattack"));
                            return kotlin.Unit.INSTANCE;
                        }
                        step.set(5);
                    } catch (Throwable t) {
                        asyncError.set(t);
                    }
                    return kotlin.Unit.INSTANCE;
                });
                helper.assertTrue(false, "Waiting for Showdown condition reload");
            }

            if (currentStep == 4) {
                helper.assertTrue(false, "Waiting for Showdown thread reload");
            }

            if (currentStep == 5) {
                // Start Raid Session 2 & Battle 2 with identical Pokémon & Boss to verify reloaded 4.0x cheerattack
                lead.heal();
                var boss2 = createDeterministicTestBoss("gametest_raid_boss_2");
                UUID raidId2 = UUID.randomUUID();
                var spawnPos2 = player.position().add(2.0, 0.0, 0.0);
                var session2 = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId2, boss2, spawnPos2, level);
                RaidHelper.ACTIVE_RAIDS.put(raidId2, session2);
                session2.addPlayer(player);

                var bossEntity2 = boss2.getBossEntity(level, session2.raidSync());
                bossEntity2.getPokemon().getMoveSet().clear();
                bossEntity2.getPokemon().getMoveSet().setMove(0, com.cobblemon.mod.common.api.moves.Moves.INSTANCE.getByNameOrDummy("splash").create());
                ((com.necro.raid.dens.common.util.IRaidAccessor) bossEntity2).crd_setRaidId(raidId2);
                bossEntity2.snapTo(spawnPos2);
                level.addFreshEntity(bossEntity2);

                var active2 = new com.necro.raid.dens.common.raids.RaidInstance(session2, bossEntity2, true, true);
                session2.setActiveRaid(active2);
                active2.addPlayer(player);

                var startResult2 = com.necro.raid.dens.common.raids.RaidBuilder.build(player, bossEntity2, lead.getUuid(), boss2, boss2);
                if (!(startResult2 instanceof com.cobblemon.mod.common.battles.SuccessfulBattleStart success2)) {
                    throw new AssertionError("Failed to start Raid Battle 2: " + startResult2);
                }
                var battle2 = success2.getBattle();
                active2.addBattle(player, battle2);
                new com.necro.raid.dens.common.showdown.events.ShowdownEvents.ShieldAddShowdownEvent().send(battle2);
                new com.necro.raid.dens.common.showdown.events.ShowdownEvents.CheerAttackShowdownEvent("gametest").send(battle2);

                session2Ref.set(session2);
                battle2Ref.set(battle2);
                step.set(6);
                helper.assertTrue(false, "Waiting for Battle 2 turn");
            }

            if (currentStep == 6) {
                var session2 = session2Ref.get();
                var active2 = session2.getActive();
                var battle2 = battle2Ref.get();
                session2.tick();

                var playerActor = battle2.getSide1().getActors()[0];
                if (!action2Sent.get() && playerActor.getMustChoose() && playerActor.getRequest() != null
                    && battle2.getDispatchResult().canProceed() && battle2.getDispatches().isEmpty()) {
                    playerActor.setActionResponses(List.of(new com.cobblemon.mod.common.battles.MoveActionResponse("swift", null, null)));
                    battle2.checkForInputDispatch();
                    action2Sent.set(true);
                }

                float dmg2 = active2.getMaxHealth() - active2.getCurrentHealth();
                var target2 = battle2.getSide2().getActivePokemon().getFirst().getBattlePokemon();
                helper.assertTrue(dmg2 > 0f,
                    "Waiting for -raiddamage in Battle 2 (started=" + battle2.getStarted()
                        + ", ended=" + battle2.getEnded()
                        + ", raidActive=" + (session2.getActive() == active2)
                        + ", battleSession=" + (((com.necro.raid.dens.common.util.IRaidBattle) battle2).crd_getRaidSession() == session2)
                        + ", target=" + (target2 == null ? "null" : target2.getName().getString())
                        + ", targetEntity=" + (target2 == null ? "null" : target2.getEntity())
                        + ", targetIsRaidBoss=" + (target2 != null && target2.getEntity() != null
                            && ((com.necro.raid.dens.common.util.IRaidAccessor) target2.getEntity()).crd_isRaidBoss())
                        + ", health=" + active2.getCurrentHealth() + "/" + active2.getMaxHealth()
                        + ", mustChoose=" + playerActor.getMustChoose()
                        + ", request=" + playerActor.getRequest()
                        + ", responseSent=" + action2Sent.get()
                        + ", dispatches=" + battle2.getDispatches().size()
                        + ", dispatchReady=" + battle2.getDispatchResult().canProceed()
                        + ", dispatchResult=" + battle2.getDispatchResult().getClass().getName()
                        + ", messages=" + battle2.getShowdownMessages().stream().skip(Math.max(0, battle2.getShowdownMessages().size() - 8)).toList() + ")");
                damage2Ref.set(dmg2);
                active2.syncHealth(player, battle2, active2.getCurrentHealth());
                session2.stopRaid(true);
                step.set(7);
                helper.assertTrue(false, "Waiting for Raid 2 cleanup");
            }

            if (currentStep == 7) {
                var session2 = session2Ref.get();
                session2.tick();
                helper.assertTrue(session2.isFinished() && !RaidHelper.ACTIVE_RAIDS.containsKey(session2.getRaid()) && battle2Ref.get().getEnded(),
                    "Waiting for Raid 2 cleanup");
                // Restore canonical datapack status scripts via StatusEffectsReloadListener
                new com.necro.raid.dens.fabric.events.reloader.StatusEffectsReloadListener().onResourceManagerReload(server.getResourceManager());
                float dmg1 = damage1Ref.get();
                float dmg2 = damage2Ref.get();
                helper.assertTrue(dmg2 > dmg1 * 1.8f,
                    "Reloaded cheerattack (4.0x vs 1.5x) must significantly increase raid damage in subsequent battle (dmg1=" + dmg1 + ", dmg2=" + dmg2 + ")");
            }
        });
    }

    private static com.necro.raid.dens.common.data.raid.RaidBoss createDeterministicTestBoss(String name) {
        var boss = new com.necro.raid.dens.common.data.raid.RaidBoss();
        boss.setId(Identifier.fromNamespaceAndPath(MOD_ID, name));
        // Both bosses must have identical defenses, and neither hit may crit:
        // otherwise random IVs, nature and critical hits can overwhelm the
        // multiplier comparison even when the reloaded condition works.
        var props = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse(
            "snorlax level=50 nature=hardy ability=battlearmor hp_iv=31 attack_iv=31 defence_iv=31 special_attack_iv=31 special_defence_iv=31 speed_iv=31"
        );
        boss.setBoss(props);
        boss.setReward(props);
        boss.setTier(com.necro.raid.dens.common.data.raid.RaidTier.TIER_THREE);
        boss.setType(com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
        boss.setBattleFormat(com.necro.raid.dens.common.data.raid.RaidBattleFormat.SINGLES);
        boss.setHealthMulti(10);
        boss.applyDefaults();
        return boss;
    }

    @Override
    public void invokeTestMethod(GameTestHelper helper, Method method) throws ReflectiveOperationException {
        method.invoke(this, helper);
    }
}
