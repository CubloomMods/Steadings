package com.steadings.features.world.usecases;

import com.steadings.features.reaction.domain.LandmarkMemory;
import com.steadings.features.reaction.domain.Reinforcement;
import com.steadings.features.reaction.domain.Step;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Brings the reinforcements of one event: places are reserved before any entity is added, so that
 * the limits hold over a restart. Use one instance for one event.
 */
public final class SpawnReinforcementsUseCase {
    /** Reserved in this event and not yet added, so not to be taken for gone. */
    private final Set<UUID> arriving = new HashSet<>();

    /** The step that reserves and then adds them, or empty when none can come. */
    public Optional<Step> execute(SpawnReinforcementsParams params) {
        LandmarkMemory memory = params.memory();
        ReinforcementStage stage = params.stage();
        forgetVanished(memory, stage);
        int wanted =
                Math.min(
                        params.count(),
                        memory.room(params.group(), params.maxAlive(), params.landmarkLimit()));
        if (wanted == 0) return Optional.empty();
        List<Arrival> ready = stage.prepare(wanted);
        if (ready.isEmpty()) return Optional.empty();
        return Optional.of(
                new Step(() -> reserve(params, ready), () -> add(memory, stage, ready), true));
    }

    private void reserve(SpawnReinforcementsParams params, List<Arrival> ready) {
        for (Arrival one : ready) {
            arriving.add(one.id());
            params.memory()
                    .count(
                            new Reinforcement(
                                    one.id(),
                                    params.group(),
                                    params.dimension(),
                                    one.chunk(),
                                    params.target()));
        }
    }

    /** One that was refused frees its place again. */
    private void add(LandmarkMemory memory, ReinforcementStage stage, List<Arrival> ready) {
        for (Arrival one : ready) {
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
    private void forgetVanished(LandmarkMemory memory, ReinforcementStage stage) {
        for (Reinforcement one : memory.reinforcements()) {
            if (arriving.contains(one.id()) || !stage.vanished(one)) continue;
            if (memory.forget(one.id())) stage.changed();
        }
    }
}
