package com.steadings.landmark;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LandmarkLoaderTest {
    @TempDir
    Path directory;

    private final LandmarkParser parser = new LandmarkParser(snbt -> Set.of());

    /** A template whose first byte is 'x' is broken; every other one marks the slot "trainer". */
    private LandmarkSnapshot load() {
        return new LandmarkLoader(directory, parser, bytes -> bytes.length > 0 && bytes[0] == 'x'
                ? TemplateCheck.unusable("broken") : TemplateCheck.usable(Set.of("trainer")), "minecraft:villages"::equals).load();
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

    @Test
    void aFirstStartWritesTheExampleDisabledAndGeneratesNothing() {
        LandmarkSnapshot snapshot = load();

        assertTrue(Files.exists(directory.resolve("landmarks/training_hall.json")));
        assertTrue(Files.exists(directory.resolve("templates/training_hall.nbt")));
        assertEquals(List.of(), snapshot.landmarks());
        assertEquals(List.of(), snapshot.problems());
    }

    @Test
    void theShippedExampleIsAValidLandmarkWhenEnabled() throws IOException {
        try (InputStream source = getClass().getResourceAsStream("/examples/training_hall.json")) {
            var root = JsonParser.parseReader(new InputStreamReader(source, StandardCharsets.UTF_8)).getAsJsonObject();
            root.addProperty("enabled", true);

            ParsedLandmark parsed = parser.parse("training_hall", root);

            assertTrue(parsed.landmark().isPresent());
            assertEquals(List.of(), parsed.problems());
        }
    }

    @Test
    void aDeletedExampleIsNotWrittenAgain() throws IOException {
        Files.createDirectories(directory.resolve("landmarks"));

        load();

        assertTrue(Files.notExists(directory.resolve("landmarks/training_hall.json")));
    }

    @Test
    void aBrokenLandmarkDoesNotStopTheOthers() throws IOException {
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
        assertArrayEquals("ok".getBytes(StandardCharsets.UTF_8), snapshot.landmarks().get(0).template());
        for (String file : List.of("a_text", "b_list", "c_missing", "d_broken", "e_outside", "f_folder", "g_folder")) {
            assertTrue(snapshot.problems().stream().anyMatch(problem -> problem.contains(file)), file);
        }
    }

    @Test
    void aDisabledLandmarkIsLeftOutWithoutLookingAtItsTemplate() throws IOException {
        write("landmarks/off.json", "{\"enabled\": false, \"template\": \"absent.nbt\", \"biomes\": [\"minecraft:plains\"]}");

        LandmarkSnapshot snapshot = load();

        assertEquals(List.of(), snapshot.landmarks());
        assertEquals(List.of(), snapshot.problems());
    }

    @Test
    void aSlotTheTemplateDoesNotMarkIsReported() throws IOException {
        write("templates/a.nbt", "ok");
        write("landmarks/a.json", "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"],"
                + " \"residents\": {\"trainer\": {\"entity\": \"a:b\"}, \"cook\": {\"entity\": \"a:b\"}}}");

        LandmarkSnapshot snapshot = load();

        assertEquals(List.of("a"), ids(snapshot));
        assertEquals(1, snapshot.problems().size());
        assertTrue(snapshot.problems().get(0).contains("'cook'"));
    }

    @Test
    void anAbsoluteTemplatePathOutsideTheTemplatesFolderIsRefused() throws IOException {
        write("secret.nbt", "ok");
        write("landmarks/a.json", landmark(directory.resolve("secret.nbt").toAbsolutePath().toString().replace('\\', '/')));

        LandmarkSnapshot snapshot = load();

        assertEquals(List.of(), snapshot.landmarks());
        assertTrue(snapshot.problems().get(0).contains("outside the templates folder"));
    }

    @Test
    void aConfigFolderThatCannotBeUsedIsReportedNotThrown() throws IOException {
        write("landmarks", "a file where the folder should be");

        LandmarkSnapshot snapshot = load();

        assertEquals(List.of(), snapshot.landmarks());
        assertEquals(1, snapshot.problems().size());
    }

    @Test
    void anExclusionZoneStaysOnlyWhenItsStructureSetIsCertainToExist() throws IOException {
        write("templates/a.nbt", "ok");
        String zone = "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], \"exclusionZone\": {\"chunkCount\": 8, \"otherSet\": ";
        write("landmarks/known.json", zone + "\"minecraft:villages\"}}");
        write("landmarks/unknown.json", zone + "\"nomod:towns\"}}");

        LandmarkSnapshot snapshot = load();

        assertEquals(List.of("known", "unknown"), ids(snapshot));
        assertTrue(snapshot.landmarks().get(0).landmark().exclusionZone().isPresent());
        assertTrue(snapshot.landmarks().get(1).landmark().exclusionZone().isEmpty());
        assertEquals(1, snapshot.problems().size());
        assertTrue(snapshot.problems().get(0).contains("nomod:towns"));
    }
}
