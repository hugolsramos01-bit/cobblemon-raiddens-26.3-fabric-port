package com.necro.raid.dens.fabric.loot;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.loot.condition.BonusLootCondition;
import com.necro.raid.dens.common.loot.condition.RaidPouchCondition;
import com.necro.raid.dens.common.loot.condition.RaidLootConditions;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import com.mojang.serialization.MapCodec;

public class FabricLootConditions {
    private static <T extends LootItemCondition> MapCodec<T> register(String name, MapCodec<T> codec) {
        return (MapCodec<T>) Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, name), codec);
    }

    public static void registerLootConditions() {
        RaidLootConditions.RAID_POUCH_CONDITION = register("raid_pouch_condition", RaidPouchCondition.CODEC);
        RaidLootConditions.BONUS_LOOT_CONDITION = register("bonus_loot_condition", BonusLootCondition.CODEC);
    }
}
