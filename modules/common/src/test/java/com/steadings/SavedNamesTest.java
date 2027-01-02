package com.steadings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The names that worlds, datapacks and clients know the mod by. It reads the sources, so that it
 * holds wherever a class moves and needs no game classes.
 */
class SavedNamesTest {
    /** The version modules, each a jar with `common` in it. */
    private static final List<String> VERSIONS = List.of("neoforge-1.21.1", "forge-1.20.1");

    /** The text of every source of one version's jar that holds a marker. */
    private static List<String> sources(String version, String marker) {
        return Stream.of("common", "minecraft", version)
                .flatMap(module -> walk(Path.of("modules", module, "src/main/java")).stream())
                .filter(file -> file.toString().endsWith(".java"))
                .map(SavedNamesTest::read)
                .filter(text -> text.contains(marker))
                .toList();
    }

    /** Everything under a folder. */
    private static List<Path> walk(Path folder) {
        try (Stream<Path> found = Files.walk(folder)) {
            return found.toList();
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    /** One file's text. */
    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    /** The first group of every match in one version's sources that hold a marker. */
    private static Set<String> names(String version, String marker, String expression) {
        Set<String> found = new TreeSet<>();
        Pattern pattern = Pattern.compile(expression);
        for (String text : sources(version, marker)) {
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) found.add(matcher.group(1));
        }
        return found;
    }

    /** The names both versions use, which a change to one of them must not tear apart. */
    private static Set<String> names(String marker, String expression) {
        Set<String> first = names(VERSIONS.get(0), marker, expression);
        for (String version : VERSIONS) {
            assertEquals(first, names(version, marker, expression), version);
        }
        return first;
    }

    /** The names of enum values. */
    private static Set<String> values(Enum<?>[] values) {
        return Stream.of(values)
                .map(Enum::name)
                .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
    }

    /** The names in one text, split at spaces and sorted. */
    private static Set<String> set(String names) {
        return new TreeSet<>(Arrays.asList(names.split(" ")));
    }

    @Nested
    @DisplayName("Class SavedNames behaves correctly")
    class SavedNames {
        @Test
        void registrationsKeepTheirRegistryIds() {
            assertEquals(
                    set("anchor landmark loot_containers resident_element"),
                    names("DeferredRegister", "(?:register|registerBlock)\\(\\s*\"([a-z_]+)\""));
        }

        @Test
        void savedDataKeepsItsKeys() {
            assertEquals(
                    set(
                            "alive anchor block chunk cooling data departed destroyed dimension due"
                                    + " falling fallingAt grudges group guardedMax"
                                    + " guardedMin id ignoreHome landmarks"
                                    + " marker name occupant player pos reactions real"
                                    + " reinforcements resident rotation rule settings slots stance"
                                    + " standings start target template type unplaced until used"
                                    + " value"),
                    names(
                            "extends SavedData",
                            "(?:put\\w*|get\\w*|contains|hasUUID)\\(\\s*\"(\\w+)\""));
        }

        @Test
        void codecsKeepTheirFieldNames() {
            assertEquals(
                    set(
                            "above anchor at below blocks chaseRange clear combat containers depth dropLoot"
                                    + " entity facing fleeAway fleeNear fleeSpeed foundation height"
                                    + " homeRadius homeSpeed keep_out kinds loot margin slope style"
                                    + " nbt no_monster_spawns place_on protectFrom quarter_turns reactions"
                                    + " residents respawnSeconds sides table template variants weight"
                                    + " y_offset"),
                    names("Codec", "[fF]ieldOf\\(\\s*\"(\\w+)\""));
        }

        @Test
        void entitiesKeepTheirTagKeys() {
            assertEquals(
                    set("dimension group marker slot start target type"),
                    names(
                            "getPersistentData",
                            "(?:put\\w*|get\\w*|contains|hasUUID)\\(\\s*\"(\\w+)\""));
        }

        @Test
        void payloadKeepsItsId() {
            assertEquals(
                    set("real_anchors"),
                    names("RealSpotsPayload(", "fromNamespaceAndPath\\(\\s*\\w+,\\s*\"(\\w+)\""));
        }

        @Test
        void constantsKeepTheNamesWorldsHold() {
            assertEquals(Set.of("steadings"), names("MOD_ID =", "MOD_ID = \"(\\w+)\""));
            assertEquals(
                    Set.of("_landmarks"),
                    names("SAVED_DATA_NAME =", "SAVED_DATA_NAME = Mod\\.MOD_ID \\+ \"(\\w+)\""));
            assertEquals(
                    Set.of("_reinforcement"),
                    names(
                            "REINFORCEMENT_TAG =",
                            "REINFORCEMENT_TAG = Mod\\.MOD_ID \\+ \"(\\w+)\""));
            assertEquals(Set.of("MOD_ID"), names("RESIDENT_TAG =", "RESIDENT_TAG = Mod\\.(\\w+);"));
        }

        @Test
        void savedEnumValuesKeepTheirNames() {
            assertEquals(
                    set("ATTACK FLEE"),
                    Stream.of(com.steadings.core.constants.Enums.GrudgeStance.values())
                            .map(Enum::name)
                            .collect(java.util.stream.Collectors.toCollection(TreeSet::new)));
        }

        @Test
        void writtenEnumValuesKeepTheirNames() {
            assertEquals(
                    set("ALL PLAYER"),
                    values(com.steadings.core.constants.Enums.Audience.values()));
            assertEquals(
                    set("DEFENSIVE NATIVE PASSIVE"),
                    values(com.steadings.core.constants.Enums.CombatMode.values()));
            assertEquals(
                    set("ENVIRONMENT HOSTILE_MOBS PLAYERS"),
                    values(com.steadings.core.constants.Enums.Protection.values()));
            assertEquals(
                    set("EAST NORTH SOUTH WEST"),
                    values(com.steadings.core.constants.Enums.Facing.values()));
        }

        @Test
        void configFoldersKeepTheNamesCreatorsUse() {
            assertEquals(
                    set(".json .nbt landmarks loot_tables templates"),
                    names(
                            "LANDMARKS_FOLDER =",
                            "(?:LANDMARKS_FOLDER|TEMPLATES_FOLDER|LOOT_TABLES_FOLDER|JSON_EXTENSION"
                                    + "|TEMPLATE_EXTENSION) = \"([\\w.]+)\""));
        }
    }
}
