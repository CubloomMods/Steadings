package com.steadings.real;

import java.util.OptionalInt;

/**
 * What the game has to be told about the block at one real anchor, because the block itself cannot say it.
 *
 * @param quicksand whether one sinks through it
 * @param light     the light it gives off instead of its own, 0 to 15
 */
public record RealSpot(boolean quicksand, OptionalInt light) {}
