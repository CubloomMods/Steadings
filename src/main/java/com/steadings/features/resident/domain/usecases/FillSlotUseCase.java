package com.steadings.features.resident.domain.usecases;

import static com.steadings.core.constants.Constants.Resident.ENTITIES_LOADING_RETRY_TICKS;

import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.resident.domain.gateways.SlotGateway;
import java.util.Optional;
import java.util.UUID;

/** Fills a resident slot that is due. */
public final class FillSlotUseCase {
    /**
     * Spawns when the slot is due and its chunk and entities are loaded. A stale slot or an
     * unloaded chunk is left alone, since loading the chunk queues the slot again.
     */
    public FillSlotResult execute(FillSlotParams params) {
        ResidentSlotEntity slot = params.slot();
        SlotGateway stage = params.stage();
        // A later due time or a destroyed landmark makes this entry stale.
        if (params.landmarkDestroyed() || !slot.readyAt(params.now()) || !stage.positionLoaded()) {
            return new FillSlotResult(Optional.empty(), false);
        }
        if (!stage.entitiesLoaded()) {
            return new FillSlotResult(
                    Optional.of(params.now() + ENTITIES_LOADING_RETRY_TICKS), false);
        }
        Optional<UUID> resident = stage.spawn();
        if (resident.isPresent()) {
            // The slot names the resident first, so that its joining the level set nothing up.
            slot.spawned(resident.get());
            stage.settle();
        } else {
            slot.refused(params.now());
        }
        stage.changed();
        if (slot.pending()) return new FillSlotResult(Optional.of(slot.due()), false);
        return new FillSlotResult(Optional.empty(), !slot.alive());
    }
}
