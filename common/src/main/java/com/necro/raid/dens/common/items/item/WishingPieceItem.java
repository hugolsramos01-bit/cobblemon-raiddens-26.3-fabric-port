package com.necro.raid.dens.common.items.item;

import com.necro.raid.dens.common.blocks.ModBlocks;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;

public final class WishingPieceItem extends Item {
    public WishingPieceItem(Properties properties) {
        super(properties.stacksTo(64)
            .component(ModComponents.MIN_TIER.value(), RaidTier.TIER_ONE)
            .component(ModComponents.MAX_TIER.value(), RaidTier.TIER_SEVEN));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer) || !(level.getBlockEntity(pos) instanceof RaidCrystalBlockEntity den)
                || !level.getBlockState(pos).is(ModBlocks.RAID_CRYSTAL_BLOCK.value())) return InteractionResult.PASS;
        if (!level.getBlockState(pos).getValue(RaidCrystalBlock.CAN_RESET) || den.wishesLeft() == 0) {
            serverPlayer.sendOverlayMessage(Component.translatable("item.cobblemonraiddens.wishing_piece.cannot").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        RaidTier min = stack.getOrDefault(ModComponents.MIN_TIER.value(), RaidTier.TIER_ONE);
        RaidTier max = stack.getOrDefault(ModComponents.MAX_TIER.value(), RaidTier.TIER_SEVEN);
        if (min.ordinal() > max.ordinal()) {
            serverPlayer.sendOverlayMessage(Component.translatable("item.cobblemonraiddens.wishing_piece.invalid_range").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        List<RaidTier> tiers = new ArrayList<>();
        double totalWeight = 0;
        for (int i = min.ordinal(); i <= max.ordinal(); i++) {
            RaidTier tier = RaidTier.values()[i];
            if (tier.isPresent()) { tiers.add(tier); totalWeight += Math.max(0, tier.getWeight(level)); }
        }
        if (tiers.isEmpty() || totalWeight <= 0) return InteractionResult.FAIL;
        double roll = serverPlayer.getRandom().nextDouble() * totalWeight;
        RaidTier tier = tiers.getFirst();
        for (RaidTier candidate : tiers) {
            roll -= Math.max(0, candidate.getWeight(level));
            if (roll < 0) { tier = candidate; break; }
        }
        Identifier bossId = CustomRaidRegistries.RAID_REGISTRY.getRandomRaidBoss(serverPlayer.getRandom(), level, tier, null, null, null);
        if (bossId == null) return InteractionResult.FAIL;
        CustomRaidRegistries.RAID_REGISTRY.requestRaidBoss(bossId).whenCompleteAsync((result, error) -> {
            if (error != null || result.isEmpty() || den.isRemoved() || den.wishesLeft() == 0
                    || level.getBlockEntity(pos) != den || !level.getBlockState(pos).is(ModBlocks.RAID_CRYSTAL_BLOCK.value())
                    || !level.getBlockState(pos).getValue(RaidCrystalBlock.CAN_RESET)
                    || serverPlayer.level() != level || serverPlayer.getItemInHand(context.getHand()) != stack || stack.isEmpty()) return;
            if (!den.tryGenerateRaidBoss(result.get(), level, pos, level.getBlockState(pos), true)) return;
            stack.consume(1, serverPlayer);
            serverPlayer.awardStat(Stats.ITEM_USED.get(this));
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.8F + serverPlayer.getRandom().nextFloat() * 0.4F);
        }, serverPlayer.level().getServer());
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.cobblemonraiddens.wishing_piece.tooltip").withStyle(ChatFormatting.GRAY));
        RaidTier min = stack.getOrDefault(ModComponents.MIN_TIER.value(), RaidTier.TIER_ONE);
        RaidTier max = stack.getOrDefault(ModComponents.MAX_TIER.value(), RaidTier.TIER_SEVEN);
        if (min != RaidTier.TIER_ONE || max != RaidTier.TIER_SEVEN) {
            tooltip.accept(Component.translatable("item.cobblemonraiddens.wishing_piece.tooltip.min", min.getStars()).withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("item.cobblemonraiddens.wishing_piece.tooltip.max", max.getStars()).withStyle(ChatFormatting.GRAY));
        }
    }
}
