package com.necro.raid.dens.common.raids.helpers;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.dimension.RaidAllocation;
import com.necro.raid.dens.common.data.dimension.RaidRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Collection;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

public class RaidRegionHelper {
    private static final int SPACING = 2000;

    private static final Map<UUID, Integer> INDEX_MAP = new HashMap<>();
    private static final Map<Integer, RaidRegion> REGION_MAP = new HashMap<>();
    private static final Set<Integer> RECOVERY_RESERVED = new HashSet<>();

    static void reserveRecoveryIndices(Collection<Integer> indices) {
        RECOVERY_RESERVED.clear();
        RECOVERY_RESERVED.addAll(indices);
    }

    static void releaseRecoveryIndex(int index) {
        RECOVERY_RESERVED.remove(index);
    }

    public static RaidRegion createRegion(UUID raid, Identifier structure, RandomSource random) {
        int index = CobblemonRaidDens.CONFIG.raid_allocation == RaidAllocation.SPIRAL ? getNextIndex() : getRandomIndex(random);
        if (index == -1) return null;

        RaidRegion region = new RaidRegion(coordFromIndex(index), structure);
        RaidHelper.trackRegion(raid, index);
        INDEX_MAP.put(raid, index);
        REGION_MAP.put(index, region);
        return region;
    }

    private static int getNextIndex() {
        OptionalInt optionalIndex = IntStream.range(0, CobblemonRaidDens.CONFIG.raid_cap)
            .filter(i -> !REGION_MAP.containsKey(i) && !RECOVERY_RESERVED.contains(i))
            .findFirst();
        if (optionalIndex.isEmpty()) return -1;
        return optionalIndex.getAsInt();
    }

    private static int getRandomIndex(RandomSource random) {
        int[] indices = IntStream.range(0, CobblemonRaidDens.CONFIG.raid_cap)
            .filter(i -> !REGION_MAP.containsKey(i) && !RECOVERY_RESERVED.contains(i))
            .toArray();
        if (indices.length == 0) return -1;
        return indices[random.nextInt(Math.min(indices.length, 9))];
    }

    public static RaidRegion getRegion(UUID raid) {
        Integer index = INDEX_MAP.get(raid);
        if (index == null) return null;
        return REGION_MAP.get(index);
    }

    public static void clearRegion(UUID raid, ServerLevel level) {
        Integer index = INDEX_MAP.get(raid);
        if (index == null) return;
        if (level == null || !com.necro.raid.dens.common.util.RaidUtils.isRaidDimension(level))
            throw new IllegalStateException("Cannot clear raid region outside the raid dimension");
        RaidRegion region = REGION_MAP.get(index);
        region.clearRegion(level);
        region.removeRegionTicket(level);
        INDEX_MAP.remove(raid);
        REGION_MAP.remove(index);
        RaidHelper.forgetRegion(raid);
    }

    static void recoverRegion(int index, ServerLevel level) {
        RaidRegion region = new RaidRegion(coordFromIndex(index),
            com.necro.raid.dens.common.registry.CustomRaidRegistries.RAID_DEN_REGISTRY.defaultKey());
        region.clearRegion(level);
        region.removeRegionTicket(level);
    }

    private static BlockPos coordFromIndex(int index) {
        if (index == 0) return BlockPos.ZERO;

        int k = (int) Math.ceil((Math.sqrt(index + 1) - 1) / 2);
        int side = 2 * k;
        int start = (2 * k - 1) * (2 * k - 1);
        int t = index - start;

        int x;
        int z;

        if (t < side) {
            x = k;
            z = -k + t;
        }
        else if (t < 2 * side) {
            x = k - (t - side);
            z = k;
        }
        else if (t < 3 * side) {
            x = -k;
            z = k - (t - 2 * side);
        }
        else {
            x = -k + (t - 3 * side);
            z = -k;
        }

        return new BlockPos(x * SPACING, 0, z * SPACING);
    }
}
