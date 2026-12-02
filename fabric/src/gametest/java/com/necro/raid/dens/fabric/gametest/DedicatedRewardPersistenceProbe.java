package com.necro.raid.dens.fabric.gametest;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.rewards.RewardHandler;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import java.util.UUID;

/** Opt-in probe packaged separately for an isolated, multi-process restart audit. */
public final class DedicatedRewardPersistenceProbe implements ModInitializer {
    private static final UUID PLAYER = UUID.fromString("63fda8b8-3afd-4747-b674-9f82af482a20");
    private static final UUID RAID = UUID.fromString("1ff2244a-d2ca-4c02-9abd-afbfdf49e709");

    @Override public void onInitialize() {
        String mode = System.getProperty("raiddens.persistenceProbe", "off");
        if (mode.equals("off")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            try {
                if (mode.equals("shutdown-prepare")) {
                    var level = com.necro.raid.dens.common.dimensions.ModDimensions.getRaidDimension(server);
                    if (level == null) throw new AssertionError("Raid dimension is missing");
                    var config = com.necro.raid.dens.common.CobblemonRaidDens.CONFIG;
                    var previous = config.raid_allocation;
                    var overworld = server.overworld();
                    var pos = new net.minecraft.core.BlockPos(15, 120, 15);
                    overworld.setBlock(pos, com.necro.raid.dens.common.blocks.ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState(), 3);
                    var crystal = (com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity) overworld.getBlockEntity(pos);
                    var player = new ProbePlayer(server, overworld);
                    var raidId = crystal.getUuid();
                    config.raid_allocation = com.necro.raid.dens.common.data.dimension.RaidAllocation.SPIRAL;
                    var region = com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.createRegion(raidId,
                        CustomRaidRegistries.RAID_DEN_REGISTRY.defaultKey(), level.getRandom());
                    config.raid_allocation = previous;
                    if (region == null || !region.centre().equals(net.minecraft.core.BlockPos.ZERO))
                        throw new AssertionError("Expected an unused zero-index region");
                    region.placeStructure(level);
                    var pokemon = PokemonProperties.Companion.parse("snorlax level=20");
                    var boss = new com.necro.raid.dens.common.data.raid.RaidBoss();
                    boss.setBoss(pokemon);
                    boss.setReward(pokemon);
                    boss.setTier(com.necro.raid.dens.common.data.raid.RaidTier.TIER_THREE);
                    boss.setType(com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
                    boss.applyDefaults();
                    RaidHelper.ACTIVE_RAIDS.put(raidId, new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId, boss));
                    RaidHelper.initRequest(player, crystal);
                    if (!level.getForceLoadedChunks().contains(net.minecraft.world.level.ChunkPos.pack(0, 0)))
                        throw new AssertionError("Region was not force-loaded");
                    System.out.println("[CLOSE-PROBE] SHUTDOWN_PREPARED");
                } else if (mode.equals("shutdown-verify")) {
                    var level = com.necro.raid.dens.common.dimensions.ModDimensions.getRaidDimension(server);
                    if (level == null || level.getForceLoadedChunks().contains(net.minecraft.world.level.ChunkPos.pack(0, 0))
                        || !level.isEmptyBlock(net.minecraft.core.BlockPos.ZERO))
                        throw new AssertionError("Region or force-loaded chunk survived shutdown");
                    System.out.println("[CLOSE-PROBE] SHUTDOWN_VERIFIED");
                } else if (mode.equals("shutdown-active-raid")) {
                    var level = com.necro.raid.dens.common.dimensions.ModDimensions.getRaidDimension(server);
                    if (level == null) throw new AssertionError("Raid dimension is missing");
                    var pos = new net.minecraft.core.BlockPos(12, 120, 12);
                    var overworld = server.overworld();
                    var old = overworld.getBlockState(pos);
                    overworld.setBlock(pos, com.necro.raid.dens.common.blocks.ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState(), 3);
                    var crystal = (com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity) overworld.getBlockEntity(pos);
                    var player = new ProbePlayer(server, overworld);
                    var raidId = crystal.getUuid();
                    var region = com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.createRegion(raidId,
                        CustomRaidRegistries.RAID_DEN_REGISTRY.defaultKey(), level.getRandom());
                    if (region == null) throw new AssertionError("Could not allocate region");
                    var chunk = net.minecraft.world.level.ChunkPos.containing(region.centre());
                    var standaloneId = UUID.randomUUID();
                    try {
                        region.placeStructure(level);
                        var pokemon = PokemonProperties.Companion.parse("snorlax level=20");
                        var boss = new com.necro.raid.dens.common.data.raid.RaidBoss();
                        boss.setBoss(pokemon);
                        boss.setReward(pokemon);
                        boss.setTier(com.necro.raid.dens.common.data.raid.RaidTier.TIER_THREE);
                        boss.setType(com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
                        boss.applyDefaults();
                        var session = new com.necro.raid.dens.common.raids.RaidSession(player.getUUID(), raidId, boss);
                        RaidHelper.ACTIVE_RAIDS.put(raidId, session);
                        var standalone = new com.necro.raid.dens.common.raids.RaidSession(null, standaloneId, boss,
                            net.minecraft.world.phys.Vec3.atBottomCenterOf(pos), overworld);
                        RaidHelper.ACTIVE_RAIDS.put(standaloneId, standalone);
                        RaidHelper.initRequest(player, crystal);
                        try {
                            var closeAll = RaidHelper.class.getDeclaredMethod("closeAllRaids", net.minecraft.server.MinecraftServer.class);
                            closeAll.setAccessible(true);
                            closeAll.invoke(null, server);
                        } catch (NoSuchMethodException oldVersion) {
                            var closeAll = RaidHelper.class.getDeclaredMethod("closeAllRaids");
                            closeAll.setAccessible(true);
                            closeAll.invoke(null);
                        }
                        if (RaidHelper.ACTIVE_RAIDS.containsKey(raidId)
                            || com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.getRegion(raidId) != null
                            || level.getForceLoadedChunks().contains(chunk.pack()) || !RaidHelper.ACTIVE_RAIDS.containsKey(standaloneId))
                            throw new AssertionError("Shutdown left active=" + RaidHelper.ACTIVE_RAIDS.containsKey(raidId)
                                + " region=" + (com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.getRegion(raidId) != null)
                                + " forced=" + level.getForceLoadedChunks().contains(chunk.pack()));
                        System.out.println("[CLOSE-PROBE] SHUTDOWN_RAID_OK");
                    } finally {
                        region.removeRegionTicket(level);
                        if (com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.getRegion(raidId) != null)
                            com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.clearRegion(raidId, level);
                        RaidHelper.ACTIVE_RAIDS.remove(raidId);
                        RaidHelper.ACTIVE_RAIDS.remove(standaloneId);
                        RaidHelper.removeRequests(player.getUUID());
                        overworld.setBlock(pos, old, 3);
                    }
                } else if (mode.equals("cancel-event")) {
                    var ids = CustomRaidRegistries.RAID_REGISTRY.getAll();
                    if (ids.isEmpty()) throw new AssertionError("No registered raid boss");
                    var id = ids.getFirst();
                    CustomRaidRegistries.RAID_REGISTRY.requestRaidBoss(id).whenCompleteAsync((boss, error) -> {
                        if (error != null || boss == null || boss.isEmpty()) {
                            System.err.println("[CLOSE-PROBE] EVENT_FAILED " + error);
                            return;
                        }
                        try {
                            verifyCanceledStartEvent(server, id);
                            System.out.println("[CLOSE-PROBE] CANCEL_EVENT_OK");
                        } catch (Throwable ex) {
                            System.err.println("[CLOSE-PROBE] EVENT_FAILED " + ex);
                            ex.printStackTrace();
                        }
                    }, server);
                } else if (mode.equals("cancel-region")) {
                    var level = com.necro.raid.dens.common.dimensions.ModDimensions.getRaidDimension(server);
                    if (level == null) throw new AssertionError("Raid dimension is missing");
                    var raidId = UUID.randomUUID();
                    var registry = com.necro.raid.dens.common.registry.CustomRaidRegistries.RAID_DEN_REGISTRY;
                    var region = com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.createRegion(
                        raidId, registry.defaultKey(), level.getRandom());
                    if (region == null) throw new AssertionError("Could not allocate a test region");
                    region.placeStructure(level);
                    var chunk = net.minecraft.world.level.ChunkPos.containing(region.centre());
                    if (!level.getForceLoadedChunks().contains(chunk.pack()))
                        throw new AssertionError("Region chunk was not force-loaded");
                    if (!level.getBlockState(region.centre()).is(com.necro.raid.dens.common.blocks.ModBlocks.RAID_HOME_BLOCK.value()))
                        throw new AssertionError("Region home marker was not placed");
                    var pokemon = PokemonProperties.Companion.parse("snorlax level=20");
                    var boss = new com.necro.raid.dens.common.data.raid.RaidBoss();
                    boss.setBoss(pokemon);
                    boss.setReward(pokemon);
                    boss.setTier(com.necro.raid.dens.common.data.raid.RaidTier.TIER_THREE);
                    boss.setType(com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
                    boss.applyDefaults();
                    var session = new com.necro.raid.dens.common.raids.RaidSession(null, raidId, boss);
                    RaidHelper.ACTIVE_RAIDS.put(raidId, session);
                    session.cancelRaid(server);
                    if (!session.isFinished() || RaidHelper.ACTIVE_RAIDS.containsKey(raidId)
                        || com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.getRegion(raidId) != null
                        || RaidHelper.hasRaidState(raidId) || !level.isEmptyBlock(region.centre())
                        || level.getForceLoadedChunks().contains(chunk.pack()))
                        throw new AssertionError("Canceled session or region was not cleaned up");
                    System.out.println("[CLOSE-PROBE] CANCEL_REGION_OK");
                } else if (mode.equals("natural-worldgen") || mode.equals("natural-nether")) {
                    boolean nether = mode.equals("natural-nether");
                    var level = nether ? server.getLevel(net.minecraft.world.level.Level.NETHER) : server.overworld();
                    if (level == null) throw new AssertionError("Requested dimension is missing");
                    var config = com.necro.raid.dens.common.CobblemonRaidDens.CONFIG;
                    boolean oldEnabled = config.enable_spawning;
                    String dimension = nether ? "minecraft:the_nether" : "minecraft:overworld";
                    Integer oldRate = config.dimension_spawn_rate.get(dimension);
                    int generated = 0;
                    int found = 0;
                    try {
                        config.enable_spawning = true;
                        config.dimension_spawn_rate.put(dimension, 1);
                        int firstChunk = nether ? 3600 : 3200;
                        for (int x = firstChunk; x < firstChunk + 6; x++) {
                            for (int z = firstChunk; z < firstChunk + 6; z++) {
                                var chunk = level.getChunk(x, z);
                                generated++;
                                var pos = new net.minecraft.core.BlockPos.MutableBlockPos();
                                for (int bx = x * 16; bx < x * 16 + 16; bx++) for (int bz = z * 16; bz < z * 16 + 16; bz++)
                                for (int y = level.getMinY(); y < level.getMaxY(); y++) {
                                    pos.set(bx, y, bz);
                                    var state = chunk.getBlockState(pos);
                                    if (!state.is(com.necro.raid.dens.common.blocks.ModBlocks.RAID_CRYSTAL_BLOCK.value())) continue;
                                    if (!state.getValue(com.necro.raid.dens.common.blocks.block.RaidCrystalBlock.IS_NATURAL))
                                        throw new AssertionError("Generated crystal not marked natural: " + pos);
                                    if (!level.getBiome(pos).is(nether ? com.necro.raid.dens.common.worldgen.ModFeatures.RAID_SPAWNABLE_IGNORE_SKY : com.necro.raid.dens.common.worldgen.ModFeatures.RAID_SPAWNABLE))
                                        throw new AssertionError("Crystal generated outside an eligible biome: " + pos);
                                    if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP))
                                        throw new AssertionError("Generated crystal lacks solid support: " + pos);
                                    if (!(level.getBlockEntity(pos) instanceof com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity))
                                        throw new AssertionError("Generated crystal has no block entity: " + pos);
                                    found++;
                                }
                            }
                        }
                        if (found == 0) throw new AssertionError("No natural crystal found in generated chunks");
                        System.out.println("[CLOSE-PROBE] WORLDGEN_OK dimension=" + dimension + " chunks=" + generated + " crystals=" + found);
                    } finally {
                        config.enable_spawning = oldEnabled;
                        if (oldRate == null) config.dimension_spawn_rate.remove(dimension);
                        else config.dimension_spawn_rate.put(dimension, oldRate);
                    }
                } else if (mode.equals("crystal-close")) {
                    var level = server.overworld();
                    if (com.necro.raid.dens.common.dimensions.ModDimensions.getRaidDimension(server) == null)
                        throw new AssertionError("Raid dimension is missing");
                    var config = com.necro.raid.dens.common.CobblemonRaidDens.CONFIG;
                    boolean previous = config.max_clears_include_fails;
                    try {
                        config.max_clears_include_fails = false;
                        var states = new com.necro.raid.dens.common.raids.RaidState[]{
                            com.necro.raid.dens.common.raids.RaidState.FAILED,
                            com.necro.raid.dens.common.raids.RaidState.SUCCESS};
                        for (int i = 0; i < states.length; i++) {
                            var pos = new net.minecraft.core.BlockPos(i, 120, 0);
                            var old = level.getBlockState(pos);
                            var state = com.necro.raid.dens.common.blocks.ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState()
                                .setValue(com.necro.raid.dens.common.blocks.block.RaidCrystalBlock.IS_NATURAL, false)
                                .setValue(com.necro.raid.dens.common.blocks.block.RaidCrystalBlock.CAN_RESET, false)
                                .setValue(com.necro.raid.dens.common.blocks.block.RaidCrystalBlock.ACTIVE, false);
                            try {
                                level.setBlock(pos, state, 3);
                                var crystal = (com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity) level.getBlockEntity(pos);
                                var raidId = crystal.getUuid();
                                var boss = new com.necro.raid.dens.common.data.raid.RaidBoss();
                                var pokemon = PokemonProperties.Companion.parse("snorlax level=20");
                                boss.setBoss(pokemon);
                                boss.setReward(pokemon);
                                boss.setTier(com.necro.raid.dens.common.data.raid.RaidTier.TIER_THREE);
                                boss.setType(com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
                                boss.applyDefaults();
                                RaidHelper.ACTIVE_RAIDS.put(raidId, new com.necro.raid.dens.common.raids.RaidSession(null, raidId, boss));
                                RaidHelper.closeRaid(raidId, states[i], level);
                                crystal.tick(level, pos, state);
                                if (RaidHelper.hasRaidState(raidId) || crystal.getClears() != (i == 0 ? 0 : 1))
                                    throw new AssertionError("Crystal did not apply " + states[i]);
                            } finally { level.setBlock(pos, old, 3); }
                        }
                    } finally { config.max_clears_include_fails = previous; }
                    System.out.println("[CLOSE-PROBE] CRYSTAL_OK");
                } else if (mode.equals("close-write")) {
                    if (RaidHelper.hasRaidState(RAID)) throw new AssertionError("Close fixture already exists");
                    var ids = CustomRaidRegistries.RAID_REGISTRY.getAll();
                    if (ids.isEmpty()) throw new AssertionError("No raid boss was registered");
                    CustomRaidRegistries.RAID_REGISTRY.requestRaidBoss(ids.getFirst()).whenCompleteAsync((boss, error) -> {
                        if (error != null || boss == null || boss.isEmpty()) {
                            System.err.println("[CLOSE-PROBE] WRITE_FAILED " + error);
                            return;
                        }
                        var session = new com.necro.raid.dens.common.raids.RaidSession(null, RAID, boss.get());
                        RaidHelper.ACTIVE_RAIDS.put(RAID, session);
                        RaidHelper.INSTANCE.setDirty(false);
                        RaidHelper.closeRaid(RAID, com.necro.raid.dens.common.raids.RaidState.FAILED, server.overworld());
                        if (!RaidHelper.INSTANCE.isDirty()) throw new AssertionError("Close queue did not mark data dirty");
                        System.out.println("[CLOSE-PROBE] WRITE_OK");
                    }, server);
                } else if (mode.equals("close-read-remove")) {
                    if (!RaidHelper.hasRaidState(RAID) || RaidHelper.getRaidState(RAID) != com.necro.raid.dens.common.raids.RaidState.FAILED)
                        throw new AssertionError("Failed raid state did not survive restart");
                    System.out.println("[CLOSE-PROBE] READ_REMOVE_OK");
                } else if (mode.equals("close-empty")) {
                    if (RaidHelper.hasRaidState(RAID)) throw new AssertionError("Consumed close state reappeared");
                    System.out.println("[CLOSE-PROBE] EMPTY_OK");
                } else if (mode.equals("write")) {
                    var ids = CustomRaidRegistries.RAID_REGISTRY.getAll();
                    if (ids.isEmpty()) throw new AssertionError("No raid boss was registered");
                    CustomRaidRegistries.RAID_REGISTRY.requestRaidBoss(ids.getFirst()).whenCompleteAsync((boss, error) -> {
                        if (error != null || boss == null || boss.isEmpty()) {
                            System.err.println("[REWARD-PROBE] WRITE_FAILED " + error);
                            return;
                        }
                        Pokemon pokemon = PokemonProperties.Companion.parse("snorlax level=20").create();
                        RaidHelper.REWARD_QUEUE.put(PLAYER, new RewardHandler(boss.get(), PLAYER, pokemon, true, 1.0F));
                        RaidHelper.markRewardsDirty();
                        System.out.println("[REWARD-PROBE] WRITE_OK " + pokemon.getUuid());
                    }, server);
                } else if (mode.equals("read")) {
                    var handler = RaidHelper.REWARD_QUEUE.get(PLAYER);
                    if (handler == null) throw new AssertionError("Pending reward was not restored");
                    var tag = handler.serialize(server.registryAccess());
                    var pokemonTag = tag.getCompound("pokemon_reward").orElseThrow();
                    Pokemon pokemon = new Pokemon().loadFromNBT(server.registryAccess(), pokemonTag);
                    if (!pokemon.getSpecies().getName().equalsIgnoreCase("snorlax") || pokemon.getLevel() != 20
                            || !tag.getStringOr("player", "").equals(PLAYER.toString()) || tag.getFloatOr("catch_rate", 0) != 1.0F)
                        throw new AssertionError("Restored reward contents differ from the saved fixture");
                    System.out.println("[REWARD-PROBE] READ_OK " + pokemon.getUuid());
                } else if (mode.equals("remove")) {
                    if (RaidHelper.REWARD_QUEUE.remove(PLAYER) == null) throw new AssertionError("No reward to remove");
                    RaidHelper.markRewardsDirty();
                    System.out.println("[REWARD-PROBE] REMOVE_OK");
                } else if (mode.equals("empty")) {
                    if (RaidHelper.REWARD_QUEUE.containsKey(PLAYER)) throw new AssertionError("Removed reward reappeared");
                    System.out.println("[REWARD-PROBE] EMPTY_OK");
                } else throw new AssertionError("Unknown probe mode " + mode);
            } catch (Throwable error) {
                System.err.println("[REWARD-PROBE] ERROR " + error);
                error.printStackTrace();
            }
        });
    }

