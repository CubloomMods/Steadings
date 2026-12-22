package com.steadings.resident;

import java.util.regex.Pattern;

/** What to do for one marker: spawn a resident, spawn nobody because the slot is not configured, or refuse a bad entity id. */
public sealed interface SpawnDecision {
    Pattern ENTITY_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    record Spawn(Resident resident) implements SpawnDecision {}

    record NotConfigured(String slot) implements SpawnDecision {}

    record BadEntity(String slot, String entity) implements SpawnDecision {}

    static SpawnDecision decide(String slot, ResidentsConfig config) {
        Resident resident = config.residents().get(slot);
        if (resident == null) return new NotConfigured(slot);
        if (!ENTITY_ID.matcher(resident.entity()).matches()) return new BadEntity(slot, resident.entity());
        return new Spawn(resident);
    }
}
