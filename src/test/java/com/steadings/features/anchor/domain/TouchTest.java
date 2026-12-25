package com.steadings.features.anchor.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.steadings.core.constants.Enums.Side;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TouchTest {
    private static final Touch.Box BLOCK = new Touch.Box(0, 0, 0, 1, 1, 1);

    /** A thing 0.6 wide and 1.8 tall with its feet's middle at x, y, z, as a player is. */
    private static Set<Side> at(double x, double y, double z) {
        return Touch.sides(new Touch.Box(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3), BLOCK);
    }

    @Nested
    @DisplayName("Method sides() behaves correctly")
    class SidesMethod {
        @ParameterizedTest
        @CsvSource({
            "0.5,1,0.5,TOP",
            "0.5,-1.8,0.5,BOTTOM",
            "0.5,0,-0.3,NORTH",
            "0.5,0,1.3,SOUTH",
            "-0.3,0,0.5,WEST",
            "1.3,0,0.5,EAST",
            "1.305,0,0.5,EAST",
            "1.25,1,0.5,TOP"
        })
        void sidesIncludesAFaceTouchedFromInFront(double x, double y, double z, Side side) {
            assertEquals(EnumSet.of(side), at(x, y, z));
        }

        @ParameterizedTest
        @CsvSource({"1.32,0,0.5", "0.5,1.02,0.5", "1.3,1,0.5", "1.3,0,1.3", "3,0,3"})
        void sidesIsEmptyFromAwayOrAlongAnEdge(double x, double y, double z) {
            assertEquals(Set.of(), at(x, y, z));
        }

        @Test
        void sidesIncludesEveryFaceForWhatIsInside() {
            assertEquals(EnumSet.allOf(Side.class), at(0.5, 0.2, 0.5));
        }
    }

    @Nested
    @DisplayName("Method turned() behaves correctly")
    class TurnedMethod {
        @ParameterizedTest
        @CsvSource({
            "NORTH,1,EAST",
            "EAST,1,SOUTH",
            "WEST,1,NORTH",
            "NORTH,2,SOUTH",
            "NORTH,3,WEST",
            "TOP,1,TOP",
            "BOTTOM,3,BOTTOM",
            "SOUTH,0,SOUTH"
        })
        void turnedMovesTheWallsAndKeepsTopAndBottom(Side side, int quarters, Side turned) {
            assertEquals(turned, side.turned(quarters));
        }
    }
}
