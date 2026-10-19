package com.necro.raid.dens.common.loot.function;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.common.compat.megashowdown.RaidDensMSDCompat;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.loot.context.RaidLootContexts;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class MaxMushroomsFunction extends LootItemConditionalFunction {
    public static final MapCodec<MaxMushroomsFunction> CODEC = RecordCodecBuilder.mapCodec((instance) -> commonFields(instance)
        .apply(instance, MaxMushroomsFunction::new));

    protected MaxMushroomsFunction(Optional<Holder<LootItemCondition>> condition) {
        super(condition);
    }

    @Override
    public @NotNull MapCodec<MaxMushroomsFunction> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull ItemStack run(@NotNull ItemStack itemStack, @NotNull LootContext lootContext) {
        if (!ModCompat.MEGA_SHOWDOWN.isLoaded()) return ItemStack.EMPTY;

        ItemStack raidPouch = lootContext.getOptional(RaidLootContexts.RAID_POUCH);
        if (raidPouch == null) return ItemStack.EMPTY;

        RaidTier raidTier = raidPouch.get(ModComponents.TIER_COMPONENT.value());
        if (raidTier == null) return ItemStack.EMPTY;
        return RaidDensMSDCompat.getMaxMushroom();
    }

    public static LootItemConditionalFunction.Builder<?> apply() {
        return simpleBuilder(MaxMushroomsFunction::new);
    }
}
