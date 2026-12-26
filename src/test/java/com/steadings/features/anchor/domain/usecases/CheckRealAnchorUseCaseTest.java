package com.steadings.features.anchor.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.anchor.domain.gateways.AnchorSpotGateway;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CheckRealAnchorUseCaseTest {
    private final Spot spot = new Spot();
    private final RealAnchorEntity anchor =
            new RealAnchorEntity(
                    AnchorSettingsEntity.NONE,
                    "minecraft:stone",
                    Optional.empty(),
                    Optional.empty());

    private void execute() {
        new CheckRealAnchorUseCase().execute(new CheckRealAnchorParams(anchor, spot));
    }

    private static final class Spot implements AnchorSpotGateway {
        private final List<String> done = new ArrayList<>();
        private String block = "minecraft:stone";
        private boolean piston;
        private boolean refusesBlocks;

        @Override
        public String block() {
            return block;
        }

        @Override
        public boolean place(String state) {
            done.add("place");
            if (refusesBlocks) return false;
            block = state;
            return true;
        }

        @Override
        public boolean movingPiston() {
            return piston;
        }

        @Override
        public void touch() {
            done.add("touch");
        }

        @Override
        public void changed() {
            done.add("changed");
        }

        @Override
        public void lost() {
            done.add("lost");
        }
    }

    @Nested
    @DisplayName("Method execute() behaves correctly")
    class ExecuteMethod {
        @Test
        void executeLetsAStandingAnchorTouch() {
            execute();

            assertEquals(List.of("touch"), spot.done);
        }

        @Test
        void executeReportsAnAnchorReplacedBySomethingElseAsLost() {
            spot.block = "minecraft:air";

            execute();

            assertEquals(List.of("lost"), spot.done);
        }

        @Test
        void executeWaitsWhileAPistonMovesThroughTheSpot() {
            spot.block = "minecraft:air";
            spot.piston = true;

            execute();

            assertEquals(List.of(), spot.done);
        }

        @Test
        void executeRestoresTheBlockOnceWhenGenerationOverwroteIt() {
            spot.block = "minecraft:copper_ore";
            anchor.toPlace("minecraft:stone");

            execute();
            execute();

            assertEquals(List.of("place", "changed", "touch", "touch"), spot.done);
        }

        @Test
        void executeTriesAgainInsteadOfReportingLostWhenTheBlockCannotBePlaced() {
            spot.block = "minecraft:copper_ore";
            spot.refusesBlocks = true;
            anchor.toPlace("minecraft:stone");

            execute();
            execute();

            assertEquals(List.of("place", "place"), spot.done);
            assertEquals(Optional.of("minecraft:stone"), anchor.unplaced());
        }
    }
}
