package com.steadings.features.landmark.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.landmark.domain.entities.CandidateEntity;
import com.steadings.features.landmark.domain.entities.FootprintEntity;
import com.steadings.features.landmark.domain.entities.SpanEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SpacingCalculatorTest {
    /** A candidate whose building covers one column. */
    private static CandidateEntity at(String landmark, int x, int z, long priority) {
        return building(landmark, x, z, priority, 1);
    }

    /** A candidate with a square building of the given side, centred on its chunk. */
    private static CandidateEntity building(
            String landmark, int x, int z, long priority, int side) {
        FootprintEntity footprint = FootprintEntity.centred(x * 16 + 7, z * 16 + 7, side, side, 0);
        return new CandidateEntity(landmark, x, z, priority, footprint);
    }

    private static boolean yields(CandidateEntity self, CandidateEntity... rivals) {
        return SpacingCalculator.yields(self, List.of(rivals).stream(), rival -> true);
    }

    private static Set<CandidateEntity> winners(
            List<CandidateEntity> asked, List<CandidateEntity> rivals) {
        return asked.stream()
                .filter(self -> !SpacingCalculator.yields(self, rivals.stream(), rival -> true))
                .collect(Collectors.toSet());
    }

    @Nested
    @DisplayName("Method yields() behaves correctly")
    class YieldsMethod {
        @Test
        void yieldsForTheLowerPriorityOfTwoOverlappingBuildings() {
            CandidateEntity low = building("a", 0, 0, 1, 40);
            CandidateEntity high = building("b", 2, 0, 2, 40);

            assertTrue(yields(low, high));
            assertFalse(yields(high, low));
        }

        @Test
        void yieldsForAnOverlappingCopyOfItsOwn() {
            assertTrue(yields(building("a", 0, 0, 1, 40), building("a", 2, 0, 2, 40)));
        }

        @Test
        void yieldsNeverForNeighboursThatShareNoColumnAndDoesNotEvaluateThem() {
            List<CandidateEntity> asked = new ArrayList<>();

            assertFalse(
                    SpacingCalculator.yields(
                            building("a", 0, 0, 1, 16),
                            List.of(building("b", 1, 0, 2, 16), building("a", 0, 1, 3, 16))
                                    .stream(),
                            asked::add));
            assertEquals(List.of(), asked);
        }

        @Test
        void yieldsNeverToItselfOrToOneThatCannotGenerate() {
            CandidateEntity self = building("a", 0, 0, 1, 40);
            CandidateEntity stronger = building("b", 1, 0, 2, 40);

            assertFalse(yields(self, self));
            assertFalse(SpacingCalculator.yields(self, List.of(stronger).stream(), rival -> false));
        }

        @Test
        void yieldsToAWinnerThatItselfYields() {
            CandidateEntity low = building("a", 0, 0, 1, 40);
            CandidateEntity middle = building("b", 2, 0, 2, 40);
            CandidateEntity high = building("c", 4, 0, 3, 40);

            assertTrue(yields(middle, low, high));
            assertTrue(yields(low, middle, high));
        }

        @Test
        void yieldsAsksOnlyRivalsThatWouldWinWhetherTheyCouldGenerate() {
            CandidateEntity self = building("b", 0, 0, 5, 40);
            CandidateEntity winner = building("e", 2, 0, 9, 40);
            List<CandidateEntity> asked = new ArrayList<>();

            SpacingCalculator.yields(
                    self,
                    List.of(self, building("c", 1, 0, 1, 40), building("d", 40, 0, 9, 40), winner)
                            .stream(),
                    asked::add);

            assertEquals(List.of(winner), asked);
        }

        @Test
        void yieldsLeavesOneWinnerForEqualPriorities() {
            CandidateEntity first = at("a", 0, 0, 5);

            for (CandidateEntity other :
                    List.of(at("b", 0, 0, 5), at("a", 1, 0, 5), at("a", 0, 1, 5))) {
                assertTrue(first.outranks(other));
                assertFalse(other.outranks(first));
            }
        }

        @Test
        void yieldsGivesTheSameWinnersInAnyOrderAndNoneThatOverlap() {
            Random random = new Random(7);
            List<CandidateEntity> field = new ArrayList<>();
            for (int i = 0; i < 300; i++) {
                field.add(
                        building(
                                "landmark" + i % 5,
                                random.nextInt(80),
                                random.nextInt(80),
                                random.nextLong(),
                                48));
            }
            Set<CandidateEntity> winners = winners(field, field);

            Collections.shuffle(field, random);

            assertEquals(winners, winners(field, field.reversed()));
            assertFalse(winners.isEmpty());
            for (CandidateEntity one : winners) {
                for (CandidateEntity other : winners)
                    assertTrue(
                            one.samePlace(other) || !one.footprint().overlaps(other.footprint()),
                            one + " " + other);
            }
        }
    }

    @Nested
    @DisplayName("Method clashes() behaves correctly")
    class ClashesMethod {
        private final SpanEntity surface = new SpanEntity(64, 70);
        private final SpanEntity cellar = new SpanEntity(-40, -30);

        @Test
        void clashesLetsBuildingsAtDifferentHeightsShareColumns() {
            assertFalse(SpacingCalculator.clashes(false, surface, cellar));
            assertTrue(SpacingCalculator.clashes(false, surface, new SpanEntity(70, 80)));
        }

        @Test
        void clashesCountsColumnsAloneForBuildingsOnTheSameGround() {
            assertTrue(SpacingCalculator.clashes(true, surface, cellar));
        }
    }

    @Nested
    @DisplayName("Method cells() behaves correctly")
    class CellsMethod {
        @Test
        void cellsCoverEveryChunkWithinReach() {
            assertEquals(List.of(-1, 0), SpacingCalculator.cells(0, 3, 8).boxed().toList());
            assertEquals(List.of(1), SpacingCalculator.cells(12, 3, 8).boxed().toList());
            assertEquals(List.of(-3, -2, -1), SpacingCalculator.cells(-4, 3, 3).boxed().toList());
            assertEquals(List.of(5), SpacingCalculator.cells(5, 0, 1).boxed().toList());
        }
    }
}
