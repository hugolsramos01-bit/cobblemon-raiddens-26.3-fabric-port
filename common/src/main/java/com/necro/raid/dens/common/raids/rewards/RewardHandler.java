package com.necro.raid.dens.common.raids.rewards;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.item.PokeBallItem;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import com.necro.raid.dens.common.advancements.RaidDenCriteriaTriggers;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.RewardPokemonEvent;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.common.network.RaidDenNetworkMessages;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.util.ComponentUtils;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;

public class RewardHandler {
    private final Identifier raidBossId;
    private final CompoundTag serializedPokemonReward;

    private RaidBoss raidBoss;
    private final UUID playerUUID;
    private @Nullable Pokemon pokemonReward;
    private final boolean itemReward;
    private final float catchRate;

    public RewardHandler(RaidBoss raidBoss, UUID playerUUID, @Nullable Pokemon pokemonReward, boolean itemReward, float catchRate) {
        this.raidBossId = raidBoss.getId();
        this.serializedPokemonReward = null;
        this.raidBoss = raidBoss;
        this.playerUUID = playerUUID;
        this.pokemonReward = pokemonReward;
        this.itemReward = itemReward;
        this.catchRate = catchRate;
    }

    public RewardHandler(Identifier raidBossId, UUID playerUUID, @Nullable CompoundTag pokemonReward, boolean itemReward, float catchRate) {
        this.raidBossId = raidBossId;
        this.serializedPokemonReward = pokemonReward;
        this.raidBoss = null;
        this.playerUUID = playerUUID;
        this.pokemonReward = null;
        this.itemReward = itemReward;
        this.catchRate = catchRate;
    }

    public boolean itemReward() { return this.itemReward; }

    public void sendRewardMessage(ServerPlayer player) {
        this.raidBoss(boss -> {
            if (boss.getDisplaySpecies() == null) boss.createDisplayAspects();
            String speciesName = ((TranslatableContents) boss.getDisplaySpecies().getTranslatedName().getContents()).getKey();
            RaidDenNetworkMessages.REWARD_PACKET.accept(player, this.catchRate, speciesName);
            RaidHelper.REWARD_QUEUE.put(player.getUUID(), this);
            RaidHelper.markRewardsDirty();
        }, player.level().getServer());
    }

