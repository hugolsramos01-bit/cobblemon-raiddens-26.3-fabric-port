package com.necro.raid.dens.common.registry;

import com.necro.raid.dens.common.util.DoubleWeightedRandomMap;
import com.necro.raid.dens.common.data.raid.RaidBucket;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;

import java.util.*;

public class RaidBucketRegistry {
    public static Registry<Biome> BIOME_REGISTRY;

    private static final Map<Identifier, RaidBucket> BUCKET_MAP = new HashMap<>();

    public static void register(RaidBucket bucket) {
        BUCKET_MAP.put(bucket.getId(), bucket);
    }

    public static Identifier getRandomBucket(RandomSource random, Holder<Biome> biome) {
        Set<Identifier> candidates = new HashSet<>();
        BUCKET_MAP.forEach((location, bucket) -> {
            if (bucket.isValidBiome(biome)) candidates.add(location);
        });
        if (candidates.isEmpty()) return null;

        DoubleWeightedRandomMap<Identifier> weightedMap = new DoubleWeightedRandomMap<>();
        for (Identifier bucket : candidates) {
            weightedMap.add(bucket, getBucket(bucket).getWeight());
        }
        return weightedMap.getRandom(random).orElse(null);
    }

    public static RaidBucket getBucket(Identifier bucket) {
        return BUCKET_MAP.getOrDefault(bucket, null);
    }

    public static Set<Identifier> getAll() {
        return BUCKET_MAP.keySet();
    }

    public static void clear() {
        BUCKET_MAP.clear();
    }

    public static void init(MinecraftServer server) {
        BIOME_REGISTRY = server.registryAccess().lookupOrThrow(Registries.BIOME);
    }
}
