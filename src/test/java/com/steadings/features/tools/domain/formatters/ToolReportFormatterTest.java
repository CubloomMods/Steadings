package com.steadings.features.tools.domain.formatters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.GenerationRefusal;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.resident.domain.entities.MannerEntity;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentPolicyEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ToolReportFormatterTest {
    private static LandmarkRecordEntity at(int x, int z) {
        return new LandmarkRecordEntity(
                "s:a",
                PointEntity.chunkKey(x >> 4, z >> 4),
                new PointEntity(x, 64, z),
                Optional.empty(),
                false,
                List.of(),
                ReactionsEntity.NONE);
    }

    private static ResidentSlotEntity slot() {
        return new ResidentSlotEntity(
                "cook",
                new PointEntity(0, 64, 0),
                0,
                new ResidentEntity(
                        "minecraft:villager",
                        Optional.empty(),
                        Optional.of(10),
                        new ResidentPolicyEntity(
                                CombatMode.NATIVE,
                                Optional.empty(),
                                Set.of(),
                                true,
                                MannerEntity.USUAL)));
    }

    @Nested
    @DisplayName("Method unturned() behaves correctly")
    class UnturnedMethod {
        @Test
        void unturnedCountsTurnsPastAFullCircleAndBackwards() {
            var turned = new PointEntity(-3, 5, 2);

            assertEquals(new PointEntity(2, 5, 3), ToolReportFormatter.unturned(turned, 5));
            assertEquals(new PointEntity(2, 5, 3), ToolReportFormatter.unturned(turned, -3));
        }

        @Test
        void unturnedUndoesEveryQuarterTurnMinecraftMakes() {
            // Minecraft turns (x, z) to (-z, x), (-x, -z) and (z, -x).
            var turned =
                    List.of(
                            new PointEntity(2, 5, 3),
                            new PointEntity(-3, 5, 2),
                            new PointEntity(-2, 5, -3),
                            new PointEntity(3, 5, -2));

            for (int turns = 0; turns < turned.size(); turns++) {
                assertEquals(
                        new PointEntity(2, 5, 3),
                        ToolReportFormatter.unturned(turned.get(turns), turns),
                        "turns " + turns);
            }
        }
    }

    @Nested
    @DisplayName("Method summary() behaves correctly")
    class SummaryMethod {
        @Test
        void summaryCountsEachSkippedFileOnce() {
            List<String> problems =
                    List.of(
                            "landmarks/a.json: there is no table 'x', landmark skipped",
                            "landmarks/a.json: there is no table 'y', landmark skipped",
                            "landmarks/b.json: cannot read template 't', landmark skipped (gone)",
                            "landmarks/c.json: unknown field \"z\" is ignored");

            assertEquals(
                    "1 landmark(s) can load, 2 skipped, 4 message(s)",
                    ToolReportFormatter.summary(1, problems));
        }

        @Test
        void summarySaysZeroSkippedWithoutProblems() {
            assertEquals(
                    "3 landmark(s) can load, 0 skipped, 0 message(s)",
                    ToolReportFormatter.summary(3, List.of()));
        }
    }

    @Nested
    @DisplayName("Method failed() behaves correctly")
    class FailedMethod {
        @Test
        void failedIsTrueForASkippedOrSwitchedOffLandmarkOrAnUnreadableFolder() {
            assertTrue(
                    ToolReportFormatter.failed(List.of("landmarks/a.json: landmark skipped"), 0));
            assertTrue(ToolReportFormatter.failed(List.of(), 1));
            assertTrue(ToolReportFormatter.failed(List.of("could not use the config folder x"), 0));
            assertTrue(
                    ToolReportFormatter.failed(List.of("could not read the loot tables in x"), 0));
        }

        @Test
        void failedIsFalseForWarningsOnly() {
            assertFalse(
                    ToolReportFormatter.failed(
                            List.of("landmarks/c.json: unknown field \"z\" is ignored"), 0));
        }
    }

    @Nested
    @DisplayName("Method closest() behaves correctly")
    class ClosestMethod {
        @Test
        void closestPicksTheLandmarkNearestOverTheGround() {
            LandmarkRecordEntity near = at(10, 0);

            assertEquals(
                    Optional.of(near),
                    ToolReportFormatter.closest(List.of(at(100, 100), near), 0, 0));
        }

        @Test
        void closestCountsADestroyedLandmark() {
            LandmarkRecordEntity destroyed =
                    new LandmarkRecordEntity(
                            "s:a",
                            0,
                            new PointEntity(1, 64, 1),
                            Optional.empty(),
                            true,
                            List.of(),
                            ReactionsEntity.NONE);

            assertEquals(
                    Optional.of(destroyed),
                    ToolReportFormatter.closest(List.of(at(100, 100), destroyed), 0, 0));
        }

        @Test
        void closestOfNoLandmarksIsEmpty() {
            assertEquals(Optional.empty(), ToolReportFormatter.closest(List.of(), 0, 0));
        }
    }

    @Nested
    @DisplayName("Method state() behaves correctly")
    class StateMethod {
        @Test
        void stateOfANewSlotIsWaitingToSpawn() {
            assertTrue(ToolReportFormatter.state(slot(), 100).startsWith("waiting to spawn"));
        }

        @Test
        void stateAtTheMomentARespawnIsDueIsWaitingToSpawn() {
            ResidentSlotEntity slot = slot();
            UUID resident = UUID.randomUUID();
            slot.spawned(resident);
            slot.died(resident, 100, true);

            assertTrue(ToolReportFormatter.state(slot, 300).startsWith("waiting to spawn"));
        }

        @Test
        void stateOfAnOccupiedSlotIsAlive() {
            ResidentSlotEntity slot = slot();
            slot.spawned(UUID.randomUUID());

            assertEquals("resident alive", ToolReportFormatter.state(slot, 100));
        }

        @Test
        void stateAfterADeathGivesTheSecondsLeftRoundedUp() {
            ResidentSlotEntity slot = slot();
            UUID resident = UUID.randomUUID();
            slot.spawned(resident);
            slot.died(resident, 100, true);

            assertEquals("respawns in 10 s", ToolReportFormatter.state(slot, 101));
        }

        @Test
        void stateAfterADeathWithoutRespawnIsEmpty() {
            ResidentSlotEntity slot = slot();
            UUID resident = UUID.randomUUID();
            slot.spawned(resident);
            slot.died(resident, 100, false);

            assertEquals("empty for good", ToolReportFormatter.state(slot, 101));
        }

        @Test
        void stateOfADepartedSlotSaysItLeft() {
            ResidentSlotEntity slot = slot();
            slot.depart();

            assertEquals("left for good", ToolReportFormatter.state(slot, 100));
        }
    }

    @Nested
    @DisplayName("Method explain() behaves correctly")
    class ExplainMethod {
        @Test
        void explainNamesTheFieldToChange() {
            Map.of(
                            GenerationRefusal.HEIGHT, "yOffset",
                            GenerationRefusal.BIOME, "biomes",
                            GenerationRefusal.TERRAIN, "maxHeightDifference",
                            GenerationRefusal.WATER, "allowWater",
                            GenerationRefusal.CROWDED, "minDistance")
                    .forEach((reason, field) ->
                            assertTrue(
                                    ToolReportFormatter.explain(reason)
                                            .contains("\"" + field + "\"")));
        }
    }

    @Nested
    @DisplayName("Method template() behaves correctly")
    class TemplateMethod {
        @Test
        void templateNamesTheTemplate() {
            assertEquals(
                    "Template: minecraft:igloo/top",
                    ToolReportFormatter.template(Optional.of("minecraft:igloo/top")));
        }

        @Test
        void templateSaysUnknownWithoutOne() {
            assertEquals("Template: unknown", ToolReportFormatter.template(Optional.empty()));
        }
    }

    @Nested
    @DisplayName("Method capped() behaves correctly")
    class CappedMethod {
        @Test
        void cappedKeepsAShortListAsItIs() {
            assertEquals(List.of("a", "b"), ToolReportFormatter.capped(List.of("a", "b"), 2));
        }

        @Test
        void cappedCountsWhatItLeavesOut() {
            assertEquals(
                    List.of("a", "... and 2 more"),
                    ToolReportFormatter.capped(List.of("a", "b", "c"), 1));
        }
    }
}
