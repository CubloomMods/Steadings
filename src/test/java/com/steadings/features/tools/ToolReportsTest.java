package com.steadings.features.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.GenerationRefusal;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.landmark.domain.Positions;
import com.steadings.features.reaction.domain.Reactions;
import com.steadings.features.resident.domain.Resident;
import com.steadings.features.resident.domain.ResidentPolicy;
import com.steadings.features.resident.domain.ResidentSlot;
import com.steadings.shared.Point;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ToolReportsTest {
    private static LandmarkRecord at(int x, int z) {
        return new LandmarkRecord(
                "s:a",
                Point.chunkKey(x >> 4, z >> 4),
                new Point(x, 64, z),
                Optional.empty(),
                false,
                List.of(),
                Reactions.NONE);
    }

    private static ResidentSlot slot() {
        return new ResidentSlot(
                "cook",
                new Point(0, 64, 0),
                0,
                new Resident(
                        "minecraft:villager",
                        Optional.empty(),
                        Optional.of(10),
                        new ResidentPolicy(CombatMode.NATIVE, Optional.empty(), Set.of(), true)));
    }

    @Nested
    @DisplayName("Method unturned() behaves correctly")
    class UnturnedMethod {
        @Test
        void unturnedCountsTurnsPastAFullCircleAndBackwards() {
            var turned = new Point(-3, 5, 2);

            assertEquals(new Point(2, 5, 3), ToolReports.unturned(turned, 5));
            assertEquals(new Point(2, 5, 3), ToolReports.unturned(turned, -3));
        }

        @Test
        void unturnedUndoesEveryQuarterTurnMinecraftMakes() {
            // Minecraft turns (x, z) to (-z, x), (-x, -z) and (z, -x).
            var turned =
                    List.of(
                            new Point(2, 5, 3),
                            new Point(-3, 5, 2),
                            new Point(-2, 5, -3),
                            new Point(3, 5, -2));

            for (int turns = 0; turns < turned.size(); turns++) {
                assertEquals(
                        new Point(2, 5, 3),
                        ToolReports.unturned(turned.get(turns), turns),
                        "turns " + turns);
            }
        }
    }

    @Nested
    @DisplayName("Method at() behaves correctly")
    class AtMethod {
        @Test
        void atWritesAVariantsPositionsSortedByName() {
            var positions =
                    new Positions(
                            Map.of(
                                    "keeper", List.of(new Point(1, 2, 3)),
                                    "guard", List.of(new Point(4, 5, 6), new Point(7, 8, 9))),
                            Map.of("box", List.of(new Point(0, 0, 0))),
                            Optional.of(new Point(2, 2, 2)));

            assertEquals(
                    "\"at\": {\"residents\": {\"guard\": [[4, 5, 6], [7, 8, 9]], \"keeper\": [[1, 2, 3]]},"
                            + " \"loot\": {\"box\": [[0, 0, 0]]}, \"anchor\": [2, 2, 2]}",
                    ToolReports.at(positions));
        }

        @Test
        void atLeavesOutWhatTheBuildingHasNone() {
            assertEquals("\"at\": {}", ToolReports.at(Positions.NONE));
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
                    ToolReports.summary(1, problems));
        }

        @Test
        void summarySaysZeroSkippedWithoutProblems() {
            assertEquals(
                    "3 landmark(s) can load, 0 skipped, 0 message(s)",
                    ToolReports.summary(3, List.of()));
        }
    }

    @Nested
    @DisplayName("Method failed() behaves correctly")
    class FailedMethod {
        @Test
        void failedIsTrueForASkippedOrSwitchedOffLandmarkOrAnUnreadableFolder() {
            assertTrue(ToolReports.failed(List.of("landmarks/a.json: landmark skipped"), 0));
            assertTrue(ToolReports.failed(List.of(), 1));
            assertTrue(ToolReports.failed(List.of("could not use the config folder x"), 0));
            assertTrue(ToolReports.failed(List.of("could not read the loot tables in x"), 0));
        }

        @Test
        void failedIsFalseForWarningsOnly() {
            assertFalse(
                    ToolReports.failed(
                            List.of("landmarks/c.json: unknown field \"z\" is ignored"), 0));
        }
    }

    @Nested
    @DisplayName("Method closest() behaves correctly")
    class ClosestMethod {
        @Test
        void closestPicksTheLandmarkNearestOverTheGround() {
            LandmarkRecord near = at(10, 0);

            assertEquals(Optional.of(near), ToolReports.closest(List.of(at(100, 100), near), 0, 0));
        }

        @Test
        void closestCountsADestroyedLandmark() {
            LandmarkRecord destroyed =
                    new LandmarkRecord(
                            "s:a",
                            0,
                            new Point(1, 64, 1),
                            Optional.empty(),
                            true,
                            List.of(),
                            Reactions.NONE);

            assertEquals(
                    Optional.of(destroyed),
                    ToolReports.closest(List.of(at(100, 100), destroyed), 0, 0));
        }

        @Test
        void closestOfNoLandmarksIsEmpty() {
            assertEquals(Optional.empty(), ToolReports.closest(List.of(), 0, 0));
        }
    }

    @Nested
    @DisplayName("Method state() behaves correctly")
    class StateMethod {
        @Test
        void stateOfANewSlotIsWaitingToSpawn() {
            assertTrue(ToolReports.state(slot(), 100).startsWith("waiting to spawn"));
        }

        @Test
        void stateAtTheMomentARespawnIsDueIsWaitingToSpawn() {
            ResidentSlot slot = slot();
            UUID resident = UUID.randomUUID();
            slot.spawned(resident);
            slot.died(resident, 100, true);

            assertTrue(ToolReports.state(slot, 300).startsWith("waiting to spawn"));
        }

        @Test
        void stateOfAnOccupiedSlotIsAlive() {
            ResidentSlot slot = slot();
            slot.spawned(UUID.randomUUID());

            assertEquals("resident alive", ToolReports.state(slot, 100));
        }

        @Test
        void stateAfterADeathGivesTheSecondsLeftRoundedUp() {
            ResidentSlot slot = slot();
            UUID resident = UUID.randomUUID();
            slot.spawned(resident);
            slot.died(resident, 100, true);

            assertEquals("respawns in 10 s", ToolReports.state(slot, 101));
        }

        @Test
        void stateAfterADeathWithoutRespawnIsEmpty() {
            ResidentSlot slot = slot();
            UUID resident = UUID.randomUUID();
            slot.spawned(resident);
            slot.died(resident, 100, false);

            assertEquals("empty for good", ToolReports.state(slot, 101));
        }

        @Test
        void stateOfADepartedSlotSaysItLeft() {
            ResidentSlot slot = slot();
            slot.depart();

            assertEquals("left for good", ToolReports.state(slot, 100));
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
                            assertTrue(ToolReports.explain(reason).contains("\"" + field + "\"")));
        }
    }

    @Nested
    @DisplayName("Method template() behaves correctly")
    class TemplateMethod {
        @Test
        void templateNamesTheTemplate() {
            assertEquals(
                    "Template: minecraft:igloo/top",
                    ToolReports.template(Optional.of("minecraft:igloo/top")));
        }

        @Test
        void templateSaysUnknownWithoutOne() {
            assertEquals("Template: unknown", ToolReports.template(Optional.empty()));
        }
    }

    @Nested
    @DisplayName("Method capped() behaves correctly")
    class CappedMethod {
        @Test
        void cappedKeepsAShortListAsItIs() {
            assertEquals(List.of("a", "b"), ToolReports.capped(List.of("a", "b"), 2));
        }

        @Test
        void cappedCountsWhatItLeavesOut() {
            assertEquals(
                    List.of("a", "... and 2 more"), ToolReports.capped(List.of("a", "b", "c"), 1));
        }
    }
}
