package com.steadings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * What each mod file says it runs on. A range wider than what was built and checked lets a player
 * install a jar that crashes their game.
 */
class DeclaredVersionsTest {
    /** The ranges of a mod file, by the mod they are of. */
    private static Map<String, String> ranges(String file) {
        try {
            Map<String, String> found = new LinkedHashMap<>();
            Pattern.compile("modId = \"(\\w+)\"[^\\[]*?versionRange = \"([^\"]+)\"")
                    .matcher(Files.readString(Path.of("modules", file)))
                    .results()
                    .forEach(match -> found.put(match.group(1), match.group(2)));
            return found;
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    /** One value of the build's properties. */
    private static String property(String name) {
        try {
            return Files.readAllLines(Path.of("gradle.properties")).stream()
                    .filter(line -> line.startsWith(name + "="))
                    .map(line -> line.substring(name.length() + 1))
                    .findFirst()
                    .orElseThrow();
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    @Nested
    @DisplayName("Class DeclaredVersions behaves correctly")
    class DeclaredVersions {
        @Test
        void neoForgeJarAcceptsOnlyItsGameAndTheBuildsFromTheOneItIsBuiltWith() {
            assertEquals(
                    Map.of(
                            "neoforge",
                            "[" + property("neo_version") + ",21.2)",
                            "minecraft",
                            "[1.21.1]"),
                    ranges("neoforge-1.21.1/src/main/resources/META-INF/neoforge.mods.toml"));
        }

        @Test
        void forgeJarAcceptsOnlyItsGameAndTheBuildsFromTheOneItIsBuiltWith() {
            assertEquals(
                    Map.of(
                            "forge",
                            "[" + property("forge_version") + ",)",
                            "minecraft",
                            "[1.20.1,1.20.2)"),
                    ranges("forge-1.20.1/src/main/resources/META-INF/mods.toml"));
        }
    }
}
