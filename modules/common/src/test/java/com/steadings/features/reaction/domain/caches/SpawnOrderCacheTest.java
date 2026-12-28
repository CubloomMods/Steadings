package com.steadings.features.reaction.domain.caches;

import static com.steadings.core.constants.Constants.Reaction.MAX_SPAWN_TRIES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.shared.domain.entities.PointEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SpawnOrderCacheTest {

    @Nested
    @DisplayName("Method nearest() behaves correctly")
    class NearestMethod {
        @Test
        void nearestStartsAtTheCentreAndNeverComesCloserAgain() {
            var offsets = new SpawnOrderCache().nearest(3, 2);

            assertEquals(new PointEntity(0, 0, 0), offsets.get(0));
            int last = 0;
            for (PointEntity offset : offsets) {
                int distance =
                        offset.x() * offset.x() + offset.y() * offset.y() + offset.z() * offset.z();
                assertEquals(Math.max(last, distance), distance);
                last = distance;
            }
        }

        @Test
        void nearestHoldsEveryPlaceOfTheUsualArea() {
            assertEquals(
                    7 * 5 * 7, new SpawnOrderCache().nearest(3, 2).stream().distinct().count());
        }

        @Test
        void nearestStopsAtTheMostTriedInALargeArea() {
            var offsets = new SpawnOrderCache().nearest(16, 16);

            assertEquals(MAX_SPAWN_TRIES, offsets.size());
            assertTrue(offsets.contains(new PointEntity(5, 0, 0)));
            assertFalse(offsets.contains(new PointEntity(16, 0, 0)));
        }

        @Test
        void nearestStaysWithinAFlatArea() {
            assertEquals(9, new SpawnOrderCache().nearest(1, 0).size());
        }

        @Test
        void nearestGivesTheKeptOrderForTheSameAreaAndAnotherForADifferentOne() {
            var order = new SpawnOrderCache();

            var first = order.nearest(2, 1);

            assertSame(first, order.nearest(2, 1));
            assertEquals(3 * 3 * 3, order.nearest(1, 1).size());
        }
    }
}
