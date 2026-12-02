package com.necro.raid.dens.common.raids.helpers;

import com.necro.raid.dens.common.util.ComponentUtils;
import com.necro.raid.dens.common.util.RaidUtils;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class RaidJoinHelper {
    private static final Map<Player, JoinRequest> JOIN_QUEUE = new HashMap<>();
    private static final Map<UUID, Participant> RAID_PARTICIPANTS = new HashMap<>();

    public static boolean isInQueue(Player player) {
        return JOIN_QUEUE.containsKey(player);
    }

    public static void addToQueue(Player player, @Nullable ItemStack key) {
        addToQueue(player, key, null);
    }

    public static void addToQueue(Player player, @Nullable ItemStack key, @Nullable UUID raid) {
        JOIN_QUEUE.put(player, new JoinRequest(player, key, raid));
    }

    public static boolean isQueuedFor(Player player, UUID raid) {
        JoinRequest request = JOIN_QUEUE.get(player);
        return request != null && raid.equals(request.raid);
    }

    public static @Nullable UUID getRequestId(Player player) {
        JoinRequest request = JOIN_QUEUE.get(player);
        return request == null ? null : request.id;
    }

    public static boolean isQueuedFor(Player player, UUID raid, UUID requestId) {
        JoinRequest request = JOIN_QUEUE.get(player);
        return request != null && raid.equals(request.raid) && request.id.equals(requestId);
    }

    public static void removeFromQueue(Player player, boolean refund) {
        JoinRequest joinRequest = JOIN_QUEUE.remove(player);
        if (joinRequest == null) return;
        if (refund) joinRequest.refundItem();
        RaidHelper.removePlayerFromRequests(player);
    }

    public static boolean addParticipant(Player player, UUID raid, boolean isHost, boolean sendMessage) {
        boolean isParticipating = isParticipatingOrInQueue(player, sendMessage);
        if (!isParticipating) RAID_PARTICIPANTS.put(player.getUUID(), new Participant(raid, isHost));
        return !isParticipating;
    }

    public static Participant getParticipant(Player player) {
        return RAID_PARTICIPANTS.get(player.getUUID());
    }

    public static void removeParticipant(Player player) {
        RAID_PARTICIPANTS.remove(player.getUUID());
    }

    public static void removeParticipants(Collection<? extends Player> players) {
        players.forEach(player -> RAID_PARTICIPANTS.remove(player.getUUID()));
    }

    public static boolean isParticipating(Player player, UUID raid) {
        Participant participant = RAID_PARTICIPANTS.get(player.getUUID());
        if (participant == null) return false;
        return participant.raid().equals(raid);
    }

    public static boolean isParticipating(Player player, boolean sendMessage) {
        Participant participant = RAID_PARTICIPANTS.get(player.getUUID());
        if (participant == null) return false;

        if (participant.isHost()) {
            if (sendMessage) player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.already_hosting"));
        }
        else {
            if (sendMessage) player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.already_participating"));
        }
        return true;
    }

    public static boolean isParticipatingOrInQueue(Player player, boolean sendMessage) {
        if (isInQueue(player)) {
            if (sendMessage) player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.already_in_queue"));
            return true;
        }
        return isParticipating(player, sendMessage);
    }

    public static void onServerClose() {
        JOIN_QUEUE.forEach((player, instance) -> instance.refundItem());
        JOIN_QUEUE.clear();
        RAID_PARTICIPANTS.clear();
    }

    public static void serverTick() {
        JOIN_QUEUE.values().removeIf(instance -> {
            if (instance.tick()) return false;
            RaidHelper.removePlayerFromRequests(instance.player);
            return true;
        });
    }

    public static void onPlayerDisconnect(Player player) {
        refundItem(player);
        RaidUtils.leaveRaid(player);
    }

    private static void refundItem(Player player) {
        removeFromQueue(player, true);
    }

    public record Participant(UUID raid, boolean isHost) {}

    public static class JoinRequest {
        private final Player player;
        private ItemStack itemStack;
        private final @Nullable UUID raid;
        private final UUID id = UUID.randomUUID();
        private int tick;

        public JoinRequest(Player player, @Nullable ItemStack itemStack) {
            this(player, itemStack, null);
        }

        public JoinRequest(Player player, @Nullable ItemStack itemStack, @Nullable UUID raid) {
            this.player = player;
            this.raid = raid;
            if (itemStack == null) this.itemStack = null;
            else {
                this.itemStack = itemStack.copy();
                this.itemStack.setCount(1);
            }
            this.tick = 0;
        }

        public void refundItem() {
            if (this.itemStack == null) return;
            player.getInventory().placeItemBackInInventory(this.itemStack, net.minecraft.util.Prediction.SERVER_ONLY);
            this.itemStack = null;
        }

        public boolean tick() {
            if (++this.tick > 1200) {
                this.refundItem();
                this.player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.raid.request_time_out"));
                return false;
            }
            return true;
        }
    }
}
