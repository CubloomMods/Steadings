package com.steadings.features.reaction.domain;

/** Changes the responsible player's standing. */
public record FavorAction(
        /** Added to the responsible player's standing. */
        int amount) implements Action {}
