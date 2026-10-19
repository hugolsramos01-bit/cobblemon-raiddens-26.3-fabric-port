package com.necro.raid.dens.common.raids;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public enum RaidState implements StringRepresentable {
    NOT_STARTED("not_started"),
    IN_PROGRESS("in_progress"),
    FAILED("failed"),
    SUCCESS("success"),
    CANCELLED("cancelled");

    private final String id;

    RaidState(String id) {
        this.id = id;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.id;
    }

    public static RaidState fromString(String name) {
        if (name == null) return NOT_STARTED;
        for (RaidState state : values()) {
            // Persisted data uses the lowercase serialized id; accept enum names
            // too so worlds written by older releases remain readable.
            if (state.id.equalsIgnoreCase(name) || state.name().equalsIgnoreCase(name)) return state;
        }
        return NOT_STARTED;
    }
}
