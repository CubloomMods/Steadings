package com.steadings.features.world.usecases;

import com.steadings.features.resident.domain.ResidentSlot;

/**
 * What filling a due slot needs.
 *
 * @param slot the slot that waits for a resident
 * @param landmarkDestroyed whether nobody comes to this landmark any more
 * @param now the game time
 * @param stage the game's side
 */
public record FillSlotParams(
        ResidentSlot slot, boolean landmarkDestroyed, long now, SlotStage stage) {}
