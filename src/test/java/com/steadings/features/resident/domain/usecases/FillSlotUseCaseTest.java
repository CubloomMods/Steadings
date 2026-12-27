package com.steadings.features.resident.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentPolicyEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.resident.domain.gateways.SlotGateway;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FillSlotUseCaseTest {
    private final Stage stage = new Stage();

    private static ResidentSlotEntity slot(Optional<Integer> respawnSeconds) {
        ResidentEntity resident =
                new ResidentEntity(
                        "minecraft:cow",
                        Optional.empty(),
                        respawnSeconds,
                        ResidentPolicyEntity.NATIVE);
        return new ResidentSlotEntity("guard", new PointEntity(1, 2, 3), 0, resident);
    }

    private FillSlotResult execute(ResidentSlotEntity slot, boolean destroyed, long now) {
        return new FillSlotUseCase().execute(new FillSlotParams(slot, destroyed, now, stage));
    }

    private static final class Stage implements SlotGateway {
        private final List<String> done = new ArrayList<>();
        private boolean loaded = true;
        private boolean entities = true;
        private Optional<UUID> resident = Optional.of(new UUID(1, 2));

        @Override
        public boolean positionLoaded() {
            return loaded;
        }

        @Override
        public boolean entitiesLoaded() {
            return entities;
        }

        @Override
        public Optional<UUID> spawn() {
            done.add("spawn");
            return resident;
        }

        @Override
        public void settle() {
            done.add("settle");
        }

        @Override
        public void changed() {
            done.add("changed");
        }
    }

    @Nested
    @DisplayName("Method execute() behaves correctly")
    class ExecuteMethod {
        @Test
        void executeSpawnsAndSettlesTheResidentOfADueSlot() {
            ResidentSlotEntity slot = slot(Optional.empty());

            assertEquals(new FillSlotResult(Optional.empty(), false), execute(slot, false, 100));

            assertEquals(stage.resident, slot.occupant());
            assertEquals(List.of("spawn", "settle", "changed"), stage.done);
        }

        @Test
        void executeLeavesADestroyedLandmarkOrUnloadedPositionAlone() {
            execute(slot(Optional.empty()), true, 100);
            stage.loaded = false;
            execute(slot(Optional.empty()), false, 100);

            assertEquals(List.of(), stage.done);
        }

        @Test
        void executeLooksAgainLaterWhileTheEntitiesAreLoading() {
            stage.entities = false;

            assertEquals(
                    new FillSlotResult(Optional.of(120L), false),
                    execute(slot(Optional.empty()), false, 100));
            assertEquals(List.of(), stage.done);
        }

        @Test
        void executeGivesUpOnARefusedSpawnWithoutARespawnTime() {
            stage.resident = Optional.empty();

            assertEquals(
                    new FillSlotResult(Optional.empty(), true),
                    execute(slot(Optional.empty()), false, 100));
        }

        @Test
        void executeTriesARefusedSpawnAgainAfterTheRespawnTime() {
            stage.resident = Optional.empty();

            assertEquals(
                    new FillSlotResult(Optional.of(300L), false),
                    execute(slot(Optional.of(10)), false, 100));
        }
    }
}
