package com.steadings.features.event;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LandmarkEventTest {

    @Nested
    @DisplayName("Method durable() behaves correctly")
    class DurableMethod {
        @Test
        void durableIsTrueOnlyForLastingChanges() {
            assertTrue(LandmarkEventKind.DIED.durable());
            assertTrue(LandmarkEventKind.DESTROYED.durable());
            assertFalse(LandmarkEventKind.ATTACKED.durable());
        }
    }
}
