package com.necro.raid.dens.common.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.data.raid.RaidCycleMode;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;

public class RaidDenFeature implements Feature {
    private static final RaidTier[] TIERS = RaidTier.values();
    private static final RaidType[] TYPES = RaidType.values();
    public static final MapCodec<RaidDenFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
        .group(BlockState.CODEC.fieldOf("state").forGetter(feature -> feature.blockState))
        .apply(instance, RaidDenFeature::new));
    protected final BlockState blockState;

    public RaidDenFeature(BlockState blockState) { this.blockState = blockState; }

    @Override
    public MapCodec<? extends Feature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (!CobblemonRaidDens.CONFIG.enable_spawning || !hasPresentTier() || !hasPresentType() || level.isClientSide()) return false;
        String dimension = level.getLevel().dimension().identifier().toString();
        int chance = CobblemonRaidDens.CONFIG.dimension_spawn_rate.getOrDefault(dimension, 0);
        if (chance < 1 || random.nextInt(chance) != 0) return false;
        BlockPos pos = checkAdditionalRequirements(level, origin);
        if (pos == null) return false;
        BlockState state = this.blockState;
        RaidCycleMode cycleMode = CobblemonRaidDens.CONFIG.cycle_mode;
        if (!cycleMode.canCycleTier()) state = state.setValue(RaidCrystalBlock.RAID_TIER, RaidTier.getWeightedRandom(random, level.getLevel()));
        if (!cycleMode.canCycleType()) state = state.setValue(RaidCrystalBlock.RAID_TYPE, RaidType.getRandom(random));
        level.setBlock(pos, state, 2);
        return true;
    }

    private static boolean hasPresentTier() {
        for (RaidTier tier : TIERS) if (tier.isPresent()) return true;
        return false;
    }

    private static boolean hasPresentType() {
        for (RaidType type : TYPES) if (type.isPresent()) return true;
        return false;
    }

    protected BlockPos checkAdditionalRequirements(LevelAccessor level, BlockPos pos) {
        if (!level.isEmptyBlock(pos)) return null;
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return null;
        return pos;
    }
}
