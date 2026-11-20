package com.necro.raid.dens.common.registry.generator;

import com.necro.raid.dens.common.CobblemonRaidDens;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class GeneratorHelper {
    public static final Set<String> WHITELIST = new HashSet<>();
    public static final Set<String> BLACKLIST = new HashSet<>();
    public static final Set<String> LABELS = new HashSet<>();
    private GeneratorHelper() {}
    public static void init() {
        WHITELIST.clear(); BLACKLIST.clear(); LABELS.clear();
        Arrays.stream(CobblemonRaidDens.GENERATOR_CONFIG.pokemon_whitelist).map(s -> s.toLowerCase(Locale.ROOT)).forEach(WHITELIST::add);
        Arrays.stream(CobblemonRaidDens.GENERATOR_CONFIG.pokemon_blacklist).map(s -> s.toLowerCase(Locale.ROOT)).forEach(BLACKLIST::add);
        Arrays.stream(CobblemonRaidDens.GENERATOR_CONFIG.label_blacklist).map(s -> s.toLowerCase(Locale.ROOT)).forEach(LABELS::add);
    }
}
