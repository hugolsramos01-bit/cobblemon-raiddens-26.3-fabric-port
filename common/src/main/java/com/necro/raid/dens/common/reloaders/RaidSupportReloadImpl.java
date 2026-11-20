package com.necro.raid.dens.common.reloaders;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.support.RaidSupport;
import net.minecraft.resources.Identifier;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;

public class RaidSupportReloadImpl extends AbstractReloadImpl {
    public RaidSupportReloadImpl() {
        super("raid/support", DataType.JSON);
    }

    @Override
    protected void preLoad() {
        CustomRaidRegistries.RAID_SUPPORT_REGISTRY.clear();
    }

    @Override
    protected void onLoad(Identifier key, JsonObject object) {
        RaidSupport raidSupport = RaidSupport.codec().decode(JsonOps.INSTANCE, object).getOrThrow().getFirst();
        CustomRaidRegistries.RAID_SUPPORT_REGISTRY.register(raidSupport.move(), raidSupport);
    }

    @Override
    protected void onError(Identifier id, Exception e) {
        CobblemonRaidDens.LOGGER.error("Failed to load raid support {}", id, e);
    }

    @Override
    protected void postLoad() {}
}
