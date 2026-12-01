package com.necro.raid.dens.common.network.packets;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.CobblemonRaidDensClient;
import com.necro.raid.dens.common.client.gui.RaidDenGuiManager;
import com.necro.raid.dens.common.client.gui.screens.RaidRequestOverlay;
import com.necro.raid.dens.common.network.ClientPacket;
import com.necro.raid.dens.common.network.RaidDenNetworkMessages;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

public record RequestPacket(String player, java.util.UUID requestId) implements CustomPacketPayload, ClientPacket {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_request_v2");
    public static final Type<RequestPacket> PACKET_TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, RequestPacket> CODEC = StreamCodec.ofMember(RequestPacket::write, RequestPacket::read);

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.player);
        buf.writeUUID(this.requestId);
    }

    public static RequestPacket read(FriendlyByteBuf buf) {
        return new RequestPacket(buf.readUtf(), buf.readUUID());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }

    @Override
    public void handleClient() {
        if (CobblemonRaidDensClient.CLIENT_CONFIG.auto_accept_requests) RaidDenNetworkMessages.REQUEST_RESPONSE.accept(true, this.player(), this.requestId());
        else RaidDenGuiManager.OVERLAY_QUEUE.add(new RaidRequestOverlay(this.player, this.requestId));
    }
}
