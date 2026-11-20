package com.necro.raid.dens.common.worldgen;

import com.necro.raid.dens.common.CobblemonRaidDens;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.Feature;
import com.mojang.serialization.MapCodec;

public class ModFeatures {
    public static MapCodec<? extends Feature> RAID_DEN_FEATURE;
    public static MapCodec<? extends Feature> RAID_DEN_FEATURE_IGNORE_SKY;

    public static final TagKey<Biome> RAID_SPAWNABLE = TagKey.create(
        Registries.BIOME, Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_spawnable")
    );

    public static final TagKey<Biome> RAID_SPAWNABLE_IGNORE_SKY = TagKey.create(
        Registries.BIOME, Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_spawnable_ignore_sky")
    );
}
