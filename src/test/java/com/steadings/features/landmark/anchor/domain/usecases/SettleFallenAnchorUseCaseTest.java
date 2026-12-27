package com.steadings.features.landmark.anchor.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.domain.states.LandmarkIndexState;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SettleFallenAnchorUseCaseTest {
    private static final PointEntity START = new PointEntity(1, 70, 1);
    private static final PointEntity LANDING = new PointEntity(1, 60, 1);

    private final LandmarkIndexState index = new LandmarkIndexState();
    private final LandmarkRecordEntity record =
            new LandmarkRecordEntity(
                    "s:sand",
                    PointEntity.chunkKey(0, 0),
                    START,
                    Optional.of(START),
                    false,
                    List.of(),
                    ReactionsEntity.NONE);

    private boolean execute(String found) {
        record.anchoredBy(
                new RealAnchorEntity(
                        AnchorSettingsEntity.NONE,
                        "minecraft:sand",
                        Optional.empty(),
                        Optional.empty()));
        index.register(record);
        index.fall(record, new UUID(1, 2), START);
        return new SettleFallenAnchorUseCase()
                .execute(new SettleFallenAnchorParams(index, record, found, LANDING));
    }

    @Nested
    @DisplayName("Method execute() behaves correctly")
    class ExecuteMethod {
        @Test
        void executeMovesTheAnchorToWhereItLanded() {
            assertTrue(execute("minecraft:sand"));

            assertEquals(Optional.of(LANDING), record.anchor());
            assertEquals(Optional.empty(), record.real().orElseThrow().falling());
        }

        @Test
        void executeSaysAnAnchorThatBrokeIsLost() {
            assertFalse(execute("minecraft:air"));

            assertEquals(Optional.of(START), record.anchor());
        }
    }
}
