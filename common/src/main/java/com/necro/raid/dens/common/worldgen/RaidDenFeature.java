package com.necro.raid.dens.common.worldgen;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.events.RaidDenSpawnEvent;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.SetRaidBossEvent;
import com.necro.raid.dens.common.data.raid.RaidCycleMode;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidType;
import com.necro.raid.dens.common.registry.RaidBucketRegistry;
import com.necro.raid.dens.common.registry.RaidRegistry;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import kotlin.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.LevelAccessor;

public class RaidDenFeature implements Feature {
    // Enum.values() clones an array on each call; worldgen checks the live
    // presence flags for every attempted chunk, including after data reloads.
    private static final RaidTier[] TIERS = RaidTier.values();
    private static final RaidType[] TYPES = RaidType.values();
    public static final MapCodec<RaidDenFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
        .group(BlockState.CODEC.fieldOf("state").forGetter(feature -> feature.blockState))
        .apply(instance, RaidDenFeature::new));

    protected final BlockState blockState;

    public RaidDenFeature(BlockState blockState) {
        this.blockState = blockState;
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (!CobblemonRaidDens.CONFIG.enable_spawning) return false;
        else if (!hasPresentTier()) return false;
        else if (!hasPresentType()) return false;

        String dimension = level.getLevel().dimension().identifier().toString();
        int chance = CobblemonRaidDens.CONFIG.dimension_spawn_rate.getOrDefault(dimension, 0);
        if (chance < 1) return false;
        if (random.nextInt(chance) != 0) return false;

        if (level.isClientSide()) return false;
        BlockPos blockPos = this.checkAdditionalRequirements(level, origin);
        if (blockPos == null) return false;

        RaidCycleMode cycleMode = CobblemonRaidDens.CONFIG.cycle_mode;
        Identifier bucket = null;
        Identifier location = null;

        if (cycleMode == RaidCycleMode.BUCKET) {
            bucket = RaidBucketRegistry.getRandomBucket(level.getRandom(), level.getBiome(blockPos));
            if (bucket != null) {
                location = RaidBucketRegistry.getBucket(bucket).getRandomRaidBoss(level.getRandom(), level.getLevel());
            }
        }

        if (!RaidRegistry.exists(location)) {
            location = RaidRegistry.getRandomRaidBoss(random, level.getLevel());
        }
        if (!RaidRegistry.exists(location)) return false;

        Pair<RaidTier, RaidType> tierAndType = RaidRegistry.getTierAndType(location);
        level.setBlock(blockPos, blockState
            .setValue(RaidCrystalBlock.RAID_TYPE, tierAndType.getSecond())
            .setValue(RaidCrystalBlock.RAID_TIER, tierAndType.getFirst()), 2);

        BlockEntity blockEntity = level.getBlockEntity(blockPos);
        if (!(blockEntity instanceof RaidCrystalBlockEntity raidCrystal)) return false;
        raidCrystal.setRaidBoss(location, level.getLevel().getGameTime());
        raidCrystal.setRaidBucket(bucket);

        RaidRegistry.requestRaidBoss(location, boss -> {
            SetRaidBossEvent event = new SetRaidBossEvent(boss);
            RaidEvents.SET_RAID_BOSS.emit(event);
            boss = event.getRaidBoss();
            if (boss == null) {
                this.handleError(level, blockPos, null);
                return;
            }

            RaidEvents.RAID_DEN_SPAWN.emit(new RaidDenSpawnEvent(level.getLevel(), blockPos, boss));
        }, (id, error) -> handleError(level, blockPos, id), level.getServer());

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

    private void handleError(WorldGenLevel level, BlockPos blockPos, Identifier boss) {
        BlockEntity blockEntity = level.getBlockEntity(blockPos);
        if (!(blockEntity instanceof RaidCrystalBlockEntity crystal)) return;
        if (boss == null || !boss.equals(crystal.getRaidBossLocation())) return;
        level.setBlock(blockPos, crystal.getBlockState().setValue(RaidCrystalBlock.ACTIVE, false), 2);
    }

    protected BlockPos checkAdditionalRequirements(LevelAccessor level, BlockPos blockPos) {
        if (!level.isEmptyBlock(blockPos)) return null;
        else if (!level.getBlockState(blockPos.below()).isFaceSturdy(level, blockPos.below(), Direction.UP)) return null;
        return blockPos;
    }
}
