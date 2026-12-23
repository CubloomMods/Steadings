package com.steadings.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LandmarkEventTest {
    @Test
    void onlyLastingChangesMustBeSavedFirst() {
        assertTrue(LandmarkEvent.Kind.DIED.durable());
        assertTrue(LandmarkEvent.Kind.DESTROYED.durable());
        assertFalse(LandmarkEvent.Kind.ATTACKED.durable());
    }
}
