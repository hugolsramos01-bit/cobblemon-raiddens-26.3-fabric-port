package com.necro.raid.dens.fabric.blocks.block;

import com.necro.raid.dens.common.blocks.block.RaidHomeBlock;
import com.necro.raid.dens.fabric.blocks.entity.RaidHomeBlockEntityFabric;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class RaidHomeBlockFabric extends RaidHomeBlock {
    public RaidHomeBlockFabric(Properties settings) {
        super(settings);
    }

    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return new RaidHomeBlockEntityFabric(blockPos, blockState);
    }
}
