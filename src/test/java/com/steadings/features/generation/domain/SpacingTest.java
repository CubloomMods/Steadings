package com.steadings.features.generation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SpacingTest {
    private static Candidate at(String landmark, int x, int z, int minDistance, long priority) {
        return building(landmark, x, z, minDistance, priority, 1);
    }

    /** A candidate with a square building of the given side, centred on its chunk. */
    private static Candidate building(
            String landmark, int x, int z, int minDistance, long priority, int side) {
        Footprint footprint = Footprint.centred(x * 16 + 7, z * 16 + 7, side, side, 0);
        return new Candidate(landmark, x, z, minDistance, priority, footprint);
    }

    private static boolean yields(Candidate self, Candidate... rivals) {
        return Spacing.yields(self, List.of(rivals).stream(), rival -> true);
    }

    private static Set<Candidate> winners(List<Candidate> asked, List<Candidate> rivals) {
        return asked.stream()
                .filter(self -> !Spacing.yields(self, rivals.stream(), rival -> true))
                .collect(Collectors.toSet());
    }

    @Nested
    @DisplayName("Method yields() behaves correctly")
    class YieldsMethod {
        @Test
        void yieldsForTheLowerPriorityOfTwoCloseCandidates() {
            Candidate low = at("a", 0, 0, 4, 1);
            Candidate high = at("b", 3, -3, 4, 2);

            assertTrue(yields(low, high));
            assertFalse(yields(high, low));
        }

        @Test
        void yieldsUsesTheLargerWishAndTakesTheDistanceAsFarEnough() {
            assertFalse(yields(at("a", 0, 0, 4, 1), at("b", 4, 0, 4, 2)));
            assertTrue(yields(at("a", 0, 0, 0, 1), at("b", 5, 5, 6, 2)));
            assertTrue(yields(at("a", 0, 0, 6, 1), at("b", 5, 5, 0, 2)));
            assertFalse(yields(at("a", 0, 0, 0, 1), at("b", 1, 0, 0, 2)));
        }

        @Test
        void yieldsForOverlappingBuildingsWhateverTheDistanceWishes() {
            Candidate self = building("a", 0, 0, 0, 1, 40);

            assertTrue(yields(self, building("b", 2, 0, 0, 2, 40)));
            assertTrue(yields(self, building("a", 2, 0, 0, 2, 40)));
            assertFalse(yields(self, building("b", 3, 0, 0, 2, 40)));
            assertFalse(yields(self, building("b", 2, 0, 0, 0, 40)));
        }

        @Test
        void yieldsNeverForCopiesOfOneLandmarkAndDoesNotEvaluateThem() {
            Candidate self = at("a", 0, 0, 4, 1);
            List<Candidate> asked = new ArrayList<>();

            assertFalse(
                    Spacing.yields(
                            self,
                            List.of(at("a", 1, 0, 4, 2), at("a", 0, 0, 4, 3)).stream(),
                            asked::add));
            assertEquals(List.of(), asked);
        }

        @Test
        void yieldsNeverToItselfOrToOneThatCannotGenerate() {
            Candidate self = at("a", 0, 0, 4, 1);
            Candidate stronger = at("b", 1, 0, 4, 2);

            assertFalse(yields(self, self));
            assertFalse(Spacing.yields(self, List.of(stronger).stream(), rival -> false));
        }

        @Test
        void yieldsToAWinnerThatItselfYields() {
            Candidate low = at("a", 0, 0, 4, 1);
            Candidate middle = at("b", 3, 0, 4, 2);
            Candidate high = at("c", 6, 0, 4, 3);

            assertTrue(yields(middle, low, high));
            assertTrue(yields(low, middle, high));
        }

        @Test
        void yieldsAsksOnlyRivalsThatWouldWinWhetherTheyCouldGenerate() {
            Candidate self = at("b", 0, 0, 4, 5);
            List<Candidate> asked = new ArrayList<>();

            Spacing.yields(
                    self,
                    List.of(self, at("c", 1, 0, 4, 1), at("d", 40, 0, 4, 9), at("e", 2, 0, 4, 9))
                            .stream(),
                    asked::add);

            assertEquals(List.of(at("e", 2, 0, 4, 9)), asked);
        }

        @Test
        void yieldsLeavesOneWinnerForEqualPriorities() {
            Candidate first = at("a", 0, 0, 4, 5);

            for (Candidate other :
                    List.of(at("b", 0, 0, 4, 5), at("a", 1, 0, 4, 5), at("a", 0, 1, 4, 5))) {
                assertTrue(first.outranks(other));
                assertFalse(other.outranks(first));
            }
        }

        @Test
        void yieldsGivesTheSameWinnersInAnyOrderAndNeverTooClose() {
            Random random = new Random(7);
            List<Candidate> field = new ArrayList<>();
            for (int i = 0; i < 300; i++) {
                field.add(
                        at(
                                "landmark" + i % 5,
                                random.nextInt(80),
                                random.nextInt(80),
                                i % 5 + 2,
                                random.nextLong()));
            }
            Set<Candidate> winners = winners(field, field);

            Collections.shuffle(field, random);

            assertEquals(winners, winners(field, field.reversed()));
            assertFalse(winners.isEmpty());
            for (Candidate one : winners) {
                for (Candidate other : winners)
                    assertTrue(
                            one.landmark().equals(other.landmark()) || !one.tooClose(other),
                            one + " " + other);
            }
        }
    }

    @Nested
    @DisplayName("Method clashes() behaves correctly")
    class ClashesMethod {
        private final Candidate self = building("a", 0, 0, 0, 1, 40);
        private final Candidate rival = building("b", 1, 0, 0, 2, 40);
        private final Span surface = new Span(64, 70);
        private final Span cellar = new Span(-40, -30);

        @Test
        void clashesLetsBuildingsAtDifferentHeightsShareColumns() {
            assertFalse(Spacing.clashes(self, rival, false, surface, cellar));
            assertTrue(Spacing.clashes(self, rival, false, surface, new Span(70, 80)));
        }

        @Test
        void clashesCountsColumnsAloneForBuildingsOnTheSameGround() {
            assertTrue(Spacing.clashes(self, rival, true, surface, cellar));
        }

        @Test
        void clashesKeepsDifferentLandmarksApartAtAnyHeight() {
            Candidate wanting = building("a", 0, 0, 4, 1, 40);

            assertTrue(Spacing.clashes(wanting, rival, false, surface, cellar));
        }
    }

    @Nested
    @DisplayName("Method cells() behaves correctly")
    class CellsMethod {
        @Test
        void cellsCoverEveryChunkWithinReach() {
            assertEquals(List.of(-1, 0), Spacing.cells(0, 3, 8).boxed().toList());
            assertEquals(List.of(1), Spacing.cells(12, 3, 8).boxed().toList());
            assertEquals(List.of(-3, -2, -1), Spacing.cells(-4, 3, 3).boxed().toList());
            assertEquals(List.of(5), Spacing.cells(5, 0, 1).boxed().toList());
        }
    }
}
