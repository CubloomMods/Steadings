package com.steadings.real;

import java.util.Optional;
import java.util.OptionalInt;

/**
 * What the game has to be told about the block at one real anchor, because the block itself cannot say it.
 *
 * @param quicksand whether one sinks through it
 * @param light     the light it gives off instead of its own, 0 to 15
 * @param flammable whether fire and lava take it, instead of what the block itself says
 */
public record RealSpot(boolean quicksand, OptionalInt light, Optional<Boolean> flammable) {}
