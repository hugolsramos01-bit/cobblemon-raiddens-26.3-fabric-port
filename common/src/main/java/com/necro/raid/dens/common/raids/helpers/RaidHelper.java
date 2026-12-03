package com.necro.raid.dens.common.raids.helpers;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.data.raid.RaidResetContext;
import com.necro.raid.dens.common.data.raid.RaidSyncContext;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.RaidState;
import com.necro.raid.dens.common.raids.RequestHandler;
import com.necro.raid.dens.common.raids.rewards.RewardHandler;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class RaidHelper extends SavedData {
    public static RaidHelper INSTANCE;
    private static HolderLookup.Provider REGISTRY_ACCESS;
    private static final SavedDataType<RaidHelper> TYPE = new SavedDataType<>(
        net.minecraft.resources.Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_data"),
        RaidHelper::create,
        CompoundTag.CODEC.xmap(tag -> RaidHelper.load(tag, null), helper -> helper.save(new CompoundTag(), REGISTRY_ACCESS)),
        null
    );
    private static final RaidResetContext INITIAL_GLOBAL_RESET = new RaidResetContext(0, 0, 0);

    public static final Map<UUID, RaidSession> ACTIVE_RAIDS = new HashMap<>();
    public static final Map<UUID, RequestHandler> REQUEST_QUEUE = new HashMap<>();
    public static final Map<UUID, RewardHandler> REWARD_QUEUE = new HashMap<>();

    public static void markRewardsDirty() {
        if (INSTANCE != null) INSTANCE.setDirty();
    }

    private final Map<UUID, Set<UUID>> CLEARED_RAIDS = new HashMap<>();
    private final Map<UUID, RaidState> RAID_CLOSE_QUEUE = new HashMap<>();
    private final Map<UUID, Integer> RECOVERABLE_REGIONS = new HashMap<>();
    private final Map<UUID, Map<Identifier, RaidSyncContext>> RAID_SYNC = new HashMap<>();
    private RaidResetContext GLOBAL_RESET = new RaidResetContext(0, 0, 0);

    public static void initRequest(ServerPlayer host, RaidCrystalBlockEntity blockEntity) {
        if (REQUEST_QUEUE.containsKey(host.getUUID())) return;
        REQUEST_QUEUE.put(host.getUUID(), new RequestHandler(blockEntity));
    }

    public static void addRequest(ServerPlayer host, Player player) {
        UUID uuid = host.getUUID();
        if (!REQUEST_QUEUE.containsKey(uuid)) return;
        REQUEST_QUEUE.get(uuid).addPlayer(player);
    }

    public static RequestHandler getRequest(ServerPlayer host) {
        if (!REQUEST_QUEUE.containsKey(host.getUUID())) return null;
        return REQUEST_QUEUE.get(host.getUUID());
    }

    public static void removeRequests(UUID host) {
        REQUEST_QUEUE.remove(host);
    }

    public static void removePlayerFromRequests(Player player) {
        REQUEST_QUEUE.values().forEach(handler -> handler.removePlayer(player));
    }

    public static boolean hasClearedRaid(UUID raid, Player player) {
        Set<UUID> cleared = INSTANCE.CLEARED_RAIDS.getOrDefault(raid, new HashSet<>());
        return cleared.contains(player.getUUID());
    }

    public static void closeRaid(UUID raid, RaidState raidState, ServerLevel level) {
        RaidSession instance = ACTIVE_RAIDS.remove(raid);
        if (instance == null) return;

        if (raidState == RaidState.CANCELLED) RaidRegionHelper.clearRegion(raid, level);
        else {
            INSTANCE.RAID_CLOSE_QUEUE.put(raid, raidState);
            INSTANCE.setDirty();
        }
    }

    public static void clearRaid(UUID raid, Collection<? extends Player> players) {
        if (!INSTANCE.CLEARED_RAIDS.containsKey(raid)) INSTANCE.CLEARED_RAIDS.put(raid, new HashSet<>());
        for (Player player : players) INSTANCE.CLEARED_RAIDS.get(raid).add(player.getUUID());
        INSTANCE.setDirty();
    }

    public static void resetClearedRaids(UUID raid) {
        if (INSTANCE == null) return;
        INSTANCE.CLEARED_RAIDS.remove(raid);
        INSTANCE.setDirty();
    }

    public static void resetPlayerClearedRaid(UUID raid, UUID player) {
        if (!INSTANCE.CLEARED_RAIDS.containsKey(raid)) return;
        INSTANCE.CLEARED_RAIDS.get(raid).remove(player);
        INSTANCE.setDirty();
    }

    public static void resetPlayerAllClearedRaids(UUID player) {
        INSTANCE.CLEARED_RAIDS.values().forEach(playerSet -> playerSet.remove(player));
        INSTANCE.setDirty();
    }

    public static boolean hasRaidState(UUID raid) {
        return INSTANCE.RAID_CLOSE_QUEUE.containsKey(raid);
    }

    public static RaidState getRaidState(UUID raid) {
        RaidState state = INSTANCE.RAID_CLOSE_QUEUE.remove(raid);
        INSTANCE.setDirty();
        return state;
    }

    public static RaidSyncContext getRaidSync(UUID raid, Identifier boss) {
        return INSTANCE.RAID_SYNC.getOrDefault(raid, new HashMap<>()).get(boss);
    }

    public static void setRaidSync(UUID raid, Identifier boss, RaidSyncContext context) {
        INSTANCE.RAID_SYNC.computeIfAbsent(raid, uuid -> new HashMap<>()).put(boss, context);
        INSTANCE.setDirty();
    }

    public static void clearRaidSync(UUID raid) {
        INSTANCE.RAID_SYNC.remove(raid);
        INSTANCE.setDirty();
    }

    public static RaidResetContext getGlobalCycle() {
        return INSTANCE == null ? INITIAL_GLOBAL_RESET : INSTANCE.GLOBAL_RESET;
    }

    public static void setGlobalCycle(long gameTime) {
        INSTANCE.GLOBAL_RESET = new RaidResetContext(gameTime, INSTANCE.GLOBAL_RESET.globalCycle() + 1);
        INSTANCE.setDirty();
    }

    public static void onServerClose(MinecraftServer server) {
        server.execute(() -> closeAllRaids(server));
    }

    private static void closeAllRaids(MinecraftServer server) {
        new ArrayList<>(ACTIVE_RAIDS.values()).stream().filter(RaidSession::isInDen)
            .forEach(session -> session.cancelRaid(server));
        new ArrayList<>(REQUEST_QUEUE.values()).forEach(handler -> handler.getBlockEntity().closeRaid());
    }

    public static void commonTick(MinecraftServer server) {
        switch (CobblemonRaidDens.CONFIG.reset_mode) {
            case GLOBAL_GAME_TIME -> {
                long current = server.overworld().getGameTime();
                if (current - INSTANCE.GLOBAL_RESET.gameTime() > CobblemonRaidDens.CONFIG.reset_time * 20L) setGlobalCycle(current);
            }
            case GLOBAL_SYSTEM_TIME -> {
                long current = System.currentTimeMillis();
                if (current - INSTANCE.GLOBAL_RESET.systemTime() > CobblemonRaidDens.CONFIG.reset_time * 1000L) setGlobalCycle(current);
            }
            default -> {}
        }

        List<RaidSession> raids = new ArrayList<>(ACTIVE_RAIDS.values());
        raids.forEach(RaidSession::tick);
    }

    public static RaidHelper create() {
        return new RaidHelper();
    }

    public static void initHelper(MinecraftServer server) {
        REGISTRY_ACCESS = server.registryAccess();
        INSTANCE = server.overworld().getDataStorage().computeIfAbsent(TYPE);
        INSTANCE.setDirty();
        RaidRegionHelper.reserveRecoveryIndices(INSTANCE.RECOVERABLE_REGIONS.values());
        var raidLevel = com.necro.raid.dens.common.dimensions.ModDimensions.getRaidDimension(server);
        if (raidLevel != null) {
            for (var entry : new HashMap<>(INSTANCE.RECOVERABLE_REGIONS).entrySet()) {
                try {
                    CobblemonRaidDens.LOGGER.info("Recovering interrupted raid region {}", entry.getKey());
                    RaidRegionHelper.recoverRegion(entry.getValue(), raidLevel);
                    INSTANCE.RECOVERABLE_REGIONS.remove(entry.getKey());
                    if (!INSTANCE.RECOVERABLE_REGIONS.containsValue(entry.getValue()))
                        RaidRegionHelper.releaseRecoveryIndex(entry.getValue());
                    INSTANCE.setDirty();
                } catch (Exception exception) {
                    CobblemonRaidDens.LOGGER.error("Failed to recover interrupted raid region {}", entry.getKey(), exception);
                }
            }
        }
    }

    public static void trackRegion(UUID raid, int index) {
        if (INSTANCE == null) throw new IllegalStateException("Raid saved data is not initialized");
        INSTANCE.RECOVERABLE_REGIONS.put(raid, index);
        INSTANCE.setDirty();
    }

    public static void forgetRegion(UUID raid) {
        if (INSTANCE != null && INSTANCE.RECOVERABLE_REGIONS.remove(raid) != null) INSTANCE.setDirty();
    }

    public static RaidHelper load(CompoundTag compoundTag, HolderLookup.Provider provider) {
        RaidHelper data = create();

        for (Tag t : compoundTag.getListOrEmpty("recoverable_regions")) {
            if (!(t instanceof CompoundTag entry)) continue;
            try {
                UUID raid = UUID.fromString(entry.getStringOr("uuid", ""));
                int index = entry.getIntOr("index", -1);
                if (index >= 0 && index < 1000000) data.RECOVERABLE_REGIONS.put(raid, index);
                else CobblemonRaidDens.LOGGER.error("Invalid interrupted raid region index {}", index);
            } catch (IllegalArgumentException exception) {
                CobblemonRaidDens.LOGGER.error("Invalid interrupted raid region UUID", exception);
            }
        }

        ListTag clearedRaids = compoundTag.getListOrEmpty("cleared_raids");
        for (Tag t : clearedRaids) {
            CompoundTag entry = (CompoundTag) t;
            String uuid = entry.getStringOr("uuid", "");
            if (uuid.isEmpty()) continue;

            Set<UUID> players = new HashSet<>();
            ListTag uuidList = entry.getListOrEmpty("players");
            for (Tag uuidTag : uuidList) {
                if (uuidTag instanceof IntArrayTag intArrayTag) players.add(UUIDUtil.uuidFromIntArray(intArrayTag.getAsIntArray()));
                else if (uuidTag instanceof StringTag stringTag) stringTag.asString().ifPresent(value -> players.add(UUID.fromString(value)));
            }
            data.CLEARED_RAIDS.put(UUID.fromString(uuid), players);
        }

        ListTag raidCloseQueue = compoundTag.getListOrEmpty("raid_close_queue");
        for (Tag t : raidCloseQueue) {
            CompoundTag entry = (CompoundTag) t;
            String uuid = entry.getStringOr("uuid", "");
            if (uuid.isEmpty()) continue;
            RaidState state = RaidState.fromString(entry.getStringOr("state", ""));

            data.RAID_CLOSE_QUEUE.put(UUID.fromString(uuid), state);
        }

        ListTag raidSync = compoundTag.getListOrEmpty("raid_sync");
        for (Tag t : raidSync) {
            CompoundTag entry = (CompoundTag) t;
            String raid = entry.getStringOr("uuid", "");
            if (raid.isEmpty() || entry.getStringOr("boss", "").isEmpty()) continue;
            Identifier boss = Identifier.parse(entry.getStringOr("boss", ""));
            RaidSyncContext context = RaidSyncContext.load(entry.getCompoundOrEmpty("context"));

            data.RAID_SYNC.computeIfAbsent(UUID.fromString(raid), uuid -> new HashMap<>()).put(boss, context);
        }

        REWARD_QUEUE.clear();
        ListTag rewardQueue = compoundTag.getListOrEmpty("reward_queue");
        for (Tag t : rewardQueue) {
            CompoundTag entry = (CompoundTag) t;
            try {
                RewardHandler handler = RewardHandler.deserialize(entry, provider);
                UUID playerUUID = entry.getString("player").map(UUID::fromString)
                    .orElseGet(() -> entry.getIntArray("player").map(UUIDUtil::uuidFromIntArray).orElseThrow());
                REWARD_QUEUE.put(playerUUID, handler);
            } catch (Exception e) {
                CobblemonRaidDens.LOGGER.error("Failed to load reward handler", e);
            }
        }

        data.GLOBAL_RESET = RaidResetContext.load(compoundTag.getCompoundOrEmpty("global_reset"));

        return data;
    }

    public @NotNull CompoundTag save(@NotNull CompoundTag compoundTag, HolderLookup.@NotNull Provider provider) {
        ListTag recoverableRegions = new ListTag();
        for (var entry : RECOVERABLE_REGIONS.entrySet()) {
            CompoundTag region = new CompoundTag();
            region.putString("uuid", entry.getKey().toString());
            region.putInt("index", entry.getValue());
            recoverableRegions.add(region);
        }
        compoundTag.put("recoverable_regions", recoverableRegions);
        ListTag clearedRaidsTag = new ListTag();
        for (Map.Entry<UUID, Set<UUID>> entry : CLEARED_RAIDS.entrySet()) {
            CompoundTag e = new CompoundTag();
            e.putString("uuid", entry.getKey().toString());

            ListTag uuidList = new ListTag();
            for (UUID uuid : entry.getValue()) {
                uuidList.add(new IntArrayTag(UUIDUtil.uuidToIntArray(uuid)));
            }
            e.put("players", uuidList);

            clearedRaidsTag.add(e);
        }
        compoundTag.put("cleared_raids", clearedRaidsTag);

        ListTag raidCloseQueue = new ListTag();
        for (Map.Entry<UUID, RaidState> entry : RAID_CLOSE_QUEUE.entrySet()) {
            CompoundTag e = new CompoundTag();
            e.putString("uuid", entry.getKey().toString());
            e.putString("state", entry.getValue().getSerializedName());

            raidCloseQueue.add(e);
        }
        compoundTag.put("raid_close_queue", raidCloseQueue);

        ListTag raidSync = new ListTag();
        for (Map.Entry<UUID, Map<Identifier, RaidSyncContext>> entry : RAID_SYNC.entrySet()) {
            for (Map.Entry<Identifier, RaidSyncContext> context : entry.getValue().entrySet()) {
                CompoundTag e = new CompoundTag();
                e.putString("uuid", entry.getKey().toString());
                e.putString("boss", context.getKey().toString());
                e.put("context", context.getValue().save(new CompoundTag()));

                raidSync.add(e);
            }
        }
        compoundTag.put("raid_sync", raidSync);

        ListTag rewardQueueTag = new ListTag();
        for (RewardHandler handler : REWARD_QUEUE.values()) {
            rewardQueueTag.add(handler.serialize(provider));
        }
        compoundTag.put("reward_queue", rewardQueueTag);

        compoundTag.put("global_reset", GLOBAL_RESET.save(new CompoundTag()));

        return compoundTag;
    }

    @SuppressWarnings("ConstantConditions")
    public static SavedDataType<RaidHelper> type() {
        return TYPE;
    }
}
