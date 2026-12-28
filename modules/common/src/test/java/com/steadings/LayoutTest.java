package com.steadings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** The layout rules of the standards, read from the sources. */
class LayoutTest {
    /** The production sources of the mod, one root for each module. */
    private static final List<Path> ROOTS =
            Stream.of("common", "minecraft", "neoforge-1.21.1", "forge-1.20.1")
                    .map(module -> Path.of("modules", module, "src/main/java/com/steadings"))
                    .toList();

    /** The features already laid out; the rest join as they move. */
    private static final List<String> CONVERTED =
            List.of("loot", "anchor", "resident", "reaction", "landmark", "tools");

    /** The features others build on, which may import only each other. */
    private static final Set<String> BASE =
            Set.of("anchor", "landmark", "loot", "reaction", "resident");

    /** The type each folder holds: the ending of its classes' names. */
    private static final Map<String, String> TYPES =
            Map.ofEntries(
                    Map.entry("accessors", "Accessor"),
                    Map.entry("blocks", "Block"),
                    Map.entry("caches", "Cache"),
                    Map.entry("calculators", "Calculator"),
                    Map.entry("commands", "Command"),
                    Map.entry("datasources", "DataSource"),
                    Map.entry("dtos", "Dto"),
                    Map.entry("elements", "Element"),
                    Map.entry("entities", "Entity"),
                    Map.entry("formatters", "Formatter"),
                    Map.entry("gateways", "Gateway"),
                    Map.entry("goals", "Goal"),
                    Map.entry("handlers", "Handler"),
                    Map.entry("mappers", "Mapper"),
                    Map.entry("mixins", "Mixin"),
                    Map.entry("models", "Model"),
                    Map.entry("packresources", "PackResources"),
                    Map.entry("packsources", "PackSource"),
                    Map.entry("parsers", "Parser"),
                    Map.entry("payloads", "Payload"),
                    Map.entry("processors", "Processor"),
                    Map.entry("queues", "Queue"),
                    Map.entry("renderers", "Renderer"),
                    Map.entry("repositories", "Repository"),
                    Map.entry("services", "Service"),
                    Map.entry("states", "State"),
                    Map.entry("structures", "Structure"),
                    Map.entry("usecases", "(UseCase|Params|Result)"));

    /** The shared folder and every laid-out feature's files. */
    private static List<Path> laidOut() {
        return Stream.concat(Stream.of("shared"), CONVERTED.stream().map("features/"::concat))
                .flatMap(folder -> files(folder).stream())
                .toList();
    }

    /** The folder a file sits in. */
    private static String folder(Path file) {
        return file.getParent().getFileName().toString();
    }

    /** The source files under a folder of the mod. */
    private static List<Path> files(String folder) {
        return ROOTS.stream()
                .map(root -> root.resolve(folder))
                .filter(Files::isDirectory)
                .flatMap(found -> walk(found, Integer.MAX_VALUE).stream())
                .filter(file -> file.toString().endsWith(".java"))
                .sorted()
                .toList();
    }

