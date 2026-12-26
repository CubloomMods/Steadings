package com.steadings.features.anchor.domain.entities;

import static com.steadings.core.constants.Constants.Instance.TICKS_TO_GIVE_UP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RealAnchorEntityTest {
    private final RealAnchorEntity anchor =
            new RealAnchorEntity(
                    AnchorSettingsEntity.NONE,
                    "minecraft:sand",
                    Optional.of(new UUID(1, 2)),
                    Optional.of(new PointEntity(0, 64, 0)));

    private void missFor(int ticks) {
        for (int tick = 0; tick < ticks; tick++) assertFalse(anchor.missed(true));
    }

    @Nested
    @DisplayName("Method askedByPosition() behaves correctly")
    class AskedByPositionMethod {
        @Test
        void askedByPositionIsFalseWhileInTheAir() {
            AnchorSettingsEntity lit = AnchorSettingsParser.saved("{\"light\":15}", problem -> {});
            RealAnchorEntity standing =
                    new RealAnchorEntity(lit, "minecraft:sand", Optional.empty(), Optional.empty());
            assertEquals(Optional.of(lit), standing.askedByPosition());

            standing.fall(new UUID(1, 2), new PointEntity(0, 64, 0));
            assertEquals(Optional.empty(), standing.askedByPosition());

            standing.land();
            assertEquals(Optional.of(lit), standing.askedByPosition());
        }
    }

    @Nested
    @DisplayName("Method feller() behaves correctly")
    class FellerMethod {
        @Test
        void fellerIsKnownOnlyUntilTheAnchorComesDown() {
            anchor.setOffBy(Optional.of(new UUID(3, 4)));
            assertEquals(Optional.of(new UUID(3, 4)), anchor.feller());

            anchor.land();
            assertEquals(Optional.empty(), anchor.feller());

            anchor.setOffBy(Optional.of(new UUID(3, 4)));
            anchor.fall(new UUID(5, 6), new PointEntity(0, 64, 0));
            assertEquals(Optional.empty(), anchor.feller());
        }
    }

    @Nested
    @DisplayName("Method missed() behaves correctly")
    class MissedMethod {
        @Test
        void missedGivesUpOnlyAfterEnoughTicksInARow() {
            missFor(TICKS_TO_GIVE_UP - 1);

            assertTrue(anchor.missed(true));
        }

        @Test
        void missedStartsOverWhenThePlaceIsUnreadableOrItIsSeen() {
            missFor(TICKS_TO_GIVE_UP - 1);
            assertFalse(anchor.missed(false));
            missFor(TICKS_TO_GIVE_UP - 1);

            anchor.seenAt(new PointEntity(16, 60, 0));

            missFor(TICKS_TO_GIVE_UP - 1);
        }
    }

    @Nested
    @DisplayName("Method placed() behaves correctly")
    class PlacedMethod {
        @Test
        void placedEndsTheOneCheckThatWorldGenerationLeftOpen() {
            RealAnchorEntity anchor =
                    new RealAnchorEntity(
                            AnchorSettingsEntity.NONE,
                            "minecraft:stone",
                            Optional.empty(),
                            Optional.empty());
            assertEquals(Optional.empty(), anchor.unplaced());

            anchor.toPlace("minecraft:stone");
            assertEquals(Optional.of("minecraft:stone"), anchor.unplaced());

            anchor.placed();
            assertEquals(Optional.empty(), anchor.unplaced());
        }
    }
}
