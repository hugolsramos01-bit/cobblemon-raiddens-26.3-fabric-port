package com.necro.raid.dens.common.statistics;

import com.cobblemon.mod.common.api.Priority;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.events.RaidEvents;
import kotlin.Unit;
import net.minecraft.resources.Identifier;

public class RaidStatistics {
    public static final Identifier RAIDS_HOSTED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raids_hosted");
    public static final Identifier RAIDS_JOINED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raids_joined");
    public static final Identifier RAIDS_COMPLETED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raids_completed");

    public static final Identifier TIER_ONE_COMPLETED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "tier_one_completed");
    public static final Identifier TIER_TWO_COMPLETED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "tier_two_completed");
    public static final Identifier TIER_THREE_COMPLETED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "tier_three_completed");
    public static final Identifier TIER_FOUR_COMPLETED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "tier_four_completed");
    public static final Identifier TIER_FIVE_COMPLETED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "tier_five_completed");
    public static final Identifier TIER_SIX_COMPLETED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "tier_six_completed");
    public static final Identifier TIER_SEVEN_COMPLETED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "tier_seven_completed");
    public static final Identifier ADVENTURE_COMPLETED = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "adventure_completed");

    public static void init() {
        RaidEvents.RAID_JOIN.subscribe(Priority.LOWEST, event -> {
            if (event.isHost()) event.getPlayer().awardStat(RAIDS_HOSTED);
            event.getPlayer().awardStat(RAIDS_JOINED);
            return Unit.INSTANCE;
        });

        RaidEvents.RAID_BATTLE_END.subscribe(Priority.LOWEST, event -> {
            if (!event.isWin()) return Unit.INSTANCE;
            event.player().awardStat(RAIDS_COMPLETED);

            Identifier tier = switch (event.raidBoss().getTier()) {
                case TIER_ONE -> TIER_ONE_COMPLETED;
                case TIER_TWO -> TIER_TWO_COMPLETED;
                case TIER_THREE -> TIER_THREE_COMPLETED;
                case TIER_FOUR -> TIER_FOUR_COMPLETED;
                case TIER_FIVE -> TIER_FIVE_COMPLETED;
                case TIER_SIX -> TIER_SIX_COMPLETED;
                case TIER_SEVEN -> TIER_SEVEN_COMPLETED;
            };
            event.player().awardStat(tier);

            if (event.raidBoss().isAdventure()) event.player().awardStat(ADVENTURE_COMPLETED);
            return Unit.INSTANCE;
        });
    }
}
