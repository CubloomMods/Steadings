package com.steadings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    private static final Path SOURCES = Path.of("modules/neoforge-1.21.1/src/main/java");

    /** Forge's sources and resources. */
    private static final Path FORGE = Path.of("modules/forge-1.20.1/src/main");

    /** The resources the game reads the configs from. */
    private static final Path RESOURCES = Path.of("modules/neoforge-1.21.1/src/main/resources");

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

    /** The folder of the package a NeoForge config reserves. */
    private static Path folder(JsonObject config) {
        return folder(SOURCES, config);
    }

    /** The folder of the package a config reserves below a source root. */
    private static Path folder(Path sources, JsonObject config) {
        return sources.resolve(config.get("package").getAsString().replace('.', '/'));
    }

    /** The configs Forge's build puts in the jar. */
    private static List<String> forgeConfigs() {
        String build = read(FORGE.resolve("../../build.gradle").normalize());
        String list = build.split("def mixinConfigs = \\[")[1].split("]")[0];
        return Pattern.compile("'([^']+)'")
                .matcher(list)
                .results()
                .map(found -> found.group(1))
                .toList();
    }

    /** One of Forge's config files. */
    private static JsonObject config(String name) {
        return JsonParser.parseString(read(FORGE.resolve("resources").resolve(name)))
                .getAsJsonObject();
    }

    /** The source files a NeoForge config lists, on either side. */
    private static Stream<Path> listed(JsonObject config) {
        return listed(SOURCES, config);
    }

    /** The source files a config lists below a source root. */
    private static Stream<Path> listed(Path sources, JsonObject config) {
        return Stream.of("mixins", "client", "server")
                .filter(config::has)
                .flatMap(side -> config.getAsJsonArray(side).asList().stream())
                .map(name ->
                        folder(sources, config)
                                .resolve(name.getAsString().replace('.', '/') + ".java"));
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
                    files(SOURCES).stream().filter(file -> read(file).contains("@Mixin(")).toList();
            assertFalse(mixins.isEmpty());
            assertEquals(mixins, configs().stream().flatMap(c -> listed(c)).sorted().toList());
        }

        @Test
        void configPackagesHoldNothingButTheirListedClasses() {
            for (JsonObject config : configs()) {
                assertEquals(files(folder(config)), listed(config).sorted().toList());
            }
        }

        @Test
        void forgeConfigsListEveryMixinOfItsSources() {
            List<Path> mixins =
                    files(FORGE.resolve("java")).stream()
                            .filter(file -> read(file).contains("@Mixin("))
                            .toList();
            assertFalse(mixins.isEmpty());
            assertEquals(
                    mixins,
                    forgeConfigs().stream()
                            .flatMap(name -> listed(FORGE.resolve("java"), config(name)))
                            .sorted()
                            .toList());
        }

        @Test
        void forgeBuildNamesEveryConfigOfItsResources() throws IOException {
            String build = read(FORGE.resolve("../../build.gradle").normalize());
            try (Stream<Path> found = Files.list(FORGE.resolve("resources"))) {
                List<String> configs =
                        found.map(file -> file.getFileName().toString())
                                .filter(name -> name.endsWith(".mixins.json"))
                                .sorted()
                                .toList();
                assertEquals(configs, forgeConfigs().stream().sorted().toList());
                assertTrue(build.contains("'MixinConfigs'"));
            }
        }
    }
}
