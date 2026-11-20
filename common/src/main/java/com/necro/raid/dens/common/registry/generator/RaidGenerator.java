package com.necro.raid.dens.common.registry.generator;

import com.cobblemon.mod.common.api.moves.categories.DamageCategories;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.pokemon.Species;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.config.TierConfig;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidType;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.minecraft.resources.Identifier;
import java.util.*;

public final class RaidGenerator {
    public static final RaidGenerator INSTANCE = new RaidGenerator();
    private final Set<String> alreadyPresent = new HashSet<>();
    private RaidGenerator() {}

    public void add(String species) {
        if (!CobblemonRaidDens.GENERATOR_CONFIG.enabled || species == null) return;
        String path = species.contains(":") ? species.substring(species.indexOf(':') + 1) : species;
        alreadyPresent.add(path.toLowerCase(Locale.ROOT));
    }

    public void generate() {
        if (!CobblemonRaidDens.GENERATOR_CONFIG.enabled) { alreadyPresent.clear(); return; }
        GeneratorHelper.init();
        var config = CobblemonRaidDens.GENERATOR_CONFIG;
        for (Species species : PokemonSpecies.getImplemented()) {
            String path = species.getResourceIdentifier().getPath().toLowerCase(Locale.ROOT);
            if (alreadyPresent.contains(path)) continue;
            boolean allow = GeneratorHelper.WHITELIST.isEmpty()
                ? !GeneratorHelper.BLACKLIST.contains(path) && species.getLabels().stream().map(s -> s.toLowerCase(Locale.ROOT)).noneMatch(GeneratorHelper.LABELS::contains)
                : GeneratorHelper.WHITELIST.contains(path);
            if (!allow) continue;
            int bst = species.getBaseStats().values().stream().mapToInt(Integer::intValue).sum();
            RaidTier tier = bst >= config.tier_five_bst_threshold ? RaidTier.TIER_FIVE
                : bst >= config.tier_four_bst_threshold ? RaidTier.TIER_FOUR
                : bst >= config.tier_three_bst_threshold ? RaidTier.TIER_THREE
                : bst >= config.tier_two_bst_threshold ? RaidTier.TIER_TWO
                : bst >= config.tier_one_bst_threshold ? RaidTier.TIER_ONE : null;
            if (species.getLabels().contains("legendary") || species.getLabels().contains("mythical")) tier = RaidTier.TIER_SEVEN;
            else if (species.getLabels().contains("ultra_beast") || species.getLabels().contains("paradox")) tier = RaidTier.TIER_SIX;
            if (tier == null) continue;
            TierConfig tierConfig = CobblemonRaidDens.TIER_CONFIG.get(tier);
            if (tierConfig == null) continue;
            long attacks = species.getMoves().getLevelUpMovesUpTo(tierConfig.bossLevel()).stream()
                .filter(move -> move.getDamageCategory() != DamageCategories.INSTANCE.getSTATUS()).count();
            if (attacks == 0) continue;
            RaidBoss boss = new RaidBoss();
            boss.setReward(PokemonProperties.Companion.parse(path));
            boss.setType(RaidType.fromString(species.getPrimaryType().getName().toUpperCase(Locale.ROOT)));
            boss.setTier(tier);
            Identifier id = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, path);
            boss.setId(id);
            boss.applyDefaults();
            CustomRaidRegistries.RAID_REGISTRY.addTags(id, Set.of(id));
            CustomRaidRegistries.RAID_REGISTRY.register(boss);
        }
        alreadyPresent.clear();
    }
}
