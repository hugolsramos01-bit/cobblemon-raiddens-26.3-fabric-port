package com.necro.raid.dens.common.compat.jade;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

/** Server-only data provider; Jade requires this to be separate from client components. */
public enum RaidCrystalDataProvider implements IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override
    public void appendServerData(CompoundTag compoundTag, BlockAccessor accessor) {
        BlockEntity blockEntity = accessor.getBlockEntity();
        if (!(blockEntity instanceof RaidCrystalBlockEntity raidCrystal)) return;

        if (raidCrystal.getPlayerCount() > 0) compoundTag.putInt("player_count", raidCrystal.getPlayerCount());
        if (raidCrystal.getTicksUntilNextReset() > 0) compoundTag.putString("next_reset", this.formatTicks(raidCrystal.getTicksUntilNextReset()));
    }

    private String formatTicks(long ticks) {
        int totalSeconds = (int) ticks / 20;

        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;

        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    @Override
    public Identifier getUid() {
        return Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_crystal");
    }
}
