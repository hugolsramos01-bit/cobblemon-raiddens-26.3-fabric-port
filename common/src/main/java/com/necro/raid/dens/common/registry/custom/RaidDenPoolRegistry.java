package com.necro.raid.dens.common.registry.custom;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.structure.RaidDenPool;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class RaidDenPoolRegistry extends CustomRegistry<Identifier, RaidDenPool> {
    private final Object2ObjectOpenHashMap<Identifier, RaidStructureData> templates;

    public RaidDenPoolRegistry() {
        super(Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_den/basic"));
        this.templates = new Object2ObjectOpenHashMap<>();
    }

    @Override
    public void register(Identifier id, RaidDenPool entry) {
        if (id == null) throw new IllegalArgumentException("Attempted to register a null key");
        if (this.registry.containsKey(id)) this.registry.get(id).addDens(entry);
        else this.registry.put(id, entry);
    }

    public void register(Identifier id, CompoundTag structure) {
        this.templates.put(id, new RaidStructureData(structure));
    }

    public List<Identifier> getStructures(Identifier pool) {
        if (!this.registry.containsKey(pool)) return List.of();
        else return this.registry.get(pool).getDens();
    }

    public boolean isNotValidStructure(Identifier structure) {
        return !this.templates.containsKey(structure);
    }

    public Vec3 getOffset(Identifier structure) {
        if (!this.templates.containsKey(structure)) return this.templates.get(this.defaultKey).offset;
        return this.templates.get(structure).offset;
    }

    public Vec3 getPlayerPos(Identifier structure) {
        if (!this.templates.containsKey(structure)) return this.templates.get(this.defaultKey).playerPos;
        return this.templates.get(structure).playerPos;
    }

    public Vec3 getBossPos(Identifier structure) {
        if (!this.templates.containsKey(structure)) return this.templates.get(this.defaultKey).bossPos;
        return this.templates.get(structure).bossPos;
    }

    public double getScaleModifier(Identifier structure) {
        if (!this.templates.containsKey(structure)) return 1.0;
        return this.templates.get(structure).scaleMod;
    }

    public Identifier defaultKey() {
        return this.defaultKey;
    }

    @Override
    public void clear() {
        super.clear();
        this.templates.clear();
    }

    private static class RaidStructureData {
        private final Vec3 offset;
        private final Vec3 playerPos;
        private final Vec3 bossPos;
        private final double scaleMod;

        private RaidStructureData(CompoundTag tag) {
            this.offset = new Vec3(tag.getDoubleOr("offset_x", 0.0), tag.getDoubleOr("offset_y", 0.0), tag.getDoubleOr("offset_z", 0.0));
            this.playerPos = new Vec3(tag.getDoubleOr("player_x", 0.0), tag.getDoubleOr("player_y", 0.0), tag.getDoubleOr("player_z", 0.0));
            this.bossPos = new Vec3(tag.getDoubleOr("boss_x", 0.0), tag.getDoubleOr("boss_y", 0.0), tag.getDoubleOr("boss_z", 0.0));

            double scale = Math.max(tag.getDoubleOr("scale_modifier", 0.0), 0.0);
            this.scaleMod = scale == 0.0 ? 1.0 : scale;
        }
    }
}
