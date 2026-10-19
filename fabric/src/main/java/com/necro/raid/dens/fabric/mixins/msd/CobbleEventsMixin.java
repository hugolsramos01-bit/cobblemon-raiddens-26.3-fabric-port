package com.necro.raid.dens.fabric.mixins.msd;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.events.battles.instruction.FormeChangeEvent;
import com.cobblemon.mod.common.api.events.battles.instruction.MegaEvolutionEvent;
import com.cobblemon.mod.common.api.events.battles.instruction.TerastallizationEvent;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.necro.raid.dens.common.util.IRaidAccessor;
import com.necro.raid.dens.common.util.IRaidBattle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.yajatkaul.mega_showdown.event.CobbleEvents", remap = false)
public class CobbleEventsMixin {
    @Inject(method = "terrastallizationUsed", at = @At("HEAD"), remap = false, cancellable = true)
    private static void terrastallizationUsedInject(TerastallizationEvent event, CallbackInfo ci) {
        PokemonBattle battle = event.getBattle();
        if (!((IRaidBattle) battle).crd_isRaidBattle()) return;
        PokemonEntity pokemon = event.getPokemon().getEntity();
        if (pokemon == null) return;
        else if (!((IRaidAccessor) pokemon).crd_isRaidBoss()) return;
        ci.cancel();
    }

    @Inject(method = "dynamaxStarted", at = @At("HEAD"), remap = false, cancellable = true)
    private static void dynamaxStartedInject(PokemonBattle battle, BattlePokemon battlePokemon, Boolean gmax, CallbackInfo ci) {
        if (!((IRaidBattle) battle).crd_isRaidBattle()) return;
        PokemonEntity pokemon = battlePokemon.getEntity();
        if (pokemon == null) return;
        else if (!((IRaidAccessor) pokemon).crd_isRaidBoss()) return;
        ci.cancel();
    }

    @Inject(method = "megaEvolution", at = @At("HEAD"), remap = false, cancellable = true)
    private static void megaEvolutionInject(MegaEvolutionEvent event, CallbackInfo ci) {
        if (!((IRaidBattle) event.getBattle()).crd_isRaidBattle()) return;
        PokemonEntity pokemon = event.getPokemon().getEntity();
        if (pokemon == null) return;
        else if (!((IRaidAccessor) pokemon).crd_isRaidBoss()) return;
        else if (!isMega(pokemon.getPokemon())) return;
        ci.cancel();
    }

    @Inject(method = "formChanged", at = @At("HEAD"), remap = false, cancellable = true)
    private static void formChangedInject(FormeChangeEvent event, CallbackInfo ci) {
        if (!((IRaidBattle) event.getBattle()).crd_isRaidBattle()) return;
        PokemonEntity pokemon = event.getPokemon().getEntity();
        if (pokemon == null) return;
        else if (!((IRaidAccessor) pokemon).crd_isRaidBoss()) return;
        else if (!pokemon.getPokemon().getForm().formOnlyShowdownId().equals(event.getFormeName())) return;
        ci.cancel();
    }

    private static boolean isMega(com.cobblemon.mod.common.pokemon.Pokemon pokemon) {
        try {
            Class<?> megaGimmick = Class.forName("com.github.yajatkaul.mega_showdown.gimmick.MegaGimmick");
            return (boolean) megaGimmick.getMethod("isMega", com.cobblemon.mod.common.pokemon.Pokemon.class).invoke(null, pokemon);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not query Mega Showdown Mega Evolution state", e);
        }
    }
}
