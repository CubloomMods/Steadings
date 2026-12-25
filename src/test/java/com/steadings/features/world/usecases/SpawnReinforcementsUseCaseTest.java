package com.steadings.features.world.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.reaction.domain.LandmarkMemory;
import com.steadings.features.reaction.domain.Reinforcement;
import com.steadings.features.reaction.domain.Step;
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
    private final LandmarkMemory memory = new LandmarkMemory();
    private final Stage stage = new Stage();

    private Optional<Step> execute(SpawnReinforcementsUseCase useCase, int count, int maxAlive) {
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

    private static final class Stage implements ReinforcementStage {
        private final Set<UUID> gone = new HashSet<>();
        private final List<String> told = new ArrayList<>();
        private boolean accepts = true;
        private boolean throwing;
        private int made;

        @Override
        public boolean vanished(Reinforcement one) {
            return gone.contains(one.id());
        }

        @Override
        public List<Arrival> prepare(int wanted) {
            List<Arrival> ready = new ArrayList<>();
            for (int i = 0; i < wanted; i++) {
                UUID id = new UUID(0, ++made);
                ready.add(
                        new Arrival() {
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

    private void run(Step step) {
        step.record().run();
        step.perform().run();
    }

    @Nested
    @DisplayName("Method execute() behaves correctly")
    class ExecuteMethod {
        @Test
        void executeReservesAPlaceForEachBeforeAnyIsAdded() {
            Step step = execute(new SpawnReinforcementsUseCase(), 3, 2).orElseThrow();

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
