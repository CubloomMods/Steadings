package com.steadings.features.reaction.domain.usecases;

import com.steadings.features.reaction.domain.entities.LandmarkMemoryEntity;
import com.steadings.features.reaction.domain.entities.ReinforcementEntity;
import com.steadings.features.reaction.domain.entities.StepEntity;
import com.steadings.features.reaction.domain.gateways.ArrivalGateway;
import com.steadings.features.reaction.domain.gateways.ReinforcementGateway;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Brings reinforcements within the landmark's limits. */
public final class SpawnReinforcementsUseCase {
    /** Reserved in this event and not yet added, so not to be taken for gone. */
    private final Set<UUID> arriving = new HashSet<>();

    /** The step that reserves and then adds them, or empty when none can come. */
    public Optional<StepEntity> execute(SpawnReinforcementsParams params) {
        LandmarkMemoryEntity memory = params.memory();
        ReinforcementGateway stage = params.stage();
        forgetVanished(memory, stage);
        int wanted =
                Math.min(
                        params.count(),
                        memory.room(params.group(), params.maxAlive(), params.landmarkLimit()));
        if (wanted == 0) return Optional.empty();
        List<ArrivalGateway> ready = stage.prepare(wanted);
        if (ready.isEmpty()) return Optional.empty();
        return Optional.of(
                new StepEntity(
                        () -> reserve(params, ready), () -> add(memory, stage, ready), true));
    }

    /** Counts the arrivals as taken before any is added. */
    private void reserve(SpawnReinforcementsParams params, List<ArrivalGateway> ready) {
        for (ArrivalGateway one : ready) {
            arriving.add(one.id());
            params.memory()
                    .count(
                            new ReinforcementEntity(
                                    one.id(),
                                    params.group(),
                                    params.dimension(),
                                    one.chunk(),
                                    params.target()));
        }
    }

    /** One that was refused frees its place again. */
    private void add(
            LandmarkMemoryEntity memory, ReinforcementGateway stage, List<ArrivalGateway> ready) {
        for (ArrivalGateway one : ready) {
            try {
                if (!memory.arrive(one.id(), one::add)) {
                    stage.changed();
                    stage.refused();
                }
            } catch (RuntimeException broken) {
                stage.failed(broken);
            }
            arriving.remove(one.id());
        }
    }

    /**
     * Drops those that are gone without the game having said so, which a crash can leave behind.
     * One that turns up later is counted again.
     */
    private void forgetVanished(LandmarkMemoryEntity memory, ReinforcementGateway stage) {
        for (ReinforcementEntity one : memory.reinforcements()) {
            if (arriving.contains(one.id()) || !stage.vanished(one)) continue;
            if (memory.forget(one.id())) stage.changed();
        }
    }
}
