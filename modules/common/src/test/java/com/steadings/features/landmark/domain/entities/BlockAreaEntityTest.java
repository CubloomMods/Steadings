package com.steadings.features.landmark.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BlockAreaEntityTest {
    // Covers x and z 0 to 15 and y 60 to 67; with the margin, x and z -2 to 17 and y 58 to 69.
    private final BlockAreaEntity lake = BlockAreaEntity.lake(0, 64, 0);

    private boolean reaches(int x, int y, int z) {
        return lake.reaches(x, y, z, x, y, z, 2);
    }

    @Nested
    @DisplayName("Method lake() behaves correctly")
    class LakeMethod {
        @Test
        void lakeCoversTheBoxMinecraftDigsIn() {
            assertEquals(
                    new BlockAreaEntity(16, 60, 32, 31, 67, 47), BlockAreaEntity.lake(16, 64, 32));
        }
    }

    @Nested
    @DisplayName("Method block() behaves correctly")
    class BlockMethod {
        @Test
        void blockCoversOneBlock() {
            assertEquals(new BlockAreaEntity(1, 2, 3, 1, 2, 3), BlockAreaEntity.block(1, 2, 3));
        }
    }

    @Nested
    @DisplayName("Method reaches() behaves correctly")
    class ReachesMethod {
        @Test
        void reachesWhatItCovers() {
            assertTrue(reaches(0, 60, 0));
            assertTrue(reaches(15, 67, 15));
            assertTrue(lake.reaches(-40, 40, -40, 40, 90, 40, 2));
        }

        @Test
        void reachesAcrossTheMargin() {
            assertTrue(reaches(-2, 64, 8));
            assertTrue(reaches(17, 64, 8));
            assertTrue(reaches(8, 64, -2));
            assertTrue(reaches(8, 64, 17));
            assertTrue(reaches(8, 58, 8));
            assertTrue(reaches(8, 69, 8));
        }

        @Test
        void reachesNothingFurtherAway() {
            assertFalse(reaches(-3, 64, 8));
            assertFalse(reaches(18, 64, 8));
            assertFalse(reaches(8, 64, -3));
            assertFalse(reaches(8, 64, 18));
            assertFalse(reaches(8, 57, 8));
            assertFalse(reaches(8, 70, 8));
        }

        @Test
        void reachesStopsAtItsEdgeWithoutAMargin() {
            assertTrue(lake.reaches(15, 64, 0, 15, 64, 0, 0));
            assertFalse(lake.reaches(16, 64, 0, 16, 64, 0, 0));
            assertTrue(lake.reaches(16, 64, 0, 16, 64, 0, 1));
        }
    }
}
