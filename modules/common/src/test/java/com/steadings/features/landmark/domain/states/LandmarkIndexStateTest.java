package com.steadings.features.landmark.domain.states;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.landmark.domain.entities.GuardedAreaEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentPolicyEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LandmarkIndexStateTest {
    private final LandmarkIndexState index = new LandmarkIndexState();

    private LandmarkRecordEntity add(String type, int x, int z) {
        LandmarkRecordEntity record =
                new LandmarkRecordEntity(
                        type,
                        PointEntity.chunkKey(x >> 4, z >> 4),
                        new PointEntity(x, 64, z),
                        Optional.of(new PointEntity(x, 64, z)),
                        false,
                        List.of(),
                        com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE);
        assertTrue(index.register(record));
        return record;
    }

    private LandmarkRecordEntity addReal(int x, int z, UUID entity, PointEntity at) {
        LandmarkRecordEntity record =
                new LandmarkRecordEntity(
                        "s:real",
                        PointEntity.chunkKey(x >> 4, z >> 4),
                        new PointEntity(x, 64, z),
                        Optional.of(new PointEntity(x, 64, z)),
                        false,
                        List.of(),
                        com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE);
        record.anchoredBy(
                new RealAnchorEntity(
                        com.steadings.features.anchor.domain.entities.AnchorSettingsEntity.NONE,
                        "minecraft:sand",
                        Optional.ofNullable(entity),
                        Optional.ofNullable(at)));
        assertTrue(index.register(record));
        return record;
    }

    private void addGuarding(int margin) {
        LandmarkRecordEntity record =
                new LandmarkRecordEntity(
                        "s:guarded",
                        0,
                        new PointEntity(8, 64, 8),
                        Optional.of(new PointEntity(8, 64, 8)),
                        false,
                        List.of(),
                        com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE);
        record.guard(
                GuardedAreaEntity.around(
                        new PointEntity(0, 60, 0), new PointEntity(20, 70, 20), margin));
        assertTrue(index.register(record));
    }

    @Nested
    @DisplayName("Method guardedAt() behaves correctly")
    class GuardedAtMethod {
        @Test
        void guardedAtCoversTheMarginAcrossChunksAndNoFurther() {
            addGuarding(32);

            assertTrue(index.guardedAt(new PointEntity(-32, 64, -32)));
            assertTrue(index.guardedAt(new PointEntity(52, 102, 52)));
            assertFalse(index.guardedAt(new PointEntity(-33, 64, 0)));
            assertFalse(index.guardedAt(new PointEntity(53, 64, 0)));
            assertFalse(index.guardedAt(new PointEntity(0, 103, 0)));
        }

        @Test
        void guardedAtGuardsNothingOnceTheLandmarkIsDestroyed() {
            addGuarding(0);

            index.destroyAt(new PointEntity(8, 64, 8));

            assertFalse(index.guardedAt(new PointEntity(8, 64, 8)));
        }

        @Test
        void guardedAtIgnoresALandmarkThatDidNotAsk() {
            add("s:a", 0, 0);

            assertFalse(index.guardedAt(new PointEntity(0, 64, 0)));
        }
    }

    @Nested
    @DisplayName("Method register() behaves correctly")
    class RegisterMethod {
        @Test
        void registerKeepsWhatIsKnownOfAKnownLandmark() {
            LandmarkRecordEntity first = add("s:a", 0, 0);
            index.destroyAt(new PointEntity(0, 64, 0));

            boolean added =
                    index.register(
                            new LandmarkRecordEntity(
                                    "s:a",
                                    first.startChunk(),
                                    first.position(),
                                    first.anchor(),
                                    false,
                                    List.of(),
                                    com.steadings.features.reaction.domain.entities.ReactionsEntity
                                            .NONE));

            assertFalse(added);
            assertTrue(index.get("s:a", first.startChunk()).orElseThrow().destroyed());
        }

        @Test
        void registerListsALandmarkWithoutAnAnchorButNeverAnchorsIt() {
            index.register(
                    new LandmarkRecordEntity(
                            "s:a",
                            0,
                            new PointEntity(3, 64, 3),
                            Optional.empty(),
                            false,
                            List.of(),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE));

            assertEquals(List.of(), index.destroyAt(new PointEntity(3, 64, 3)));
            assertTrue(index.nearest("s:a", 0, 0, 10).isPresent());
            assertEquals(1, index.all().size());
        }
    }

    @Nested
    @DisplayName("Method nearest() behaves correctly")
    class NearestMethod {
        @Test
        void nearestFindsTheActiveLandmarkOfTheTypeWithinTheDistance() {
            LandmarkRecordEntity near = add("s:a", 100, 0);
            LandmarkRecordEntity far = add("s:a", 300, 0);
            add("s:b", 1, 0);

            assertEquals(Optional.of(near), index.nearest("s:a", 0, 0, 1000));
            assertEquals(Optional.of(near), index.nearest("s:a", 0, 0, 100));
            assertEquals(Optional.empty(), index.nearest("s:a", 0, 0, 99));
            index.destroyAt(near.position());
            assertEquals(Optional.of(far), index.nearest("s:a", 0, 0, 1000));
            assertEquals(Optional.empty(), index.nearest("s:c", 0, 0, 1000));
        }

        @Test
        void nearestDoesNotOverflowAcrossTheWholeWorld() {
            LandmarkRecordEntity record = add("s:a", -29_000_000, -29_000_000);

            assertEquals(Optional.empty(), index.nearest("s:a", 29_000_000, 29_000_000, 1000));
            assertEquals(
                    Optional.of(record),
                    index.nearest("s:a", -29_000_000, -29_000_000, Integer.MAX_VALUE));
        }

        @Test
        void nearestMeasuresOverBothGroundAxes() {
            LandmarkRecordEntity record = add("s:a", 30, 40);

            assertEquals(Optional.of(record), index.nearest("s:a", 0, 0, 50));
            assertEquals(Optional.empty(), index.nearest("s:a", 0, 0, 49));
        }

        @Test
        void nearestFindsNothingForExtremeArguments() {
            add("s:a", 0, 0);

            assertEquals(Optional.empty(), index.nearest("s:a", 0, 0, -5));
            assertEquals(
                    Optional.empty(),
                    index.nearest("s:a", Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE));
        }
    }

    @Nested
    @DisplayName("Method destroyAt() behaves correctly")
    class DestroyAtMethod {
        @Test
        void destroyAtKeepsTheNeighbouringAnchors() {
            LandmarkRecordEntity lost = add("s:a", 1, 1);
            LandmarkRecordEntity kept = add("s:b", 3, 1);

            assertEquals(List.of(lost), index.destroyAt(lost.position()));
            assertEquals(List.of(kept), index.anchoredIn(PointEntity.chunkKey(0, 0)));
        }

        @Test
        void destroyAtDestroysOnlyAtTheAnchorAndOnlyOnce() {
            LandmarkRecordEntity record = add("s:a", -5, -5);

            assertEquals(List.of(), index.destroyAt(new PointEntity(-5, 65, -5)));
            assertEquals(List.of(record), index.anchoredIn(PointEntity.chunkKey(-1, -1)));
            assertEquals(List.of(record), index.destroyAt(new PointEntity(-5, 64, -5)));
            assertEquals(List.of(), index.destroyAt(new PointEntity(-5, 64, -5)));
            assertEquals(List.of(), index.anchoredIn(PointEntity.chunkKey(-1, -1)));
        }

        @Test
        void destroyAtCancelsWaitingResidentsAndKeepsTheLivingOnes() {
            ResidentEntity returning =
                    new ResidentEntity(
                            "a:b", Optional.empty(), Optional.of(10), ResidentPolicyEntity.NATIVE);
            ResidentSlotEntity waiting =
                    new ResidentSlotEntity("guard", new PointEntity(20, 64, 0), 0, returning);
            ResidentSlotEntity living =
                    new ResidentSlotEntity("cook", new PointEntity(21, 64, 0), 0, returning);
            living.spawned(java.util.UUID.randomUUID());
            LandmarkRecordEntity record =
                    new LandmarkRecordEntity(
                            "s:a",
                            0,
                            new PointEntity(0, 64, 0),
                            Optional.of(new PointEntity(0, 64, 0)),
                            false,
                            List.of(waiting, living),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE);
            index.register(record);

            assertEquals(List.of(record), index.withResidentsIn(PointEntity.chunkKey(1, 0)));
            assertEquals(List.of(), index.withResidentsIn(PointEntity.chunkKey(0, 0)));
            assertEquals(Optional.of(living), record.slot("cook", new PointEntity(21, 64, 0)));
            index.destroyAt(new PointEntity(0, 64, 0));

            assertFalse(waiting.pending());
            assertTrue(living.alive());
        }
    }

    @Nested
    @DisplayName("Method slot() behaves correctly")
    class SlotMethod {
        @Test
        void slotTellsResidentsAtOnePositionApartByName() {
            ResidentEntity resident =
                    new ResidentEntity(
                            "a:b", Optional.empty(), Optional.empty(), ResidentPolicyEntity.NATIVE);
            PointEntity shared = new PointEntity(1, 64, 1);
            ResidentSlotEntity guard = new ResidentSlotEntity("guard", shared, 0, resident);
            ResidentSlotEntity cook = new ResidentSlotEntity("cook", shared, 0, resident);
            LandmarkRecordEntity record =
                    new LandmarkRecordEntity(
                            "s:a",
                            0,
                            shared,
                            Optional.empty(),
                            false,
                            List.of(guard, cook),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE);

            assertEquals(Optional.of(guard), record.slot("guard", shared));
            assertEquals(Optional.of(cook), record.slot("cook", shared));
            assertEquals(Optional.empty(), record.slot("smith", shared));
            assertEquals(Optional.empty(), record.slot("cook", new PointEntity(2, 64, 1)));
        }
    }

    @Nested
    @DisplayName("Method realLoaded() behaves correctly")
    class RealLoadedMethod {
        @Test
        void realLoadedListsARealAnchorUntilDestroyedWhereverItLands() {
            LandmarkRecordEntity record =
                    new LandmarkRecordEntity(
                            "s:r",
                            0,
                            new PointEntity(15, 64, 5),
                            Optional.of(new PointEntity(15, 64, 5)),
                            false,
                            List.of(),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE);
            record.anchoredBy(
                    new RealAnchorEntity(
                            com.steadings.features.anchor.domain.entities.AnchorSettingsEntity.NONE,
                            "minecraft:sand",
                            Optional.empty(),
                            Optional.empty()));
            index.register(record);
            add("s:a", 1, 1);
            index.chunkLoaded(PointEntity.chunkKey(0, 0));
            index.chunkLoaded(PointEntity.chunkKey(1, 0));

            assertEquals(List.of(record), index.realLoaded());
            index.relocate(record, new PointEntity(16, 40, 5));
            assertEquals(List.of(), index.destroyAt(new PointEntity(15, 64, 5)));
            assertEquals(
                    List.of(),
                    index.anchoredIn(PointEntity.chunkKey(0, 0)).stream()
                            .filter(record::equals)
                            .toList());
            assertEquals(List.of(record), index.destroyAt(new PointEntity(16, 40, 5)));
            assertEquals(List.of(), index.destroyAt(new PointEntity(16, 40, 5)));
            assertEquals(List.of(), index.realLoaded());
        }

        @Test
        void realLoadedListsOnlyAnchorsInLoadedChunks() {
            LandmarkRecordEntity near = addReal(0, 0, null, null);

            assertEquals(List.of(), index.realLoaded());
            index.chunkLoaded(PointEntity.chunkKey(0, 0));
            index.chunkLoaded(PointEntity.chunkKey(9, 9));
            assertEquals(List.of(near), index.realLoaded());

            index.relocate(near, new PointEntity(16, 64, 0));
            assertEquals(List.of(), index.realLoaded());
            index.chunkLoaded(PointEntity.chunkKey(1, 0));
            assertEquals(List.of(near), index.realLoaded());

            index.chunkUnloaded(PointEntity.chunkKey(1, 0));
            assertEquals(List.of(), index.realLoaded());
        }

        @Test
        void realLoadedListsAnAnchorRegisteredIntoALoadedChunk() {
            index.chunkLoaded(PointEntity.chunkKey(0, 0));

            LandmarkRecordEntity record = addReal(0, 0, null, null);

            assertEquals(List.of(record), index.realLoaded());
        }
    }

    @Nested
    @DisplayName("Method get() behaves correctly")
    class GetMethod {
        @Test
        void getDoesNotTakeUnknownForDestroyed() {
            add("s:a", 0, 0);

            assertTrue(index.get("s:a", PointEntity.chunkKey(5, 5)).isEmpty());
            assertTrue(index.get("s:b", 0).isEmpty());
        }
    }

    @Nested
    @DisplayName("Method fallingAnchors() behaves correctly")
    class FallingAnchorsMethod {
        @Test
        void fallingAnchorsListsAnAnchorOnlyUntilItLands() {
            LandmarkRecordEntity record = addReal(15, 0, null, null);
            UUID entity = new UUID(1, 2);

            index.fall(record, entity, new PointEntity(15, 63, 0));

            assertEquals(List.of(record), index.fallingAnchors());
            assertEquals(Optional.of(record), index.falling(entity));

            index.land(record);

            assertEquals(List.of(), index.fallingAnchors());
            assertEquals(Optional.empty(), index.falling(entity));
            assertEquals(Optional.empty(), record.real().orElseThrow().fallingAt());
        }

        @Test
        void fallingAnchorsKeepsAnAnchorSavedInTheAirButNotADestroyedOne() {
            UUID entity = new UUID(1, 2);
            LandmarkRecordEntity record = addReal(15, 0, entity, new PointEntity(17, 70, 0));

            assertEquals(List.of(record), index.fallingAnchors());

            index.destroyAt(new PointEntity(15, 64, 0));

            assertEquals(List.of(), index.fallingAnchors());
            assertEquals(Optional.empty(), index.falling(entity));
        }
    }

    @Nested
    @DisplayName("Method realAt() behaves correctly")
    class RealAtMethod {
        @Test
        void realAtFindsNothingWhereAFallingAnchorWas() {
            LandmarkRecordEntity record = addReal(15, 0, null, null);
            PointEntity start = new PointEntity(15, 64, 0);
            assertEquals(Optional.of(record), index.realAt(start));

            index.fall(record, new UUID(1, 2), new PointEntity(15, 63, 0));
            assertEquals(Optional.empty(), index.realAt(start));

            index.land(record);
            assertEquals(Optional.of(record), index.realAt(start));
        }
    }
}
