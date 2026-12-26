package com.steadings.features.generation.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SpanTest {
    @Nested
    @DisplayName("Method meets() behaves correctly")
    class MeetsMethod {
        @Test
        void meetsIsTrueForASharedHeightEitherWayRound() {
            Span span = new Span(60, 70);

            assertTrue(span.meets(new Span(70, 80)));
            assertTrue(span.meets(new Span(50, 60)));
            assertTrue(new Span(62, 64).meets(span));
        }

        @Test
        void meetsIsFalseForOneAboveTheOther() {
            Span span = new Span(60, 70);

            assertFalse(span.meets(new Span(71, 80)));
            assertFalse(new Span(-40, -30).meets(span));
        }
    }
}
