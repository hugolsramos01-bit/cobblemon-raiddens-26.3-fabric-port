package com.necro.raid.dens.fabric.gametest;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.rewards.RewardHandler;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import java.util.UUID;

/** Opt-in probe packaged separately for an isolated, multi-process restart audit. */
public final class DedicatedRewardPersistenceProbe implements ModInitializer {
    private static final UUID PLAYER = UUID.fromString("63fda8b8-3afd-4747-b674-9f82af482a20");

    @Override public void onInitialize() {
        String mode = System.getProperty("raiddens.persistenceProbe", "off");
        if (mode.equals("off")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            try {
                if (mode.equals("write")) {
                    var ids = CustomRaidRegistries.RAID_REGISTRY.getAll();
                    if (ids.isEmpty()) throw new AssertionError("No raid boss was registered");
                    CustomRaidRegistries.RAID_REGISTRY.requestRaidBoss(ids.getFirst()).whenCompleteAsync((boss, error) -> {
                        if (error != null || boss == null || boss.isEmpty()) {
                            System.err.println("[REWARD-PROBE] WRITE_FAILED " + error);
                            return;
                        }
                        Pokemon pokemon = PokemonProperties.Companion.parse("snorlax level=20").create();
                        RaidHelper.REWARD_QUEUE.put(PLAYER, new RewardHandler(boss.get(), PLAYER, pokemon, true, 1.0F));
                        RaidHelper.markRewardsDirty();
                        System.out.println("[REWARD-PROBE] WRITE_OK " + pokemon.getUuid());
                    }, server);
                } else if (mode.equals("read")) {
                    var handler = RaidHelper.REWARD_QUEUE.get(PLAYER);
                    if (handler == null) throw new AssertionError("Pending reward was not restored");
                    var tag = handler.serialize(server.registryAccess());
                    var pokemonTag = tag.getCompound("pokemon_reward").orElseThrow();
                    Pokemon pokemon = new Pokemon().loadFromNBT(server.registryAccess(), pokemonTag);
                    if (!pokemon.getSpecies().getName().equalsIgnoreCase("snorlax") || pokemon.getLevel() != 20
                            || !tag.getStringOr("player", "").equals(PLAYER.toString()) || tag.getFloatOr("catch_rate", 0) != 1.0F)
                        throw new AssertionError("Restored reward contents differ from the saved fixture");
                    System.out.println("[REWARD-PROBE] READ_OK " + pokemon.getUuid());
                } else if (mode.equals("remove")) {
                    if (RaidHelper.REWARD_QUEUE.remove(PLAYER) == null) throw new AssertionError("No reward to remove");
                    RaidHelper.markRewardsDirty();
                    System.out.println("[REWARD-PROBE] REMOVE_OK");
                } else if (mode.equals("empty")) {
                    if (RaidHelper.REWARD_QUEUE.containsKey(PLAYER)) throw new AssertionError("Removed reward reappeared");
                    System.out.println("[REWARD-PROBE] EMPTY_OK");
                } else throw new AssertionError("Unknown probe mode " + mode);
            } catch (Throwable error) {
                System.err.println("[REWARD-PROBE] ERROR " + error);
                error.printStackTrace();
            }
        });
    }
}
