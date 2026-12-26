package com.steadings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The mixin configs against the sources. A mixin left out does nothing without an error, and an
 * ordinary class inside a mixin package cannot be loaded; both show only in the game.
 */
class MixinConfigTest {
    /** The production sources. */
    private static final Path SOURCES = Path.of("src/main/java");

    /** The resources the game reads the configs from. */
    private static final Path RESOURCES = Path.of("src/main/resources");

    /** One file's text. */
    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    /** The configs the mod file names. */
    private static List<JsonObject> configs() {
        Matcher named =
                Pattern.compile("config = \"([^\"]+\\.mixins\\.json)\"")
                        .matcher(read(RESOURCES.resolve("META-INF/neoforge.mods.toml")));
        List<JsonObject> configs = new ArrayList<>();
        while (named.find()) {
            configs.add(
                    JsonParser.parseString(read(RESOURCES.resolve(named.group(1))))
                            .getAsJsonObject());
        }
        return configs;
    }

    /** The folder of the package a config reserves. */
    private static Path folder(JsonObject config) {
        return SOURCES.resolve(config.get("package").getAsString().replace('.', '/'));
    }

    /** The source files a config lists, on either side. */
    private static Stream<Path> listed(JsonObject config) {
        return Stream.of("mixins", "client", "server")
                .filter(config::has)
                .flatMap(side -> config.getAsJsonArray(side).asList().stream())
                .map(name ->
                        folder(config).resolve(name.getAsString().replace('.', '/') + ".java"));
    }

    /** The source files under a folder. */
    private static List<Path> files(Path folder) {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(file -> file.toString().endsWith(".java")).sorted().toList();
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    @Nested
    @DisplayName("Class MixinConfig behaves correctly")
    class MixinConfig {
        @Test
        void configsListEveryMixinOfTheSources() {
            List<Path> mixins =
                    files(SOURCES).stream()
                            .filter(file ->
                                    read(file)
                                            .contains("import org.spongepowered.asm.mixin.Mixin;"))
                            .toList();
            assertFalse(mixins.isEmpty());
            assertEquals(mixins, configs().stream().flatMap(c -> listed(c)).sorted().toList());
        }

        @Test
        void configPackagesHoldNothingButTheirListedClasses() {
            for (JsonObject config : configs()) {
                assertEquals(files(folder(config)), listed(config).sorted().toList());
            }
        }
    }
}
