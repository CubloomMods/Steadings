package com.steadings.shared.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PointEntityTest {
    @Nested
    @DisplayName("Method chunk() behaves correctly")
    class ChunkMethod {
        @Test
        void chunkGivesTheKeyOfTheChunkHoldingThePoint() {
            assertEquals(PointEntity.chunkKey(1, 2), new PointEntity(16, 70, 47).chunk());
        }

        @Test
        void chunkRoundsDownBelowZero() {
            assertEquals(PointEntity.chunkKey(-1, -2), new PointEntity(-1, -64, -17).chunk());
        }
    }

    @Nested
    @DisplayName("Method chunkKey() behaves correctly")
    class ChunkKeyMethod {
        @Test
        void chunkKeyPacksXBelowZ() {
            assertEquals(0x00000002_00000001L, PointEntity.chunkKey(1, 2));
            assertEquals(0x00000000_FFFFFFFFL, PointEntity.chunkKey(-1, 0));
        }
    }
}
