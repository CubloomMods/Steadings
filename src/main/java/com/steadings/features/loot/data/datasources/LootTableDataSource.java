package com.steadings.features.loot.data.datasources;

import static com.steadings.core.constants.Constants.Landmark.JSON_EXTENSION;
import static com.steadings.core.constants.Constants.Landmark.LOOT_TABLES_FOLDER;
import static com.steadings.core.constants.Constants.Landmark.LOOT_TABLE_PATH;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Reads the creator's loot tables. Only what can be judged without the game is checked here: the
 * name and that the file is one JSON object, as strictly as Minecraft reads it. Whether Minecraft
 * accepts the contents is known when the server starts.
 */
public final class LootTableDataSource {
    /** Checks that a file holds JSON. */
    private static final Gson GSON = new Gson();

    /** No instances: only static members. */
    private LootTableDataSource() {}

    /**
     * Reads the loot tables and returns the usable ones by their path below the folder, without
     * ".json".
     */
    public static Map<String, byte[]> read(Path directory, List<String> problems) {
        Map<String, byte[]> tables = new LinkedHashMap<>();
        Path folder = directory.resolve(LOOT_TABLES_FOLDER);
        List<Path> files;
        try (Stream<Path> walked =
                Files.walk(Files.createDirectories(folder), FileVisitOption.FOLLOW_LINKS)) {
            files =
                    walked.filter(Files::isRegularFile)
                            .filter(file -> file.getFileName().toString().endsWith(JSON_EXTENSION))
                            .sorted()
                            .toList();
        } catch (IOException | RuntimeException failed) {
            problems.add("could not read the loot tables in " + folder + " (" + failed + ")");
            return tables;
        }
        for (Path file : files) {
            String path =
                    folder.relativize(file)
                            .toString()
                            .replace(file.getFileSystem().getSeparator(), "/");
            String where = LOOT_TABLES_FOLDER + "/" + path + ": ";
            if (!LOOT_TABLE_PATH.matcher(path).matches()) {
                problems.add(
                        where
                                + "names use lower case letters, digits, '_', '-' and '.', loot table ignored");
                continue;
            }
            try {
                byte[] bytes = Files.readAllBytes(file);
                requireObject(new String(bytes, StandardCharsets.UTF_8));
                tables.put(path.substring(0, path.length() - JSON_EXTENSION.length()), bytes);
            } catch (IOException | RuntimeException unreadable) {
                problems.add(
                        where
                                + "not a readable JSON object, loot table ignored ("
                                + unreadable.getMessage()
                                + ")");
            }
        }
        return tables;
    }

    /** Rejects a file that is not exactly one JSON object. */
    private static void requireObject(String text) throws IOException {
        JsonReader reader = new JsonReader(new StringReader(text));
        JsonElement value = GSON.getAdapter(JsonElement.class).read(reader);
        if (!value.isJsonObject() || reader.peek() != JsonToken.END_DOCUMENT)
            throw new IOException("expected one JSON object");
    }
}
