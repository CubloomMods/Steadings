package com.steadings.features.anchor.domain.states;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RealSpotStateTest {
    private static final AnchorSettingsEntity SWALLOWS =
            AnchorSettingsParser.saved("{\"quicksand\":true}", problem -> {});
    private static final AnchorSettingsEntity GLOWS =
            AnchorSettingsParser.saved("{\"light\":12}", problem -> {});
    private static final AnchorSettingsEntity DARK =
            AnchorSettingsParser.saved("{\"light\":0}", problem -> {});

    private final RealSpotState spots = new RealSpotState();

    @Nested
    @DisplayName("Method at() behaves correctly")
    class AtMethod {
        @Test
        void atFindsASpotOnlyInItsOwnDimension() {
            assertTrue(spots.none());

            spots.set("overworld", Map.of(7L, SWALLOWS));

            assertFalse(spots.none());
            assertEquals(SWALLOWS, spots.at("overworld", 7L));
            assertNull(spots.at("overworld", 8L));
            assertNull(spots.at("nether", 7L));
            assertEquals(Map.of(), spots.in("nether"));
        }
    }

    @Nested
    @DisplayName("Method set() behaves correctly")
    class SetMethod {
        @Test
        void setReportsOnlyThePositionsThatDiffer() {
            assertEquals(Set.of(), spots.set("overworld", Map.of()));
            assertEquals(Set.of(7L, 8L), spots.set("overworld", Map.of(7L, SWALLOWS, 8L, GLOWS)));

            assertEquals(Set.of(), spots.set("overworld", Map.of(7L, SWALLOWS, 8L, GLOWS)));
            assertEquals(
                    Set.of(8L, 9L),
                    spots.set("overworld", Map.of(7L, SWALLOWS, 8L, DARK, 9L, GLOWS)));
            assertEquals(Set.of(7L, 8L, 9L), spots.set("overworld", Map.of()));
            assertTrue(spots.none());
        }
    }

    @Nested
    @DisplayName("Method replace() behaves correctly")
    class ReplaceMethod {
        @Test
        void replaceKeepsTheRestWhenOnePartChanges() {
            spots.set("overworld", Map.of(7L, SWALLOWS, 8L, GLOWS, 100L, GLOWS));

            assertEquals(
                    Set.of(7L, 8L, 9L),
                    spots.replace("overworld", pos -> pos < 100, Map.of(9L, DARK)));

            assertEquals(Map.of(9L, DARK, 100L, GLOWS), spots.in("overworld"));
        }

        @Test
        void replaceClearsOnlyThatPartForAnEmptyOne() {
            spots.set("overworld", Map.of(7L, SWALLOWS));

            assertEquals(Set.of(), spots.replace("overworld", pos -> pos >= 100, Map.of()));
            assertEquals(Set.of(), spots.replace("nether", pos -> true, Map.of()));
            assertEquals(Set.of(7L), spots.replace("overworld", pos -> pos < 100, Map.of()));
            assertTrue(spots.none());
        }
    }
}
