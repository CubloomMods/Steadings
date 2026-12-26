package com.steadings.features.world.usecases;

import com.steadings.features.resident.domain.ResidentSlot;

/** What filling a due slot needs. */
public record FillSlotParams(
        /** The slot that waits for a resident. */
        ResidentSlot slot,
        /** Whether nobody comes to this landmark any more. */
        boolean landmarkDestroyed,
        /** The game time. */
        long now,
        /** The game's side. */
        SlotStage stage) {}
