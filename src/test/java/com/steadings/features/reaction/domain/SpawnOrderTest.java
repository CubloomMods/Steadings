package com.steadings.features.reaction.domain;

import static com.steadings.core.constants.ReactionConstants.MAX_SPAWN_TRIES;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.steadings.shared.Point;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SpawnOrderTest {

    @Nested
    @DisplayName("Method nearest() behaves correctly")
    class NearestMethod {
        @Test
        void nearestStartsAtTheCentreAndNeverComesCloserAgain() {
            var offsets = SpawnOrder.nearest(3, 2);

            assertEquals(new Point(0, 0, 0), offsets.get(0));
            int last = 0;
            for (Point offset : offsets) {
                int distance =
                        offset.x() * offset.x() + offset.y() * offset.y() + offset.z() * offset.z();
                assertEquals(Math.max(last, distance), distance);
                last = distance;
            }
        }

        @Test
        void nearestHoldsEveryPlaceOfTheUsualArea() {
            assertEquals(7 * 5 * 7, SpawnOrder.nearest(3, 2).stream().distinct().count());
        }

        @Test
        void nearestStopsAtTheMostTriedInALargeArea() {
            assertEquals(MAX_SPAWN_TRIES, SpawnOrder.nearest(16, 16).size());
        }

        @Test
        void nearestStaysWithinAFlatArea() {
            assertEquals(9, SpawnOrder.nearest(1, 0).size());
        }
    }
}
