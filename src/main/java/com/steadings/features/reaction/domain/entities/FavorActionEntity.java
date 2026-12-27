package com.steadings.features.reaction.domain.entities;

/** Changes the responsible player's standing. */
public record FavorActionEntity(
        /** Added to the responsible player's standing. */
        int amount) implements ActionEntity {}
