package com.necro.raid.dens.common.network.packets;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.data.dimension.RaidRegion;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.RaidJoinEvent;
import com.necro.raid.dens.common.network.ServerPacket;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.RequestHandler;
import com.necro.raid.dens.common.raids.helpers.RaidJoinHelper;
import com.necro.raid.dens.common.raids.helpers.RaidRegionHelper;
import com.necro.raid.dens.common.util.ComponentUtils;
import com.necro.raid.dens.common.util.RaidUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public record RequestResponsePacket(boolean accept, String player, java.util.UUID requestId) implements CustomPacketPayload, ServerPacket {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "request_response_v2");
    public static final Type<RequestResponsePacket> PACKET_TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, RequestResponsePacket> CODEC = StreamCodec.ofMember(RequestResponsePacket::write, RequestResponsePacket::read);

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(this.accept);
        buf.writeUtf(this.player);
        buf.writeUUID(this.requestId);
    }

    public static RequestResponsePacket read(FriendlyByteBuf buf) {
        return new RequestResponsePacket(buf.readBoolean(), buf.readUtf(), buf.readUUID());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }

    @Override
    public void handleServer(ServerPlayer host) {
        RequestHandler handler = RaidHelper.getRequest(host);
        if (handler == null) return;
        Player player = handler.getPlayer(this.player);
        if (player == null) return;
        RaidCrystalBlockEntity blockEntity = handler.getBlockEntity();
        if (!RaidJoinHelper.isQueuedFor(player, blockEntity.getUuid(), this.requestId)) {
            host.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.request_time_out"));
            return;
        }
        if (this.accept) this.acceptRequest(host, player, blockEntity);
        else this.denyRequest(host, player);
    }

    private void acceptRequest(ServerPlayer host, Player player, RaidCrystalBlockEntity blockEntity) {
        RaidRegion region = RaidRegionHelper.getRegion(blockEntity.getUuid());
        var raid = RaidHelper.ACTIVE_RAIDS.get(blockEntity.getUuid());
        if (region == null || raid == null) {
            RaidJoinHelper.removeFromQueue(player, true);
            RaidHelper.getRequest(host).removePlayer(player);
            host.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.request_time_out"));
            return;
        }
        if (blockEntity.isFull()) {
            host.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.lobby_is_full"));
            return;
        }
        else if (blockEntity.hasStartedAdventure()) {
            host.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.adventure_started"));
            return;
        }

        boolean success = RaidEvents.RAID_JOIN.postWithResult(new RaidJoinEvent((ServerPlayer) player, false, blockEntity.getRaidBoss()));
        if (!success) return;

        if (region != null && RaidJoinHelper.isInQueue(player) && !RaidJoinHelper.isParticipating(player, false)) {
            assert player.level().getServer() != null;
            RaidJoinHelper.removeFromQueue(player, false);
            if (!RaidJoinHelper.addParticipant(player, blockEntity.getUuid(), false, true)) return;

            raid.addPlayer((ServerPlayer) player);
            RaidHelper.getRequest(host).removePlayer(player);
            RaidUtils.teleportPlayerToRaid((ServerPlayer) player, player.level().getServer(), region);
            blockEntity.syncAspects((ServerPlayer) player);
        }
        else {
            RaidJoinHelper.removeFromQueue(player, true);
            RaidHelper.getRequest(host).removePlayer(player);
            host.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.request_time_out"));
        }
    }

    private void denyRequest(ServerPlayer host, Player player) {
        if (RaidJoinHelper.isInQueue(player)) {
            RaidJoinHelper.removeFromQueue(player, true);
            RaidHelper.REQUEST_QUEUE.get(host.getUUID()).removePlayer(player);
            player.sendOverlayMessage(ComponentUtils.getSystemMessage(
                Component.translatable("message.cobblemonraiddens.raid.rejected_request", host.getName())
            ));
            host.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.confirm_deny_request"));
        }
        else {
            host.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.request_time_out"));
        }
    }
}