    private static void verifyCanceledStartEvent(net.minecraft.server.MinecraftServer server,
                                                  net.minecraft.resources.Identifier bossId) throws Exception {
        var level = server.overworld();
        var pos = new net.minecraft.core.BlockPos(8, 120, 8);
        var old = level.getBlockState(pos);
        var state = com.necro.raid.dens.common.blocks.ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState();
        level.setBlock(pos, state, 3);
        var crystal = (com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity) level.getBlockEntity(pos);
        crystal.setRaidBoss(bossId, level.getGameTime());
        var player = new ProbePlayer(server, level);
        var previous = com.necro.raid.dens.common.network.RaidDenNetworkMessages.JOIN_RAID;
        com.necro.raid.dens.common.network.RaidDenNetworkMessages.JOIN_RAID = (p, joining) -> {};
        var eventSeen = new java.util.concurrent.atomic.AtomicBoolean();
        java.util.function.Consumer<com.necro.raid.dens.common.events.RaidJoinEvent> cancel = event -> {
            if (!event.isHost() || !RaidHelper.ACTIVE_RAIDS.containsKey(crystal.getUuid())
                || com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.getRegion(crystal.getUuid()) == null)
                throw new AssertionError("Join event fired before session and region existed");
            eventSeen.set(true);
            event.cancel();
        };
        var subscription = com.necro.raid.dens.common.events.RaidEvents.RAID_JOIN.subscribe(
            com.cobblemon.mod.common.api.Priority.HIGHEST, cancel);
        try {
            var method = com.necro.raid.dens.common.blocks.block.RaidCrystalBlock.class.getDeclaredMethod("startRaid",
                net.minecraft.world.entity.player.Player.class, com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity.class);
            method.setAccessible(true);
            if ((boolean) method.invoke(com.necro.raid.dens.common.blocks.ModBlocks.RAID_CRYSTAL_BLOCK.value(), player, crystal))
                throw new AssertionError("Canceled join event started a raid");
            if (!eventSeen.get()) throw new AssertionError("Host join event did not fire");
            if (RaidHelper.ACTIVE_RAIDS.containsKey(crystal.getUuid())
                || com.necro.raid.dens.common.raids.helpers.RaidRegionHelper.getRegion(crystal.getUuid()) != null
                || RaidHelper.hasRaidState(crystal.getUuid()))
                throw new AssertionError("Canceled join left a session, region or close state");
        } finally {
            com.necro.raid.dens.common.events.RaidEvents.RAID_JOIN.unsubscribe(subscription);
            com.necro.raid.dens.common.network.RaidDenNetworkMessages.JOIN_RAID = previous;
            level.setBlock(pos, old, 3);
        }
    }

    private static final class ProbePlayer extends net.minecraft.server.level.ServerPlayer {
        ProbePlayer(net.minecraft.server.MinecraftServer server, net.minecraft.server.level.ServerLevel level) {
            super(server, level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "RaidProbe"),
                net.minecraft.server.level.ClientInformation.createDefault());
        }
        @Override public void sendOverlayMessage(net.minecraft.network.chat.Component message) {}
    }
}
