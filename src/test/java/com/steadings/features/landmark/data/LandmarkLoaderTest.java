package com.steadings.features.landmark.data;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.anchor.data.AnchorSettingsWriter;
import com.steadings.features.landmark.domain.LandmarkSnapshot;
import com.steadings.features.landmark.domain.TemplateCheck;
import com.steadings.shared.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LandmarkLoaderTest {
    @TempDir Path directory;

    private final LandmarkParser parser = new LandmarkParser(snbt -> Set.of());

    /** A template whose first byte is 'x' is broken; every other one is fine and has no markers. */
    private LandmarkSnapshot load() {
        return new LandmarkLoader(
                        directory,
                        parser,
                        bytes ->
                                bytes.length > 0 && bytes[0] == 'x'
                                        ? TemplateCheck.unusable("broken")
                                        : TemplateCheck.usable(Set.of(), Map.of()),
                        "minecraft:villages"::equals,
                        (anchor, warnings) -> {
                            if (anchor.block().filter("mod:gone"::equals).isEmpty()) return anchor;
                            warnings.accept("no such block");
                            return anchor.withoutBlock();
                        })
                .load();
    }

    private void write(String file, String content) throws IOException {
        Path target = directory.resolve(file);
        Files.createDirectories(target.getParent());
        Files.writeString(target, content);
    }

    private static String landmark(String template) {
        return "{\"template\": \"" + template + "\", \"biomes\": [\"minecraft:plains\"]}";
    }

    private static List<String> ids(LandmarkSnapshot snapshot) {
        return snapshot.landmarks().stream().map(loaded -> loaded.landmark().id()).toList();
    }

    private static String variants(String... templates) {
        String list =
                java.util.Arrays.stream(templates)
                        .map(template -> "{\"template\": \"" + template + "\"}")
                        .collect(java.util.stream.Collectors.joining(","));
        return "{\"variants\": [" + list + "], \"biomes\": [\"minecraft:plains\"]}";
    }

    private static String looting(String table) {
        return "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], \"loot\": {\"supplies\":"
                + " {\"table\": \""
                + table
                + "\", \"at\": [[0, 0, 0]]}}}";
    }

    /** Every template has a chest, a barrel and a pot in a row. */
    private LandmarkSnapshot loadBlocks() {
        return new LandmarkLoader(
                        directory,
                        parser,
                        bytes ->
                                TemplateCheck.usable(Set.of())
                                        .holding(
                                                Map.of(
                                                        new Point(0, 0, 0), "minecraft:chest",
                                                        new Point(1, 0, 0), "minecraft:barrel",
                                                        new Point(2, 0, 0),
                                                                "minecraft:decorated_pot")),
                        set -> false,
                        (anchor, warnings) -> anchor)
                .load();
    }

    @Nested
    @DisplayName("Method load() behaves correctly")
    class LoadMethod {
        @Test
        void loadKeepsALandmarkWithAnInstalledTemplateWithoutReadingAFile() throws IOException {
            write(
                    "landmarks/a.json",
                    "{\"template\": \"mod:house\", \"biomes\": [\"minecraft:plains\"], \"loot\":"
                            + " {\"box\": {\"table\": \"x:y\", \"at\": [[900, 0, 0]]}}}");

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("a"), ids(snapshot));
            assertEquals(Map.of(), snapshot.landmarks().get(0).templates());
            assertEquals(List.of(), snapshot.problems());
        }

        @Test
        void loadSkipsAnAnchorThatIsOutsideOrInAHoleAndReportsOneWithoutAPosition()
                throws IOException {
            write("templates/a.nbt", "ok");
            String start =
                    "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], \"anchor\": ";
            write("landmarks/a.json", start + "{\"at\": [500, 0, 0]}}");
            write("landmarks/b.json", start + "{\"at\": [1, 0, 0]}}");
            write("landmarks/c.json", start + "{\"hardness\": 3}}");
            write("landmarks/d.json", start + "{\"at\": [0, 0, 0]}}");

            LandmarkSnapshot snapshot =
                    new LandmarkLoader(
                                    directory,
                                    parser,
                                    bytes ->
                                            TemplateCheck.usable(Set.of())
                                                    .holding(
                                                            Map.of(
                                                                    new Point(0, 0, 0),
                                                                    "steadings:anchor")),
                                    set -> false,
                                    (anchor, warnings) -> anchor)
                            .load();

            assertEquals(List.of("c", "d"), ids(snapshot));
            assertTrue(snapshot.problems().stream().anyMatch(p -> p.contains("outside its size")));
            assertTrue(snapshot.problems().stream().anyMatch(p -> p.contains("no block where")));
            assertTrue(
                    snapshot.problems().stream()
                            .anyMatch(p ->
                                    p.startsWith("landmarks/c.json")
                                            && p.contains("cannot be destroyed")));
            assertTrue(
                    snapshot.problems().stream()
                            .anyMatch(p ->
                                    p.startsWith("landmarks/d.json")
                                            && p.contains("placed anchor")));
        }

        @Test
        void loadCreatesEmptyFoldersOnAFirstStartAndGeneratesNothing() {
            LandmarkSnapshot snapshot = load();

            assertTrue(Files.isDirectory(directory.resolve("landmarks")));
            assertTrue(Files.isDirectory(directory.resolve("templates")));
            assertEquals(List.of(), snapshot.landmarks());
            assertEquals(List.of(), snapshot.problems());
        }

        @Test
        void loadKeepsTheOthersWhenOneLandmarkIsBroken() throws IOException {
            write("templates/good.nbt", "ok");
            write("templates/broken.nbt", "x");
            write("landmarks/good.json", landmark("good.nbt"));
            write("landmarks/a_text.json", "not json");
            write("landmarks/b_list.json", "[]");
            write("landmarks/c_missing.json", landmark("absent.nbt"));
            write("landmarks/d_broken.json", landmark("broken.nbt"));
            write("landmarks/e_outside.json", landmark("../landmarks/good.nbt"));
            write("landmarks/f_folder.json", landmark("folder.nbt"));
            Files.createDirectories(directory.resolve("templates/folder.nbt"));
            Files.createDirectories(directory.resolve("landmarks/g_folder.json"));
            write("landmarks/notes.txt", "ignored");

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("good"), ids(snapshot));
            assertArrayEquals(
                    "ok".getBytes(StandardCharsets.UTF_8),
                    snapshot.landmarks().get(0).templates().get("good.nbt"));
            for (String file :
                    List.of(
                            "a_text",
                            "b_list",
                            "c_missing",
                            "d_broken",
                            "e_outside",
                            "f_folder",
                            "g_folder")) {
                assertTrue(
                        snapshot.problems().stream().anyMatch(problem -> problem.contains(file)),
                        file);
            }
        }

        @Test
        void loadLeavesOutADisabledLandmarkWithoutReadingItsTemplate() throws IOException {
            write(
                    "landmarks/off.json",
                    "{\"enabled\": false, \"template\": \"absent.nbt\", \"biomes\": [\"minecraft:plains\"]}");

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of(), snapshot.landmarks());
            assertEquals(List.of(), snapshot.problems());
        }

        @Test
        void loadReportsAResidentWithoutAPosition() throws IOException {
            write("templates/a.nbt", "ok");
            write(
                    "landmarks/a.json",
                    "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], \"residents\":"
                            + " {\"trainer\": {\"entity\": \"a:b\", \"at\": [[1, 1, 1]]},"
                            + " \"cook\": {\"entity\": \"a:b\"}}}");

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("a"), ids(snapshot));
            assertEquals(1, snapshot.problems().size());
            assertTrue(snapshot.problems().get(0).contains("'cook' has no position"));
        }

        @Test
        void loadSkipsALandmarkWithAPositionOutsideItsTemplate() throws IOException {
            write("templates/a.nbt", "ok");
            write(
                    "landmarks/a.json",
                    "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], \"residents\":"
                            + " {\"cook\": {\"entity\": \"a:b\", \"at\": [[1, 400, 1]]}}}");

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of(), ids(snapshot));
            assertTrue(snapshot.problems().get(0).contains("outside its size"));
        }

        @Test
        void loadAcceptsTheLastBlockAndRejectsOneBeyondOnEveryAxis() throws IOException {
            write("templates/a.nbt", "ok");
            for (var positioned :
                    Map.of("[2, 3, 4]", 1, "[3, 0, 0]", 0, "[0, 4, 0]", 0, "[0, 0, 5]", 0)
                            .entrySet()) {
                write(
                        "landmarks/a.json",
                        "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], \"residents\":"
                                + " {\"cook\": {\"entity\": \"a:b\", \"at\": ["
                                + positioned.getKey()
                                + "]}}}");

                LandmarkSnapshot snapshot =
                        new LandmarkLoader(
                                        directory,
                                        parser,
                                        bytes ->
                                                TemplateCheck.usable(Set.of())
                                                        .sized(new Point(3, 4, 5)),
                                        set -> false,
                                        (anchor, warnings) -> anchor)
                                .load();

                assertEquals(positioned.getValue(), ids(snapshot).size(), positioned.getKey());
            }
        }

        @Test
        void loadReadsEveryVariantFromItsOwnFile() throws IOException {
            write("templates/a.nbt", "first");
            write("templates/towers/b.nbt", "second");
            write("landmarks/a.json", variants("a.nbt", "towers/b.nbt"));

            var templates = load().landmarks().get(0).templates();

            assertEquals(Set.of("a.nbt", "towers/b.nbt"), templates.keySet());
            assertArrayEquals(
                    "second".getBytes(StandardCharsets.UTF_8), templates.get("towers/b.nbt"));
        }

        @Test
        void loadSkipsTheLandmarkAndNamesAMissingOrBrokenVariant() throws IOException {
            write("templates/a.nbt", "ok");
            write("templates/bad.nbt", "x");
            write("landmarks/a_missing.json", variants("a.nbt", "gone.nbt"));
            write("landmarks/b_broken.json", variants("a.nbt", "bad.nbt"));

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of(), snapshot.landmarks());
            assertTrue(
                    snapshot.problems()
                            .get(0)
                            .startsWith(
                                    "landmarks/a_missing.json: cannot read template 'gone.nbt'"));
            assertTrue(
                    snapshot.problems()
                            .get(1)
                            .startsWith(
                                    "landmarks/b_broken.json: template 'bad.nbt' cannot be used"));
        }

        @Test
        void loadReportsLeftoverMarkersAsDoingNothing() throws IOException {
            write("templates/a.nbt", "ok");
            write("landmarks/a.json", landmark("a.nbt"));

            LandmarkSnapshot snapshot =
                    new LandmarkLoader(
                                    directory,
                                    parser,
                                    bytes -> TemplateCheck.usable(Set.of("trainer")),
                                    set -> false,
                                    (anchor, warnings) -> anchor)
                            .load();

            assertEquals(List.of("a"), ids(snapshot));
            assertEquals(1, snapshot.problems().size());
            assertTrue(snapshot.problems().get(0).contains("does nothing"));
        }

        @Test
        void loadDoesNotReportAResidentOnlySomeVariantsPlace() throws IOException {
            write("templates/a.nbt", "ok");
            write("templates/b.nbt", "ok");
            write(
                    "landmarks/a.json",
                    "{\"biomes\": [\"minecraft:plains\"], \"residents\": {\"cook\": {\"entity\": \"a:b\"}},"
                            + " \"variants\": [{\"template\": \"a.nbt\", \"at\": {\"residents\":"
                            + " {\"cook\": [[1, 1, 1]]}}}, {\"template\": \"b.nbt\"}]}");

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("a"), ids(snapshot));
            assertEquals(List.of(), snapshot.problems());
        }

        @Test
        void loadReportsAnUnusableConfigFolderWithoutThrowing() throws IOException {
            write("landmarks", "a file where the folder should be");

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of(), snapshot.landmarks());
            assertEquals(1, snapshot.problems().size());
        }

        @Test
        void loadKeepsAnExclusionZoneOnlyWhenItsStructureSetExists() throws IOException {
            write("templates/a.nbt", "ok");
            String zone =
                    "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], \"exclusionZone\": {\"chunkCount\": 8, \"otherSet\": ";
            write("landmarks/known.json", zone + "\"minecraft:villages\"}}");
            write("landmarks/unknown.json", zone + "\"nomod:towns\"}}");

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("known", "unknown"), ids(snapshot));
            assertTrue(snapshot.landmarks().get(0).landmark().exclusionZone().isPresent());
            assertTrue(snapshot.landmarks().get(1).landmark().exclusionZone().isEmpty());
            assertEquals(1, snapshot.problems().size());
            assertTrue(snapshot.problems().get(0).contains("nomod:towns"));
        }

        @Test
        void loadReadsOwnLootTablesFromNestedFolders() throws IOException {
            write("templates/a.nbt", "ok");
            write("loot_tables/camp/supplies.json", "{\"pools\": []}");
            write("loot_tables/unused.json", "{}");
            write("loot_tables/readme.txt", "ignored");
            write("landmarks/a.json", looting("steadings:camp/supplies"));

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("a"), ids(snapshot));
            assertEquals(Set.of("camp/supplies", "unused"), snapshot.lootTables().keySet());
            assertArrayEquals(
                    "{\"pools\": []}".getBytes(StandardCharsets.UTF_8),
                    snapshot.lootTables().get("camp/supplies"));
            assertEquals(List.of(), snapshot.problems());
        }

        @Test
        void loadSkipsOnlyLandmarksThatUseAMissingOrUnreadableTable() throws IOException {
            write("templates/a.nbt", "ok");
            write("loot_tables/text.json", "not json");
            write("loot_tables/list.json", "[]");
            write("loot_tables/lenient.json", "{pools: []}");
            write("loot_tables/two.json", "{} {}");
            write("loot_tables/Upper.json", "{}");
            write("landmarks/a_missing.json", looting("steadings:gone"));
            write("landmarks/b_text.json", looting("steadings:text"));
            write("landmarks/c_list.json", looting("steadings:list"));
            write("landmarks/d_lenient.json", looting("steadings:lenient"));
            write("landmarks/e_two.json", looting("steadings:two"));
            write("landmarks/fine.json", landmark("a.nbt"));

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("fine"), ids(snapshot));
            assertEquals(Set.of(), snapshot.lootTables().keySet());
            for (String file : List.of("Upper", "text", "list", "lenient", "two")) {
                assertTrue(
                        snapshot.problems().stream()
                                .anyMatch(problem ->
                                        problem.startsWith("loot_tables/" + file + ".json")),
                        file);
            }
            for (String id : List.of("a_missing", "b_text", "c_list", "d_lenient", "e_two")) {
                assertTrue(
                        snapshot.problems().stream()
                                .anyMatch(problem ->
                                        problem.startsWith("landmarks/" + id + ".json")
                                                && problem.endsWith("landmark skipped")),
                        id);
            }
        }

        @Test
        void loadRequiresTheAnchorsDropsTableToExist() throws IOException {
            write("templates/a.nbt", "ok");
            write("loot_tables/spoils.json", "{}");
            write(
                    "landmarks/has.json",
                    landmark("a.nbt")
                            .replace("]}", "], \"anchor\": {\"drops\": \"steadings:spoils\"}}"));
            write(
                    "landmarks/lacks.json",
                    landmark("a.nbt")
                            .replace("]}", "], \"anchor\": {\"drops\": \"steadings:gone\"}}"));
            write(
                    "landmarks/theirs.json",
                    landmark("a.nbt")
                            .replace("]}", "], \"anchor\": {\"drops\": \"some_mod:gone\"}}"));

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("has", "theirs"), ids(snapshot));
            assertTrue(
                    snapshot.problems().stream()
                            .anyMatch(problem ->
                                    problem.startsWith("landmarks/lacks.json")
                                            && problem.contains("'steadings:gone'")));
        }

        @Test
        void loadDoesNotLookForAnotherNamespacesTable() throws IOException {
            write("templates/a.nbt", "ok");
            write("landmarks/a.json", looting("some_mod:chests/absent"));

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("a"), ids(snapshot));
            assertEquals(List.of(), snapshot.problems());
        }

        @Test
        void loadNamesEveryUnusableTableOnce() throws IOException {
            write("templates/a.nbt", "ok");
            write("loot_tables/empty.json", "");
            write(
                    "landmarks/a.json",
                    "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], \"loot\": {"
                            + "\"a\": {\"table\": \"steadings:empty\"}, \"b\": {\"table\": \"steadings:empty\"}, \"c\": {\"table\": \"steadings:../out\"}}}");

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of(), ids(snapshot));
            assertEquals(
                    1,
                    snapshot.problems().stream()
                            .filter(problem -> problem.contains("'steadings:empty'"))
                            .count());
            assertEquals(
                    1,
                    snapshot.problems().stream()
                            .filter(problem -> problem.contains("'steadings:../out'"))
                            .count());
        }

        @Test
        void loadDoesNotLookForADisabledLandmarksTables() throws IOException {
            write(
                    "landmarks/off.json",
                    looting("steadings:gone").replaceFirst("\\{", "{\"enabled\": false, "));

            assertEquals(List.of(), load().problems());
        }

        @Test
        void loadReportsAnUnusableLootFolderAndStillLoadsLandmarksWithoutLoot() throws IOException {
            write("loot_tables", "a file where the folder should be");
            write("templates/a.nbt", "ok");
            write("landmarks/a.json", landmark("a.nbt"));

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("a"), ids(snapshot));
            assertEquals(1, snapshot.problems().size());
            assertTrue(snapshot.problems().get(0).startsWith("could not read the loot tables"));
        }

        @Test
        void loadCollectsTheBlockAtEveryVariantsLootPosition() throws IOException {
            write("templates/a.nbt", "ok");
            write("templates/b.nbt", "second");
            write(
                    "landmarks/a.json",
                    "{\"biomes\": [\"minecraft:plains\"], \"loot\": {\"supplies\": {\"table\": \"a:b\"}},"
                            + " \"variants\": [{\"template\": \"a.nbt\", \"at\": {\"loot\": {\"supplies\":"
                            + " [[0, 0, 0]]}}}, {\"template\": \"b.nbt\", \"at\": {\"loot\": {\"supplies\":"
                            + " [[1, 0, 0], [9, 9, 9]]}}}]}");

            LandmarkSnapshot snapshot = loadBlocks();

            assertEquals(
                    Map.of(
                            "supplies",
                            Set.of("minecraft:chest", "minecraft:barrel", "minecraft:air")),
                    snapshot.landmarks().get(0).containers());
            assertEquals(List.of(), snapshot.problems());
        }

        @Test
        void loadReportsALootNameWithoutAPosition() throws IOException {
            write("templates/a.nbt", "ok");
            write(
                    "landmarks/a.json",
                    "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], \"loot\":"
                            + " {\"treasure\": {\"table\": \"a:b\"}}}");

            LandmarkSnapshot snapshot = loadBlocks();

            assertEquals(List.of("a"), ids(snapshot));
            assertEquals(1, snapshot.problems().size());
            assertTrue(snapshot.problems().get(0).contains("'treasure' has no position"));
        }

        @Test
        void loadLeavesAnUnshowableAnchorPlainAndReportsIt() throws IOException {
            write("templates/a.nbt", "ok");
            write(
                    "landmarks/a.json",
                    landmark("a.nbt")
                            .replace(
                                    "]}",
                                    "], \"anchor\": {\"block\": \"mod:gone\", \"light\": 3, \"at\": [0, 0, 0]}}"));

            LandmarkSnapshot snapshot = load();

            assertEquals(List.of("a"), ids(snapshot));
            assertEquals(
                    "{\"light\":3}",
                    AnchorSettingsWriter.json(snapshot.landmarks().get(0).landmark().anchor()));
            assertEquals(List.of("landmarks/a.json: no such block"), snapshot.problems());
        }
    }
}
