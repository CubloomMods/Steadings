package com.steadings.features.reaction.domain;

/**
 * @param amount added to the responsible player's standing
 */
public record FavorAction(int amount) implements Action {}
