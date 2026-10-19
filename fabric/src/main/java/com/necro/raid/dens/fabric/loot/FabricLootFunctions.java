package com.necro.raid.dens.fabric.loot;

import com.mojang.serialization.MapCodec;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.loot.function.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;

public class FabricLootFunctions {
    private static <T extends LootItemFunction> MapCodec<T> register(String name, MapCodec<T> mapCodec) {
        return (MapCodec<T>) Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, name), mapCodec);
    }

    public static void registerLootFunctions() {
        RaidLootFunctions.MAX_MUSHROOMS_FUNCTION = register("max_mushrooms_function", MaxMushroomsFunction.CODEC);
        RaidLootFunctions.TERA_SHARDS_FUNCTION = register("tera_shards_function", TeraShardsFunction.CODEC);
        RaidLootFunctions.GEM_TYPE_FUNCTION = register("gem_type_function", GemTypeFunction.CODEC);
        RaidLootFunctions.SHADOW_SHARDS_FUNCTION = register("shadow_shards_function", ShadowShardsFunction.CODEC);
        RaidLootFunctions.SCENTS_FUNCTION = register("scents_function", ScentsFunction.CODEC);
        RaidLootFunctions.TM_TYPE_FUNCTION = register("tm_type_function", TMTypeFunction.CODEC);
    }
}
