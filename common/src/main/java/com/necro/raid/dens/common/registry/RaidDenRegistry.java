package com.necro.raid.dens.common.registry;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.structure.RaidDenPool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RaidDenRegistry {
    private static final Map<Identifier, RaidDenPool> DEN_POOL = new HashMap<>();

    private static final Map<Identifier, RaidStructureData> TEMPLATES = new HashMap<>();
    public static final Identifier DEFAULT = Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_den/basic");

    public static void register(RaidDenPool pool) {
        if (DEN_POOL.containsKey(pool.getId())) DEN_POOL.get(pool.getId()).addDens(pool);
        else DEN_POOL.put(pool.getId(), pool);
    }

    public static void register(Identifier structure, CompoundTag tag) {
        TEMPLATES.put(structure, new RaidStructureData(tag));
    }

    public static List<Identifier> getStructures(Identifier pool) {
        if (!DEN_POOL.containsKey(pool)) return List.of();
        else return DEN_POOL.get(pool).getDens();
    }

    public static boolean isNotValidStructure(Identifier structure) {
        return !TEMPLATES.containsKey(structure);
    }

    public static Vec3 getOffset(Identifier structure) {
        if (!TEMPLATES.containsKey(structure)) return TEMPLATES.get(DEFAULT).offset;
        return TEMPLATES.get(structure).offset;
    }

    public static Vec3 getPlayerPos(Identifier structure) {
        if (!TEMPLATES.containsKey(structure)) return TEMPLATES.get(DEFAULT).playerPos;
        return TEMPLATES.get(structure).playerPos;
    }

    public static Vec3 getBossPos(Identifier structure) {
        if (!TEMPLATES.containsKey(structure)) return TEMPLATES.get(DEFAULT).bossPos;
        return TEMPLATES.get(structure).bossPos;
    }

    public static double getScaleModifier(Identifier structure) {
        if (!TEMPLATES.containsKey(structure)) return 1.0;
        return TEMPLATES.get(structure).scaleMod;
    }

    public static void clear() {
        TEMPLATES.clear();
    }

    private static class RaidStructureData {
        private final Vec3 offset;
        private final Vec3 playerPos;
        private final Vec3 bossPos;
        private final double scaleMod;

        private RaidStructureData(CompoundTag tag) {
            this.offset = new Vec3(tag.getDoubleOr("offset_x", 0.0D), tag.getDoubleOr("offset_y", 0.0D), tag.getDoubleOr("offset_z", 0.0D));
            this.playerPos = new Vec3(tag.getDoubleOr("player_x", 0.0D), tag.getDoubleOr("player_y", 0.0D), tag.getDoubleOr("player_z", 0.0D));
            this.bossPos = new Vec3(tag.getDoubleOr("boss_x", 0.0D), tag.getDoubleOr("boss_y", 0.0D), tag.getDoubleOr("boss_z", 0.0D));

            double scale = Math.max(tag.getDoubleOr("scale_modifier", 0.0D), 0.0);
            this.scaleMod = scale == 0.0 ? 1.0 : scale;
        }
    }
}
