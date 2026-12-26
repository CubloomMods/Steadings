package com.steadings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** The layout rules of the standards, read from the sources. */
class LayoutTest {
    /** The production sources of the mod. */
    private static final Path ROOT = Path.of("src/main/java/com/steadings");

    /** The source files under a folder of the mod. */
    private static List<Path> files(String folder) {
        try (Stream<Path> files = Files.walk(ROOT.resolve(folder))) {
            return files.filter(file -> file.toString().endsWith(".java")).sorted().toList();
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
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
    }
}
