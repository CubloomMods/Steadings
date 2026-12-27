package com.steadings.features.landmark.generation.domain.caches;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class HeightCacheTest {
    @Nested
    @DisplayName("Method at() behaves correctly")
    class AtMethod {
        @Test
        void atAsksOnceAndRepeatsTheAnswerForTheSameColumn() {
            HeightCache<String> heights = new HeightCache<>(8);
            AtomicInteger asked = new AtomicInteger();

            int first = heights.at("surface", 3, -4, () -> 70 + asked.getAndIncrement());
            int second = heights.at("surface", 3, -4, () -> 70 + asked.getAndIncrement());

            assertEquals(70, first);
            assertEquals(70, second);
            assertEquals(1, asked.get());
        }

        @Test
        void atAsksAgainForAnotherKindOrColumn() {
            HeightCache<String> heights = new HeightCache<>(8);

            heights.at("surface", 3, -4, () -> 70);

            assertEquals(60, heights.at("floor", 3, -4, () -> 60));
            assertEquals(61, heights.at("surface", -4, 3, () -> 61));
            assertEquals(62, heights.at("surface", 3, 4, () -> 62));
        }

        @Test
        void atForgetsEverythingOnReachingTheLimit() {
            HeightCache<String> heights = new HeightCache<>(2);
            heights.at("surface", 0, 0, () -> 1);
            heights.at("surface", 1, 0, () -> 2);

            heights.at("surface", 2, 0, () -> 3);

            assertEquals(9, heights.at("surface", 0, 0, () -> 9));
            assertEquals(3, heights.at("surface", 2, 0, () -> 9));
        }
    }
}
