package com.steadings.shared.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PointEntityTest {
    @Nested
    @DisplayName("Method hashCode() behaves correctly")
    class HashCodeMethod {
        // Large templates are hashed block by block: clustered hashes make loading take minutes.
        private final List<PointEntity> box = box(40);

        private static List<PointEntity> box(int side) {
            List<PointEntity> points = new ArrayList<>();
            for (int x = 0; x < side; x++)
                for (int y = 0; y < side; y++)
                    for (int z = 0; z < side; z++) points.add(new PointEntity(x, y, z));
            return points;
        }

        private long used(IntUnaryOperator slot) {
            return box.stream()
                    .mapToInt(point -> slot.applyAsInt(point.hashCode()))
                    .distinct()
                    .count();
        }

        @Test
        void hashCodeGivesNeighbouringPointsDifferentHashes() {
            assertTrue(used(hash -> hash) > box.size() * 0.999);
        }

        @Test
        void hashCodeSpreadsNeighbouringPointsOverAnImmutableMap() {
            // Twice as many slots as keys, as Map.copyOf makes: random hashes fill 0.79 per key.
            assertTrue(used(hash -> Math.floorMod(hash, box.size() * 2)) > box.size() * 0.75);
        }

        @Test
        void hashCodeSpreadsNeighbouringPointsOverAHashMap() {
            // 2^18 buckets picked as HashMap picks them: random hashes fill 0.89 per key.
            assertTrue(used(hash -> (hash ^ (hash >>> 16)) & 0x3FFFF) > box.size() * 0.85);
        }

        @Test
        void hashCodeIsTheSameForEqualPoints() {
            assertEquals(
                    new PointEntity(-7, 300, 12).hashCode(),
                    new PointEntity(-7, 300, 12).hashCode());
        }
    }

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
