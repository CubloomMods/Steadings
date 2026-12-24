package com.steadings.features.event;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LandmarkEventTest {
    @Test
    void onlyLastingChangesMustBeSavedFirst() {
        assertTrue(LandmarkEvent.Kind.DIED.durable());
        assertTrue(LandmarkEvent.Kind.DESTROYED.durable());
        assertFalse(LandmarkEvent.Kind.ATTACKED.durable());
    }
}
