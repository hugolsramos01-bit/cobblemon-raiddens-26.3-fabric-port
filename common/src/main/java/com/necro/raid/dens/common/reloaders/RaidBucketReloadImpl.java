package com.necro.raid.dens.common.reloaders;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.raid.RaidBucket;
import net.minecraft.resources.Identifier;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;

public class RaidBucketReloadImpl extends AbstractReloadImpl {
    public RaidBucketReloadImpl() {
        super("raid/bucket", DataType.JSON);
    }

    @Override
    protected void preLoad() {
        CobblemonRaidDens.LOGGER.info("Registering raid buckets");
        CustomRaidRegistries.RAID_BUCKET_REGISTRY.clear();
    }

    @Override
    protected void onLoad(Identifier key, JsonObject object) {
        RaidBucket bucket = RaidBucket.codec().decode(JsonOps.INSTANCE, object).getOrThrow().getFirst();
        bucket.setId(key);
        CustomRaidRegistries.RAID_BUCKET_REGISTRY.register(key, bucket);
    }

    @Override
    protected void onError(Identifier id, Exception e) {
        CobblemonRaidDens.LOGGER.error("Failed to load raid bucket {}", id, e);
    }

    @Override
    protected void postLoad() {
        CobblemonRaidDens.LOGGER.info("Registered {} raid buckets", CustomRaidRegistries.RAID_BUCKET_REGISTRY.keySet().size());
    }
}
