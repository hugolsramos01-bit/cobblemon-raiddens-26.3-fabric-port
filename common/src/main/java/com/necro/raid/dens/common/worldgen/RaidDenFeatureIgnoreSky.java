package com.necro.raid.dens.common.worldgen;

import com.necro.raid.dens.common.blocks.BlockTags;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;

public class RaidDenFeatureIgnoreSky extends RaidDenFeature {
    public static final MapCodec<RaidDenFeatureIgnoreSky> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
        .group(BlockState.CODEC.fieldOf("state").forGetter(feature -> feature.blockState))
        .apply(instance, RaidDenFeatureIgnoreSky::new));

    public RaidDenFeatureIgnoreSky(BlockState blockState) {
        super(blockState);
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    protected BlockPos checkAdditionalRequirements(LevelAccessor level, BlockPos blockPos) {
        BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos(blockPos.getX(), blockPos.getY(), blockPos.getZ());
        BlockPos targetPos = findFirstAirBlockAboveGround(level, mutableBlockPos);
        if (targetPos == null) return null;
        else if (level.getBlockState(targetPos.below()).is(BlockTags.RAID_SPAWNABLE_BLACKLIST)) return null;

        BlockPos.MutableBlockPos mutableBlockPos1 = new BlockPos.MutableBlockPos(targetPos.getX(), targetPos.getY(), targetPos.getZ());
        for (int i = 0; i < 3; i++) {
            mutableBlockPos1.move(0, 1, 0);
            if (!level.isEmptyBlock(mutableBlockPos1)) return null;
        }

        return super.checkAdditionalRequirements(level, targetPos);
    }

    private static BlockPos findFirstAirBlockAboveGround(LevelAccessor level, BlockPos.MutableBlockPos mutableBlockPos) {
        do {
            mutableBlockPos.move(0, -1, 0);
            if (level.isOutsideBuildHeight(mutableBlockPos)) return null;
        }
        while(level.isEmptyBlock(mutableBlockPos) || level.getBlockState(mutableBlockPos).is(BlockTags.RAID_SPAWNABLE_BLACKLIST));

        mutableBlockPos.move(0, 1, 0);
        return mutableBlockPos.immutable();
    }
}
