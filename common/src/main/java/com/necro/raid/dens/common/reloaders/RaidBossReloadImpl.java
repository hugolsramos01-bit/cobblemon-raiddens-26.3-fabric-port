package com.necro.raid.dens.common.reloaders;

import com.google.gson.JsonObject;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import net.minecraft.resources.Identifier;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.registry.generator.RaidGenerator;

public class RaidBossReloadImpl extends AbstractReloadImpl {
    public RaidBossReloadImpl() {
        super("raid/boss", DataType.JSON);
    }

    @Override
    protected void preLoad() {
        CobblemonRaidDens.LOGGER.info("Registering raid bosses");
        CustomRaidRegistries.RAID_REGISTRY.clear();
    }

    @Override
    protected void onLoad(Identifier key, JsonObject object) {
        RaidBoss raidBoss = RaidBoss.GSON.fromJson(object, RaidBoss.class);
        raidBoss.setId(key);
        raidBoss.applyDefaults();
        CustomRaidRegistries.RAID_REGISTRY.register(raidBoss);
        RaidGenerator.INSTANCE.add(raidBoss.getReward().getSpecies());
    }

    @Override
    protected void onError(Identifier id, Exception e) {
        CobblemonRaidDens.LOGGER.error("Failed to load raid boss {}", id, e);
    }

    @Override
    protected void postLoad() {
        RaidGenerator.INSTANCE.generate();
        CobblemonRaidDens.LOGGER.info("Loaded {} raid bosses", CustomRaidRegistries.RAID_REGISTRY.getAll().size());
    }
}
