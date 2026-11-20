package com.necro.raid.dens.fabric.events.reloader;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.battles.runner.graal.GraalShowdownService;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.reloaders.StatusEffectsReloadImpl;
import kotlin.Unit;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.graalvm.polyglot.Value;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public class StatusEffectsReloadListener extends StatusEffectsReloadImpl implements SimpleSynchronousResourceReloadListener {
    @Override
    public Identifier getFabricId() {
        return Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "showdown/status_effects");
    }

    @Override
    public void onResourceManagerReload(@NotNull ResourceManager manager) {
        this.load(manager);
    }

    @Override
    public void postLoad() {
        Cobblemon.INSTANCE.getShowdownThread().queue(service -> {
            if (!(service instanceof GraalShowdownService graal)) return Unit.INSTANCE;
            Value receiver = graal.getContext().getBindings("js").getMember("receiveConditionData");
            if (receiver == null || !receiver.canExecute()) {
                CobblemonRaidDens.LOGGER.warn("Showdown condition receiver is not ready; skipping {} raid status scripts for this reload", this.statuses.size());
                return Unit.INSTANCE;
            }
            for (Map.Entry<String, String> entry : this.statuses.entrySet()) {
                receiver.execute(entry.getKey(), entry.getValue());
            }
            graal.getContext().eval("js", """
                if (typeof Dex !== 'undefined' && Dex.dexes && typeof conditions !== 'undefined' && conditions.Conditions) {
                    for (const mod in Dex.dexes) {
                        const moddedDex = Dex.dexes[mod];
                        if (moddedDex && moddedDex.dataCache && moddedDex.dataCache.Conditions) {
                            Object.assign(moddedDex.dataCache.Conditions, conditions.Conditions);
                        }
                        if (moddedDex && moddedDex.conditions && moddedDex.conditions.conditionCache) {
                            for (const key of Object.keys(conditions.Conditions)) {
                                moddedDex.conditions.conditionCache.delete(Dex.toID(key));
                            }
                        }
                    }
                }
                """);
            return Unit.INSTANCE;
        });
    }
}
