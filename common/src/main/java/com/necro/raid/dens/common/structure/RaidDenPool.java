package com.necro.raid.dens.common.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public class RaidDenPool {
    private final boolean replace;
    private final List<Identifier> dens;

    private Identifier id;

    private RaidDenPool(boolean replace, List<Identifier> dens) {
        this.replace = replace;
        this.dens = new ArrayList<>(dens);

        this.id = null;
    }

    public boolean getReplace() {
        return this.replace;
    }

    public List<Identifier> getDens() {
        return this.dens;
    }

    public Identifier getId() {
        return this.id;
    }

    public void setId(Identifier id) {
        this.id = id;
    }

    public void addDens(RaidDenPool other) {
        if (other.getReplace()) this.dens.clear();
        this.dens.addAll(other.getDens());
    }

    public static Codec<RaidDenPool> codec() {
        return RecordCodecBuilder.create(inst -> inst.group(
            Codec.BOOL.optionalFieldOf("replace", false).forGetter(RaidDenPool::getReplace),
            Identifier.CODEC.listOf().fieldOf("values").forGetter(RaidDenPool::getDens)
        ).apply(inst, RaidDenPool::new));
    }
}
