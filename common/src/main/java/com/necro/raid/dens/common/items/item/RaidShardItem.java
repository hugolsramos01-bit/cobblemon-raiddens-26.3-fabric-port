package com.necro.raid.dens.common.items.item;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.ModBlocks;
import com.necro.raid.dens.common.client.config.RaidConfigSync;
import com.necro.raid.dens.common.client.tooltip.ProgressTooltipData;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.UseRaidShardEvent;
import com.necro.raid.dens.common.util.ComponentUtils;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class RaidShardItem extends Item {
    public RaidShardItem() {
        this(new Properties());
    }

    public RaidShardItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC).component(ModComponents.RAID_ENERGY.value(), 0));
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, net.minecraft.world.entity.EquipmentSlot slot) {
        updateVisualModel(stack);
    }

    public static void updateVisualModel(ItemStack stack) {
        int energy = getRaidEnergy(stack);
        int required = Math.max(1, CobblemonRaidDens.CONFIG.required_energy);
        Identifier model = energy >= required
            ? Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "item/raid_shard_100")
            : energy >= (required + 1) / 2
                ? Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "item/raid_shard_50")
                : null;

        Identifier currentModel = stack.get(DataComponents.ITEM_MODEL);
        if (model == null) {
            if (currentModel != null) stack.remove(DataComponents.ITEM_MODEL);
        } else if (!model.equals(currentModel)) {
            stack.set(DataComponents.ITEM_MODEL, model);
        }
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        if (!level.isClientSide()) {
            ItemStack conversionResult = createConversionResult(itemStack);
            if (conversionResult.isEmpty()) {
                if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
                    player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid_shard.not_fully_charged"));
                }
                return InteractionResult.FAIL;
            }
            else if (!RaidEvents.USE_RAID_SHARD.postWithResult(new UseRaidShardEvent((ServerPlayer) player, itemStack))) return InteractionResult.FAIL;

            player.awardStat(Stats.ITEM_USED.get(this));
            CriteriaTriggers.CONSUME_ITEM.trigger((ServerPlayer) player, itemStack);

            if (((ServerPlayer) player).connection != null) ((ServerPlayer) player).connection.send(new ClientboundSoundPacket(
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.EXPERIENCE_ORB_PICKUP),
                SoundSource.PLAYERS,
                player.getX(),
                player.getEyeY(),
                player.getZ(),
                0.8F,
                0.8F,
                player.getRandom().nextLong()
            ));

            player.setItemInHand(hand, conversionResult);
        }

        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    @Override
    public @NotNull Optional<TooltipComponent> getTooltipImage(@NotNull ItemStack itemStack) {
        return Optional.of(new ProgressTooltipData(getRaidEnergy(itemStack), RaidConfigSync.required_energy));
    }

    public static int getRaidEnergy(ItemStack itemStack) {
        return itemStack.getOrDefault(ModComponents.RAID_ENERGY.value(), 0);
    }

    public static ItemStack createConversionResult(ItemStack shard) {
        if (getRaidEnergy(shard) < CobblemonRaidDens.CONFIG.required_energy) return ItemStack.EMPTY;
        return ModBlocks.INSTANCE.getRaidCrystalBlock().asItem().getDefaultInstance();
    }
}
