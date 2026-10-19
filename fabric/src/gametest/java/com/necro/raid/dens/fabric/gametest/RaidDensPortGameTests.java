package com.necro.raid.dens.fabric.gametest;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidResetContext;
import com.necro.raid.dens.common.data.raid.RaidSyncContext;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.common.items.item.RaidShardItem;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.RaidState;
import com.necro.raid.dens.fabric.blocks.FabricBlocks;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.gametest.framework.GameTestHelper;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class RaidDensPortGameTests implements CustomTestMethodInvoker {
    private static final String MOD_ID = CobblemonRaidDens.MOD_ID;

    @GameTest
    public void raidCrystalRegistrationAndPlacement(GameTestHelper helper) {
        Identifier blockId = Identifier.fromNamespaceAndPath(MOD_ID, "raid_crystal_block");
        Identifier blockEntityId = Identifier.fromNamespaceAndPath(MOD_ID, "raid_crystal_block_entity");

        helper.assertTrue(BuiltInRegistries.BLOCK.getOptional(blockId).orElse(null) == FabricBlocks.RAID_CRYSTAL_BLOCK,
            "Raid Crystal block must be registered under its stable id");
        helper.assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(blockEntityId).orElse(null) == FabricBlocks.RAID_CRYSTAL_BLOCK_ENTITY,
            "Raid Crystal block entity type must be registered under its stable id");

        BlockState state = FabricBlocks.RAID_CRYSTAL_BLOCK.defaultBlockState()
            .setValue(RaidCrystalBlock.IS_NATURAL, false)
            .setValue(RaidCrystalBlock.CAN_RESET, false);
        helper.setBlock(0, 1, 0, state);
        helper.assertBlockPresent(FabricBlocks.RAID_CRYSTAL_BLOCK, 0, 1, 0);

        BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)));
        helper.assertTrue(blockEntity instanceof RaidCrystalBlockEntity,
            "Placing the ported Raid Crystal must create its registered block entity");
        helper.succeed();
    }

    @GameTest
    public void underchargedRaidShardDoesNotConvert(GameTestHelper helper) {
        int requiredEnergy = CobblemonRaidDens.CONFIG.required_energy;
        helper.assertTrue(requiredEnergy > 0, "Raid shard charge threshold must be positive for the test");

        ItemStack shard = ModItems.RAID_SHARD.value().getDefaultInstance();
        shard.set(ModComponents.RAID_ENERGY.value(), requiredEnergy - 1);

        ItemStack result = RaidShardItem.createConversionResult(shard);
        helper.assertTrue(result.isEmpty(), "An undercharged shard must not produce a Raid Crystal");
        helper.assertTrue(shard.is(ModItems.RAID_SHARD),
            "An undercharged shard must remain in the player's hand");
        helper.assertTrue(RaidShardItem.getRaidEnergy(shard) == requiredEnergy - 1,
            "Rejecting the use must not change shard energy");
        helper.succeed();
    }

    @GameTest
    public void fullyChargedRaidShardConvertsToCrystal(GameTestHelper helper) {
        int requiredEnergy = CobblemonRaidDens.CONFIG.required_energy;
        helper.assertTrue(requiredEnergy > 0, "Raid shard charge threshold must be positive for the test");

        ItemStack shard = ModItems.RAID_SHARD.value().getDefaultInstance();
        shard.set(ModComponents.RAID_ENERGY.value(), requiredEnergy);

        ItemStack result = RaidShardItem.createConversionResult(shard);
        helper.assertTrue(result.is(FabricBlocks.RAID_CRYSTAL_BLOCK.asItem()),
            "A fully charged shard must turn into a Raid Crystal");
        helper.succeed();
    }

    @GameTest
    public void raidProgressAndResetStateSurviveSavedDataRoundTrip(GameTestHelper helper) {
        RaidHelper previous = RaidHelper.INSTANCE;
        UUID raidId = UUID.randomUUID();
        var player = helper.makeMockServerPlayerInLevel();
        try {
            RaidHelper.INSTANCE = RaidHelper.create();
            RaidHelper.clearRaid(raidId, List.of(player));
            RaidHelper.setGlobalCycle(12_345L);

            var saved = RaidHelper.INSTANCE.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess());
            var restored = RaidHelper.load(saved, helper.getLevel().registryAccess());
            RaidHelper.INSTANCE = restored;
            helper.assertTrue(RaidHelper.hasClearedRaid(raidId, player),
                    "Cleared-raid participation was lost across save/load");
            helper.assertTrue(RaidHelper.getGlobalCycle().gameTime() == 12_345L
                            && RaidHelper.getGlobalCycle().globalCycle() == 1,
                    "Global reset clock/cycle was lost across save/load");

            RaidResetContext reset = new RaidResetContext(99L, 123L, 7L);
            RaidResetContext restoredReset = RaidResetContext.load(reset.save(new net.minecraft.nbt.CompoundTag()));
            helper.assertTrue(reset.equals(restoredReset), "Per-den reset state did not round-trip");

            for (RaidState state : RaidState.values()) {
                helper.assertTrue(RaidState.fromString(state.getSerializedName()) == state,
                        "Persisted raid state did not decode: " + state.getSerializedName());
                helper.assertTrue(RaidState.fromString(state.name()) == state,
                        "Legacy enum raid state did not decode: " + state.name());
            }

            RaidSyncContext sync = new RaidSyncContext(Set.of("tera_water", "gmax"), List.of("surf", "protect"));
            RaidSyncContext restoredSync = RaidSyncContext.load(sync.save(new net.minecraft.nbt.CompoundTag()));
            helper.assertTrue(sync.aspects().equals(restoredSync.aspects()) && sync.moves().equals(restoredSync.moves()),
                    "Raid boss aspects/moves were not preserved by sync serialization");
            helper.succeed();
        } finally {
            RaidHelper.INSTANCE = previous;
        }
    }

    @Override
    public void invokeTestMethod(GameTestHelper helper, Method method) throws ReflectiveOperationException {
        method.invoke(this, helper);
    }
}
