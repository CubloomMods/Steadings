package com.steadings.instance;

import com.steadings.anchor.AnchorSettings;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RealAnchorTest {
    private final RealAnchor anchor = new RealAnchor(AnchorSettings.NONE, "minecraft:sand", Optional.of(new UUID(1, 2)),
            Optional.of(new Point(0, 64, 0)));

    private void missFor(int ticks) {
        for (int tick = 0; tick < ticks; tick++) assertFalse(anchor.missed(true));
    }

    @Test
    void aFallingEntityIsGivenUpOnlyAfterEnoughTicksInARow() {
        missFor(RealAnchor.TICKS_TO_GIVE_UP - 1);

        assertTrue(anchor.missed(true));
    }

    @Test
    void theCountStartsOverWhenItsPlaceCannotBeReadOrItIsSeen() {
        missFor(RealAnchor.TICKS_TO_GIVE_UP - 1);
        assertFalse(anchor.missed(false));
        missFor(RealAnchor.TICKS_TO_GIVE_UP - 1);

        anchor.seenAt(new Point(16, 60, 0));

        missFor(RealAnchor.TICKS_TO_GIVE_UP - 1);
    }
}
