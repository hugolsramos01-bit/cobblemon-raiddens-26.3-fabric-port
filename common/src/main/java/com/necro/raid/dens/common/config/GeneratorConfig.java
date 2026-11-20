package com.necro.raid.dens.common.config;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.cloth.clothconfig.shadowed.blue.endless.jankson.Comment;

@Config(name = "cobblemonraiddens/generator")
public class GeneratorConfig implements ConfigData {
    @Comment("Automatically create a basic raid entry for eligible Cobblemon species that have no raid entry. Disabled by default.")
    public boolean enabled = false;
    @Comment("When non-empty, only these species paths are generated.")
    public String[] pokemon_whitelist = new String[0];
    @Comment("Species paths excluded from automatic raid generation.")
    public String[] pokemon_blacklist = new String[0];
    @Comment("Pokemon labels excluded from automatic generation.")
    public String[] label_blacklist = {"legendary", "mythical", "ultra_beast", "paradox"};
    public int tier_one_bst_threshold = 0;
    public int tier_two_bst_threshold = 256;
    public int tier_three_bst_threshold = 321;
    public int tier_four_bst_threshold = 421;
    public int tier_five_bst_threshold = 511;
}
