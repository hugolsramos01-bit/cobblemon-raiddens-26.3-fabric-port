package com.necro.raid.dens.common.loot.context;

import com.necro.raid.dens.common.CobblemonRaidDens;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.context.ContextKey;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public class RaidLootContexts {
    public static final ContextKey<ItemStack> RAID_POUCH = new ContextKey<>(Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_pouch"));
    public static final ContextKey<Boolean> BONUS_LOOT = new ContextKey<>(Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "bonus_loot"));
    public static final ContextKeySet RAID_POUCH_USE = new ContextKeySet.Builder()
        .required(RAID_POUCH)
        .optional(BONUS_LOOT)
        .optional(LootContextParams.THIS_ENTITY)
        .build();
}
