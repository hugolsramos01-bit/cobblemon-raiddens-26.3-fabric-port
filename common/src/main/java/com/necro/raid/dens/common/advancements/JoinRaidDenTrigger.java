package com.necro.raid.dens.common.advancements;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class JoinRaidDenTrigger extends SimpleCriterionTrigger<JoinRaidDenTrigger.TriggerInstance> {
    public JoinRaidDenTrigger() {}

    @Override
    public @NotNull Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer serverPlayer) {
        this.trigger(serverPlayer, (triggerInstance) -> true);
    }

    public record TriggerInstance(Optional<Holder<LootItemCondition>> player) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<JoinRaidDenTrigger.TriggerInstance> CODEC = RecordCodecBuilder.create((instance) -> instance.group(
                LootItemCondition.CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player)
            ).apply(instance, JoinRaidDenTrigger.TriggerInstance::new));

        public static Criterion<TriggerInstance> joinRaidDen() {
            return ((JoinRaidDenTrigger) RaidDenCriteriaTriggers.JOIN_RAID_DEN.value()).createCriterion(new TriggerInstance(Optional.empty()));
        }
    }
}
