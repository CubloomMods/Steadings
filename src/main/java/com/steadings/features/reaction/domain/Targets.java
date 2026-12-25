package com.steadings.features.reaction.domain;

import java.util.Set;

/**
 * The residents an action is for.
 *
 * @param slots slot names
 * @param all every resident of the landmark
 * @param self the resident the event happened to
 */
public record Targets(Set<String> slots, boolean all, boolean self) {
    public Targets {
        slots = Set.copyOf(slots);
    }
}
