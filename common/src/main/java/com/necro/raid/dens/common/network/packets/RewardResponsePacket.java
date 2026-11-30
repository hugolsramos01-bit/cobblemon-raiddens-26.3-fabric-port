package com.necro.raid.dens.common.network.packets;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.RaidRewardPostEvent;
import com.necro.raid.dens.common.network.ServerPacket;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.rewards.RewardHandler;
import com.necro.raid.dens.common.util.ComponentUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public record RewardResponsePacket(boolean catchPokemon) implements CustomPacketPayload, ServerPacket {
    private static final Set<UUID> CLAIMS_IN_PROGRESS = ConcurrentHashMap.newKeySet();
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "reward_response");
    public static final Type<RewardResponsePacket> PACKET_TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, RewardResponsePacket> CODEC = StreamCodec.ofMember(RewardResponsePacket::write, RewardResponsePacket::read);

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(this.catchPokemon);
    }

    public static RewardResponsePacket read(FriendlyByteBuf buf) {
        return new RewardResponsePacket(buf.readBoolean());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }

    @Override
    public void handleServer(ServerPlayer player) {
        RewardHandler handler = RaidHelper.REWARD_QUEUE.get(player.getUUID());
        if (handler == null) {
            player.sendOverlayMessage(ComponentUtils.getErrorMessage("message.cobblemonraiddens.reward.already_received_reward"));
            return;
        }
        if (!CLAIMS_IN_PROGRESS.add(player.getUUID())) return;
        try {
            if (this.catchPokemon) this.getPokemon(handler, player);
            else this.getItems(handler, player);
        } catch (RuntimeException | Error failure) {
            CLAIMS_IN_PROGRESS.remove(player.getUUID());
            throw failure;
        }
    }

    private void getPokemon(RewardHandler handler, ServerPlayer player) {
        handler.givePokemonToPlayer(player).whenCompleteAsync((result, error) -> {
            try {
                if (error != null) return;
                if (!Boolean.TRUE.equals(result)) {
                    if (!player.hasDisconnected() && RaidHelper.REWARD_QUEUE.get(player.getUUID()) == handler)
                        handler.sendRewardMessage(player);
                    return;
                }
                if (RaidHelper.REWARD_QUEUE.remove(player.getUUID(), handler)) RaidHelper.markRewardsDirty();
                handler.raidBoss((Consumer<RaidBoss>) boss -> RaidEvents.RAID_REWARD_POST.emit(new RaidRewardPostEvent(boss, handler.itemReward(), player)), player.level().getServer());
            } finally {
                CLAIMS_IN_PROGRESS.remove(player.getUUID());
            }
        }, player.level().getServer());
    }

    private void getItems(RewardHandler handler, ServerPlayer player) {
        handler.giveItemToPlayer(player, false).whenCompleteAsync((result, error) -> {
            try {
                if (error != null || !Boolean.TRUE.equals(result)) return;
                if (handler.itemReward()) player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.reward.reward_item"));
                if (RaidHelper.REWARD_QUEUE.remove(player.getUUID(), handler)) RaidHelper.markRewardsDirty();
                handler.raidBoss((Consumer<RaidBoss>) boss -> RaidEvents.RAID_REWARD_POST.emit(new RaidRewardPostEvent(boss, handler.itemReward(), player)), player.level().getServer());
            } finally {
                CLAIMS_IN_PROGRESS.remove(player.getUUID());
            }
        }, player.level().getServer());
    }
}
