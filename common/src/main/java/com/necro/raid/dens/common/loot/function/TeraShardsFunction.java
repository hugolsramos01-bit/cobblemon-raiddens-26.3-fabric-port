package com.necro.raid.dens.common.loot.function;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.common.compat.megashowdown.RaidDensMSDCompat;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidType;
import com.necro.raid.dens.common.loot.context.RaidLootContexts;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class TeraShardsFunction extends LootItemConditionalFunction {
    public static final MapCodec<TeraShardsFunction> CODEC = RecordCodecBuilder.mapCodec((instance) -> commonFields(instance)
        .apply(instance, TeraShardsFunction::new));

    protected TeraShardsFunction(Optional<Holder<LootItemCondition>> condition) {
        super(condition);
    }

    @Override
    public @NotNull MapCodec<TeraShardsFunction> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull ItemStack run(@NotNull ItemStack itemStack, @NotNull LootContext lootContext) {
        if (!ModCompat.MEGA_SHOWDOWN.isLoaded()) return ItemStack.EMPTY;

        ItemStack raidPouch = lootContext.getOptional(RaidLootContexts.RAID_POUCH);
        if (raidPouch == null) return ItemStack.EMPTY;

        RaidTier raidTier = raidPouch.get(ModComponents.TIER_COMPONENT.value());
        RaidType raidType = raidPouch.get(ModComponents.TYPE_COMPONENT.value());
        if (raidTier == null || raidType == null || raidType == RaidType.NONE) return ItemStack.EMPTY;
        return RaidDensMSDCompat.getTeraShard(raidType);
    }

    public static LootItemConditionalFunction.Builder<?> apply() {
        return simpleBuilder(TeraShardsFunction::new);
    }
}