    /** Everything under a folder, down to a depth. */
    private static List<Path> walk(Path folder, int depth) {
        try (Stream<Path> found = Files.walk(folder, depth)) {
            return found.toList();
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    /** A file's path below the source root it is in, with forward slashes. */
    private static String below(Path file) {
        Path root = ROOTS.stream().filter(file::startsWith).findFirst().orElseThrow();
        return root.relativize(file).toString().replace('\\', '/');
    }

    /** The mod's own classes a file imports, without the mod's package. */
    private static Stream<String> imports(Path file) {
        try {
            return Files.readAllLines(file).stream()
                    .filter(line -> line.startsWith("import "))
                    .filter(line -> line.contains(" com.steadings."))
                    .map(line -> line.substring(line.indexOf("com.steadings.") + 14));
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    /** Whether a file imports the platform or a layer outside the domain. */
    private static boolean reachesOut(Path file) {
        try {
            return Files.readAllLines(file).stream()
                    .filter(line -> line.startsWith("import "))
                    .anyMatch(line ->
                            line.matches(
                                            "import (static )?(net|com\\.mojang|com\\.google|org\\.spongepowered)\\..*")
                                    || line.matches(
                                            ".*com\\.steadings\\..*\\.(data|game|client)\\..*"));
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    @Nested
    @DisplayName("Class Layout behaves correctly")
    class Layout {
        @Test
        void sharedAndCoreImportNoFeature() {
            assertEquals(
                    List.of(),
                    Stream.of("shared", "core")
                            .flatMap(folder -> files(folder).stream())
                            .filter(file ->
                                    imports(file).anyMatch(name -> name.startsWith("features.")))
                            .toList());
        }

        @Test
        void rootHoldsOnlyTheEntryPointsAndTheFourAreas() {
            assertEquals(
                    List.of(
                            "Steadings.java",
                            "SteadingsClient.java",
                            "api",
                            "core",
                            "features",
                            "shared"),
                    ROOTS.stream()
                            .flatMap(root -> walk(root, 1).stream().filter(p -> !p.equals(root)))
                            .map(path -> path.getFileName().toString())
                            .distinct()
                            .sorted()
                            .toList());
        }

        @Test
        void noFeatureImportsTheEntryPoint() {
            assertEquals(
                    List.of(),
                    files("features").stream()
                            .filter(file ->
                                    imports(file).anyMatch(name -> name.startsWith("Steadings")))
                            .toList());
        }

        @Test
        void featuresHoldTheirFilesInLayerFoldersOrAsSlices() {
            assertEquals(
                    List.of(),
                    laidOut().stream()
                            .filter(file -> !file.getFileName().toString().endsWith("Slice.java"))
                            .filter(file ->
                                    !below(file)
                                            .matches(
                                                    ".*/(domain|data|game|client)/[a-z]+/\\w+\\.java"))
                            .toList());
        }

        @Test
        void featuresHoldNoParts() {
            assertEquals(
                    List.of(),
                    ROOTS.stream()
                            .flatMap(root -> walk(root.resolve("features"), 2).stream())
                            .filter(Files::isDirectory)
                            .filter(path -> below(path).split("/").length == 3)
                            .filter(path ->
                                    !path.getFileName()
                                            .toString()
                                            .matches("domain|data|game|client"))
                            .toList());
        }

        @Test
        void classNamesEndWithTheTypeOfTheirFolder() {
            assertEquals(
                    List.of(),
                    laidOut().stream()
                            .filter(file -> !file.getFileName().toString().endsWith("Slice.java"))
                            .filter(file ->
                                    !file.getFileName()
                                            .toString()
                                            .matches(".*" + TYPES.get(folder(file)) + "\\.java"))
                            .toList());
        }

        @Test
        void domainImportsNoPlatformAndNoOuterLayer() {
            assertEquals(
                    List.of(),
                    laidOut().stream()
                            .filter(file -> file.toString().contains("domain"))
                            .filter(LayoutTest::reachesOut)
                            .toList());
        }

        @Test
        void baseFeaturesImportOnlyBaseFeatures() {
            assertEquals(
                    List.of(),
                    CONVERTED.stream()
                            .filter(BASE::contains)
                            .flatMap(feature -> files("features/" + feature).stream())
                            .filter(file ->
                                    imports(file)
                                            .filter(name -> name.startsWith("features."))
                                            .anyMatch(name -> !BASE.contains(name.split("\\.")[1])))
                            .toList());
        }

        @Test
        void featuresAreThoseTheArchitectureLists() throws IOException {
            String table =
                    Files.readString(Path.of("docs/architecture.md"))
                            .split("## Features")[1]
                            .split("\n## ")[0];
            assertEquals(
                    table.lines()
                            .filter(line -> line.startsWith("| `"))
                            .map(line -> line.split("`")[1])
                            .sorted()
                            .toList(),
                    ROOTS.stream()
                            .map(root -> root.resolve("features"))
                            .flatMap(features ->
                                    walk(features, 1).stream().filter(p -> !p.equals(features)))
                            .map(folder -> folder.getFileName().toString())
                            .distinct()
                            .sorted()
                            .toList());
        }
    }
}