    public CompletableFuture<Boolean> givePokemonToPlayer(ServerPlayer player) {
        return this.raidBoss(boss -> {
            if (this.pokemonReward == null && this.serializedPokemonReward != null) {
                this.pokemonReward = new Pokemon().loadFromNBT(player.registryAccess(), this.serializedPokemonReward);
            }

            boolean success = true;
            if (this.pokemonReward != null) {
                if (!(player.getMainHandItem().getItem() instanceof PokeBallItem pokeBallItem)) {
                    player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.reward.reward_not_pokeball"));
                    return false;
                }
                var pc = PlayerExtensionsKt.pc(player);
                if (pc.getFirstAvailablePosition() == null) {
                    player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.reward.pc_full"));
                    return false;
                }
                success = this.checkCatchingCharm(player);
                if (success) {
                    if (!RaidEvents.REWARD_POKEMON.postWithResult(new RewardPokemonEvent(player, this.pokemonReward))) return false;

                    this.pokemonReward.setCaughtBall(pokeBallItem.getPokeBall());
                    this.pokemonReward.setOriginalTrainer(this.playerUUID);
                    this.pokemonReward.refreshOriginalTrainer();
                    if (!pc.add(this.pokemonReward)) {
                        player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.reward.pc_full"));
                        return false;
                    }
                    player.getMainHandItem().consume(1, player);
                    RaidDenCriteriaTriggers.triggerRaidShiny(player, this.pokemonReward);
                    player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.reward.reward_pokemon"));
                    player.level().playSound(player, player.blockPosition(), SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Cobblemon.MODID, "poke_ball.capture_succeeded")), SoundSource.PLAYERS, 1F, 1F);
                }
                else {
                    player.sendOverlayMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.reward.failed_catch_rate"));
                }
            }

            return this.giveItemToPlayer(player, !success).join();
        }, player.level().getServer());
    }

    private boolean checkCatchingCharm(ServerPlayer player) {
        ItemStack charm = player.getOffhandItem();
        float catchRate = this.catchRate;
        if (charm.is(ModItems.CATCHING_CHARM)) {
            float mod = charm.getOrDefault(ModComponents.CATCH_BOOST.value(), 0F);
            catchRate = Mth.clamp(catchRate * (1F + mod), 0F, 1F);
            charm.consume(1, player);
            player.awardStat(Stats.ITEM_USED.get(ModItems.CATCHING_CHARM.value()));
            CriteriaTriggers.CONSUME_ITEM.trigger(player, charm);
        }
        return player.getRandom().nextFloat() < catchRate;
    }

    public CompletableFuture<Boolean> giveItemToPlayer(ServerPlayer player, boolean applyBonus) {
        if (!this.itemReward) return CompletableFuture.completedFuture(true);
        return this.raidBoss(boss -> {
            ItemStack raidPouch = this.buildRaidPouch(boss, applyBonus);
            if (raidPouch == null) {
                player.sendOverlayMessage(ComponentUtils.getErrorMessage("error.cobblemonraiddens.raid_boss_not_found"));
                return true;
            }

            if (!player.getInventory().add(raidPouch)) {
                ItemEntity itemEntity = player.drop(raidPouch, false, net.minecraft.util.Prediction.SERVER_ONLY);
                if (itemEntity == null) return true;
                itemEntity.setNoPickUpDelay();
                itemEntity.setTarget(player.getUUID());
            }
            return true;
        }, player.level().getServer());
    }

    private ItemStack buildRaidPouch(RaidBoss boss, boolean applyBonus) {
        if (boss == null) return null;

        ItemStack item = ModItems.RAID_POUCH.value().getDefaultInstance();
        item.set(ModComponents.TIER_COMPONENT.value(), boss.getTier());
        item.set(ModComponents.FEATURE_COMPONENT.value(), boss.getFeature());
        item.set(ModComponents.TYPE_COMPONENT.value(), boss.getType());
        if (boss.getId() != null) item.set(ModComponents.BOSS_COMPONENT.value(), boss.getId());
        item.set(ModComponents.BONUS_LOOT_COMPONENT.value(), applyBonus);
        item.set(ModComponents.ADVENTURE_COMPONENT.value(), boss.isAdventure());
        return item;
    }

    public CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("raid_boss", this.raidBossId.toString());
        tag.putString("player", this.playerUUID.toString());
        if (this.serializedPokemonReward != null) {
            tag.put("pokemon_reward", this.serializedPokemonReward);
        }
        else if (this.pokemonReward != null) {
            tag.put("pokemon_reward", this.pokemonReward.saveToNBT((RegistryAccess) provider, new CompoundTag()));
        }
        tag.putBoolean("item_reward", this.itemReward);
        tag.putFloat("catch_rate", this.catchRate);
        return tag;
    }

    @SuppressWarnings("unused")
    public static RewardHandler deserialize(CompoundTag tag, HolderLookup.Provider provider) {
        Identifier raidBossId = Identifier.parse(tag.getStringOr("raid_boss", ""));
        UUID playerUUID = tag.getString("player").map(UUID::fromString)
            .orElseGet(() -> tag.getIntArray("player").map(UUIDUtil::uuidFromIntArray).orElseThrow());
        CompoundTag pokemonReward = tag.getCompound("pokemon_reward").orElse(null);
        boolean itemReward = tag.getBooleanOr("item_reward", true);
        float catchRate = tag.getFloatOr("catch_rate", 0.0F);
        return new RewardHandler(raidBossId, playerUUID, pokemonReward, itemReward, catchRate);
    }

    public <T> CompletableFuture<T> raidBoss(Function<RaidBoss, T> function, MinecraftServer server) {
        if (this.raidBoss != null) return CompletableFuture.completedFuture(function.apply(this.raidBoss));

        return CustomRaidRegistries.RAID_REGISTRY.requestRaidBoss(this.raidBossId).thenApplyAsync(boss -> {
            if (boss.isEmpty()) return null;
            this.raidBoss = boss.get();
            return function.apply(boss.get());
        }, server);
    }

    public void raidBoss(Consumer<RaidBoss> consumer, MinecraftServer server) {
        if (this.raidBoss != null) {
            consumer.accept(this.raidBoss);
            return;
        }

        CustomRaidRegistries.RAID_REGISTRY.requestRaidBoss(this.raidBossId, boss -> {
            this.raidBoss = boss;
            consumer.accept(boss);
        }, server);
    }
}
