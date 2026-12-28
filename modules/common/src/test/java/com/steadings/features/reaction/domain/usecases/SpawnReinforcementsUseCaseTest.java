package com.steadings.features.reaction.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.reaction.domain.entities.LandmarkMemoryEntity;
import com.steadings.features.reaction.domain.entities.ReinforcementEntity;
import com.steadings.features.reaction.domain.entities.StepEntity;
import com.steadings.features.reaction.domain.gateways.ArrivalGateway;
import com.steadings.features.reaction.domain.gateways.ReinforcementGateway;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SpawnReinforcementsUseCaseTest {
    private final LandmarkMemoryEntity memory = new LandmarkMemoryEntity();
    private final Stage stage = new Stage();

    private Optional<StepEntity> execute(
            SpawnReinforcementsUseCase useCase, int count, int maxAlive) {
        return useCase.execute(
                new SpawnReinforcementsParams(
                        memory,
                        "attacked/0",
                        count,
                        maxAlive,
                        32,
                        "minecraft:overworld",
                        Optional.empty(),
                        stage));
    }

    private static final class Stage implements ReinforcementGateway {
        private final Set<UUID> gone = new HashSet<>();
        private final List<String> told = new ArrayList<>();
        private boolean accepts = true;
        private boolean throwing;
        private int made;

        @Override
        public boolean vanished(ReinforcementEntity one) {
            return gone.contains(one.id());
        }

        @Override
        public List<ArrivalGateway> prepare(int wanted) {
            List<ArrivalGateway> ready = new ArrayList<>();
            for (int i = 0; i < wanted; i++) {
                UUID id = new UUID(0, ++made);
                ready.add(
                        new ArrivalGateway() {
                            @Override
                            public UUID id() {
                                return id;
                            }

                            @Override
                            public long chunk() {
                                return 7;
                            }

                            @Override
                            public boolean add() {
                                if (throwing) throw new IllegalStateException("broken mob");
                                return accepts;
                            }
                        });
            }
            return ready;
        }

        @Override
        public void changed() {
            told.add("changed");
        }

        @Override
        public void refused() {
            told.add("refused");
        }

        @Override
        public void failed(RuntimeException error) {
            told.add("failed");
        }
    }

    private void run(StepEntity step) {
        step.record().run();
        step.perform().run();
    }

    @Nested
    @DisplayName("Method execute() behaves correctly")
    class ExecuteMethod {
        @Test
        void executeReservesAPlaceForEachBeforeAnyIsAdded() {
            StepEntity step = execute(new SpawnReinforcementsUseCase(), 3, 2).orElseThrow();

            step.record().run();

            assertEquals(2, memory.reinforcements().size());
            assertTrue(step.durable());
        }

        @Test
        void executeGivesNothingWhenEveryPlaceIsTaken() {
            run(execute(new SpawnReinforcementsUseCase(), 2, 2).orElseThrow());

            assertEquals(Optional.empty(), execute(new SpawnReinforcementsUseCase(), 1, 2));
        }

        @Test
        void executeFreesThePlaceOfOneTheGameRefuses() {
            stage.accepts = false;

            run(execute(new SpawnReinforcementsUseCase(), 1, 1).orElseThrow());

            assertTrue(memory.reinforcements().isEmpty());
            assertEquals(List.of("changed", "refused"), stage.told);
        }

        @Test
        void executeKeepsThePlaceOfOneThatFailsWhileBeingAdded() {
            stage.throwing = true;

            run(execute(new SpawnReinforcementsUseCase(), 1, 1).orElseThrow());

            assertEquals(1, memory.reinforcements().size());
            assertEquals(List.of("failed"), stage.told);
        }

        @Test
        void executeForgetsOneThatVanishedAndBringsAnother() {
            run(execute(new SpawnReinforcementsUseCase(), 1, 1).orElseThrow());
            stage.gone.add(new UUID(0, 1));

            assertTrue(execute(new SpawnReinforcementsUseCase(), 1, 1).isPresent());
            assertEquals(List.of("changed"), stage.told);
        }
    }
}
