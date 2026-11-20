package com.necro.raid.dens.common.reloaders;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

public class RaidTemplateReloadImpl extends AbstractReloadImpl {
    public RaidTemplateReloadImpl() {
        super("structure/raid_den", "structure/", DataType.NBT);
    }

    @Override
    protected void preLoad() {
        CobblemonRaidDens.LOGGER.info("Registering raid den structures");
        CustomRaidRegistries.RAID_DEN_REGISTRY.clear();
    }

    @Override
    protected void onLoad(Identifier key, CompoundTag nbt) {
        if (!nbt.contains("raid_pois")) return;
        CustomRaidRegistries.RAID_DEN_REGISTRY.register(key, nbt.getCompoundOrEmpty("raid_pois"));
    }

    @Override
    protected void onError(Identifier id, Exception e) {
        CobblemonRaidDens.LOGGER.error("Failed to load raid den template {}", id, e);
    }

    @Override
    protected void postLoad() {}
}
