package com.steadings.features.event;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.LandmarkEventKind;
import org.junit.jupiter.api.Test;

class LandmarkEventTest {
    @Test
    void onlyLastingChangesMustBeSavedFirst() {
        assertTrue(LandmarkEventKind.DIED.durable());
        assertTrue(LandmarkEventKind.DESTROYED.durable());
        assertFalse(LandmarkEventKind.ATTACKED.durable());
    }
}
