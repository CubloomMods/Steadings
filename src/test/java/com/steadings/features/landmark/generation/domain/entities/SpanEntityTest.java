package com.steadings.features.landmark.generation.domain.entities;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SpanEntityTest {
    @Nested
    @DisplayName("Method meets() behaves correctly")
    class MeetsMethod {
        @Test
        void meetsIsTrueForASharedHeightEitherWayRound() {
            SpanEntity span = new SpanEntity(60, 70);

            assertTrue(span.meets(new SpanEntity(70, 80)));
            assertTrue(span.meets(new SpanEntity(50, 60)));
            assertTrue(new SpanEntity(62, 64).meets(span));
        }

        @Test
        void meetsIsFalseForOneAboveTheOther() {
            SpanEntity span = new SpanEntity(60, 70);

            assertFalse(span.meets(new SpanEntity(71, 80)));
            assertFalse(new SpanEntity(-40, -30).meets(span));
        }
    }
}
