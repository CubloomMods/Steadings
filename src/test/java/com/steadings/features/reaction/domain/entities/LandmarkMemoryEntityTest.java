package com.steadings.features.reaction.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LandmarkMemoryEntityTest {
    private final LandmarkMemoryEntity memory = new LandmarkMemoryEntity();
    private final UUID player = UUID.randomUUID();
    private final RuleMarkEntity mark = new RuleMarkEntity("died/0", Optional.of(player));

    private static ReinforcementEntity one(String group) {
        return new ReinforcementEntity(
                UUID.randomUUID(), group, "minecraft:overworld", 0, Optional.empty());
    }

    @Nested
    @DisplayName("Method standings() behaves correctly")
    class StandingsMethod {
        @Test
        void favorKeepsWithinTheGivenLimits() {
            memory.favor(player, 100, new LimitsEntity(3, 2, 32, -5, 7));

            assertEquals(7, memory.standing(player));
        }

        @Test
        void standingsStartsEmptyAndKeepsOnlyNonZeroStanding() {
            assertEquals(0, memory.standing(player));

            memory.favor(player, 5, LimitsEntity.USUAL);
            memory.favor(player, -5, LimitsEntity.USUAL);

            assertEquals(Map.of(), memory.standings());
        }
    }

    @Nested
    @DisplayName("Method used() behaves correctly")
    class UsedMethod {
        @Test
        void usedTellsMarksApartByRuleAndPlayer() {
            memory.use(mark);

            assertTrue(memory.used(mark));
            assertFalse(memory.used(new RuleMarkEntity("died/0", Optional.empty())));
            assertFalse(memory.used(new RuleMarkEntity("died/1", Optional.of(player))));
        }
    }

    @Nested
    @DisplayName("Method cooling() behaves correctly")
    class CoolingMethod {
        @Test
        void coolingEndsAndTheCooldownIsThenForgotten() {
            memory.cool(mark, 100);

            assertTrue(memory.cooling(mark, 99));
            assertFalse(memory.cooling(mark, 100));
            memory.forgetCooled(100);
            assertEquals(Map.of(), memory.coolingDown());
        }
    }

    @Nested
    @DisplayName("Method room() behaves correctly")
    class RoomMethod {
        @Test
        void roomLimitsReinforcementsPerActionAndPerLandmark() {
            ReinforcementEntity first = one("a");
            memory.count(first);
            memory.count(first.seen("minecraft:the_nether", 3));
            memory.count(one("a"));
            memory.count(one("b"));

            assertEquals(3, memory.reinforcements().size());
            assertEquals(1, memory.room("a", 3, 32));
            assertEquals(0, memory.room("a", 2, 32));
            assertEquals(0, memory.room("c", 8, 3));
            assertTrue(memory.forget(first.id()));
            assertFalse(memory.forget(first.id()));
            assertEquals(1, memory.room("c", 8, 3));
        }
    }

    @Nested
    @DisplayName("Method restorePoint() behaves correctly")
    class RestorePointMethod {
        @Test
        void restorePointTakesAReservationBack() {
            Runnable restore = memory.restorePoint();
            memory.count(one("a"));

            restore.run();

            assertEquals(java.util.List.of(), memory.reinforcements());
        }

        @Test
        void restorePointPutsEverythingBack() {
            memory.favor(player, 3, LimitsEntity.USUAL);
            Runnable restore = memory.restorePoint();
            memory.favor(player, 10, LimitsEntity.USUAL);
            memory.use(mark);
            memory.cool(mark, 100);

            restore.run();

            assertEquals(3, memory.standing(player));
            assertFalse(memory.used(mark));
            assertFalse(memory.cooling(mark, 0));
        }
    }

    @Nested
    @DisplayName("Method arrive() behaves correctly")
    class ArriveMethod {
        @Test
        void arriveFreesAReservedPlaceOnlyAfterACleanRefusal() {
            ReinforcementEntity accepted = one("a");
            ReinforcementEntity refused = one("a");
            ReinforcementEntity failed = one("a");
            memory.count(accepted);
            memory.count(refused);
            memory.count(failed);

            assertTrue(memory.arrive(accepted.id(), () -> true));
            assertFalse(memory.arrive(refused.id(), () -> false));
            // Thrown after the game already had it, as a listener or a rider can: it must stay
            // counted.
            assertThrows(
                    IllegalStateException.class,
                    () ->
                            memory.arrive(
                                    failed.id(),
                                    () -> {
                                        throw new IllegalStateException();
                                    }));

            assertEquals(java.util.List.of(accepted, failed), memory.reinforcements());
        }
    }
}
