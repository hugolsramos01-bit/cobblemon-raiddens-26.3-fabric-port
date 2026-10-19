package com.necro.raid.dens.common.compat.shadowedhearts;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.jayemceekay.shadowedhearts.ShadowService;
import com.jayemceekay.shadowedhearts.config.ShadowedHeartsConfigs;
import com.jayemceekay.shadowedhearts.core.ModItems;
import com.jayemceekay.shadowedhearts.server.WildShadowSpawnListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public class RaidDensShadowedHeartsCompat {
    public static void setShadowBoss(Pokemon pokemon, PokemonEntity pokemonEntity) {
        ShadowService.setShadow(pokemon, pokemonEntity, true);
        queueAuraBroadcast(pokemonEntity);
    }

    public static void setShadowReward(Pokemon pokemon) {
        ShadowService.setShadow(pokemon, null, true);
        WildShadowSpawnListener.assignShadowMoves(pokemon);
    }

    public static ItemStack getShadowShard() {
        return getShadowItem("SHADOW_SHARD").getDefaultInstance();
    }

    private static Item getShadowItem(String fieldName) {
        try {
            Object supplier = ModItems.class.getField(fieldName).get(null);
            Object item = supplier.getClass().getMethod("value").invoke(supplier);
            if (item instanceof Item actualItem) return actualItem;
            throw new IllegalStateException("Shadowed Hearts " + fieldName + " did not resolve to an item");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not resolve Shadowed Hearts " + fieldName, e);
        }
    }

    public static ItemStack getRandomScent() {
        List<Item> scents = new ArrayList<>();
        scents.add(getShadowItem("JOY_SCENT"));
        scents.add(getShadowItem("VIVID_SCENT"));
        scents.add(getShadowItem("EXCITE_SCENT"));
        if (ShadowedHeartsConfigs.getInstance().getShadowConfig().expandedScentSystemEnabled()) {
            scents.addAll(List.of(
                getShadowItem("TRANQUIL_SCENT"),
                getShadowItem("MEADOW_SCENT"),
                getShadowItem("SPARK_SCENT"),
                getShadowItem("FOCUS_SCENT"),
                getShadowItem("FAMILIAR_SCENT"),
                getShadowItem("COMFORT_SCENT"),
                getShadowItem("HEARTH_SCENT"),
                getShadowItem("INSIGHT_SCENT"),
                getShadowItem("LUCID_SCENT"),
                getShadowItem("GROUNDING_SCENT"),
                getShadowItem("STEADY_SCENT"),
                getShadowItem("RESOLVE_SCENT")
            ));
        }
        Collections.shuffle(scents);
        return scents.getFirst().getDefaultInstance();
    }

    private static void queueAuraBroadcast(PokemonEntity pokemonEntity) {
        try {
            Class<?> queue = Class.forName("com.jayemceekay.shadowedhearts.server.AuraBroadcastQueue");
            for (var method : queue.getMethods()) {
                if (!method.getName().equals("queueBroadcast") || method.getParameterCount() != 3) continue;
                if (!method.getParameterTypes()[0].isInstance(pokemonEntity)) continue;
                method.invoke(null, pokemonEntity, 2.5F, Integer.MAX_VALUE);
                return;
            }
            throw new NoSuchMethodException("AuraBroadcastQueue.queueBroadcast(Entity, float, int)");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not broadcast the Shadowed Hearts aura", e);
        }
    }
}
