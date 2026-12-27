package com.steadings.features.resident.domain.usecases;

import java.util.Optional;

/**
 * How an attempt to fill a slot ended.
 *
 * @param again the game time to look at the slot again, when it should be
 * @param gaveUp whether a spawn was refused and the slot stays empty for good
 */
public record FillSlotResult(Optional<Long> again, boolean gaveUp) {}
