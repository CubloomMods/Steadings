package com.steadings.features.resident.domain.usecases;

import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.resident.domain.gateways.SlotGateway;

/** What filling a due slot needs. */
public record FillSlotParams(
        /** The slot that waits for a resident. */
        ResidentSlotEntity slot,
        /** Whether nobody comes to this landmark any more. */
        boolean landmarkDestroyed,
        /** The game time. */
        long now,
        /** The game's side. */
        SlotGateway stage) {}
