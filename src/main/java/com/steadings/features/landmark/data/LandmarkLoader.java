package com.steadings.features.landmark.data;

import static com.steadings.core.constants.LandmarkConstants.ANCHOR;
import static com.steadings.core.constants.LandmarkConstants.JSON_EXTENSION;
import static com.steadings.core.constants.LandmarkConstants.LANDMARKS_FOLDER;
import static com.steadings.core.constants.LandmarkConstants.LOOT_TABLES_FOLDER;
import static com.steadings.core.constants.LandmarkConstants.TEMPLATES_FOLDER;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.features.landmark.domain.ExclusionZone;
import com.steadings.features.landmark.domain.Landmark;
import com.steadings.features.landmark.domain.LandmarkSnapshot;
import com.steadings.features.landmark.domain.LoadedLandmark;
import com.steadings.features.landmark.domain.ParsedLandmark;
import com.steadings.features.landmark.domain.Positions;
import com.steadings.features.landmark.domain.TemplateCheck;
import com.steadings.features.landmark.domain.Variant;
import com.steadings.features.loot.LootTableIds;
import com.steadings.shared.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Reads landmarks/*.json, their templates and the loot tables from the config folder. A broken
 * landmark is left out and reported; the others load.
 */
public final class LandmarkLoader {

    private final Path directory;
    private final LandmarkParser parser;
    private final Function<byte[], TemplateCheck> inspector;

    private final Predicate<String> structureSets;
    private final BiFunction<AnchorSettings, Consumer<String>, AnchorSettings> anchors;

    /**
     * @param structureSets whether a structure set is certain to exist in any world
     * @param anchors anchor settings without what this game cannot show, with a warning for each
     *     thing left out
     */
    public LandmarkLoader(
            Path directory,
            LandmarkParser parser,
            Function<byte[], TemplateCheck> inspector,
            Predicate<String> structureSets,
            BiFunction<AnchorSettings, Consumer<String>, AnchorSettings> anchors) {
        this.directory = directory;
        this.parser = parser;
        this.inspector = inspector;
        this.structureSets = structureSets;
        this.anchors = anchors;
    }

    /**
     * Reads the config folders into one snapshot. A broken landmark is left out and named in the
     * problems.
     */
    public LandmarkSnapshot load() {
        List<LoadedLandmark> landmarks = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        List<Path> files = List.of();
        try {
            // Both folders exist after the first start, so a creator knows where the files go.
            Files.createDirectories(directory.resolve(TEMPLATES_FOLDER));
            try (Stream<Path> listed =
                    Files.list(Files.createDirectories(directory.resolve(LANDMARKS_FOLDER)))) {
                files =
                        listed.filter(file ->
                                        file.getFileName().toString().endsWith(JSON_EXTENSION))
                                .sorted()
                                .toList();
            }
        } catch (IOException failed) {
            problems.add("could not use the config folder " + directory + " (" + failed + ")");
        }
        Map<String, byte[]> lootTables = LootTableFiles.read(directory, problems);
        files.forEach(file -> load(file, lootTables.keySet(), landmarks, problems));
        return new LandmarkSnapshot(landmarks, lootTables, problems);
    }

    /** Reads one landmark file and its templates, adding what is wrong to the problems. */
    private void load(
            Path file,
            Set<String> lootTables,
            List<LoadedLandmark> landmarks,
            List<String> problems) {
        String name = file.getFileName().toString();
        String where = LANDMARKS_FOLDER + "/" + name + ": ";
        JsonObject root;
        try {
            root =
                    JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                            .getAsJsonObject();
        } catch (IOException | RuntimeException unreadable) {
            problems.add(
                    where
                            + "not a readable JSON object, landmark skipped ("
                            + unreadable.getMessage()
                            + ")");
            return;
        }
        ParsedLandmark parsed =
                parser.parse(name.substring(0, name.length() - JSON_EXTENSION.length()), root);
        parsed.problems().forEach(problem -> problems.add(where + problem));
        if (parsed.landmark().isEmpty()) {
            problems.add(where + "landmark skipped");
        } else if (parsed.landmark().get().enabled()
                && ownTablesExist(parsed.landmark().get(), lootTables, where, problems)) {
            Landmark usable =
                    anchor(exclusion(parsed.landmark().get(), where, problems), where, problems);
            templates(usable, where, problems).ifPresent(landmarks::add);
        }
    }

    /**
     * A table of the creator's own that cannot be used would leave a reward empty, so the landmark
     * does not generate without it.
     */
    private static boolean ownTablesExist(
            Landmark landmark, Set<String> lootTables, String where, List<String> problems) {
        List<String> missing =
                Stream.concat(landmark.loot().values().stream(), landmark.anchor().drops().stream())
                        .filter(table ->
                                LootTableIds.localPath(table)
                                        .filter(path -> !lootTables.contains(path))
                                        .isPresent())
                        .distinct()
                        .sorted()
                        .toList();
        missing.forEach(table ->
                problems.add(
                        where
                                + "there is no usable file for the loot table '"
                                + table
                                + "' in "
                                + LOOT_TABLES_FOLDER
                                + "/, landmark skipped"));
        return missing.isEmpty();
    }

    /**
     * Drops an exclusion zone whose structure set nothing ships, because the world would not load.
     */
    private Landmark exclusion(Landmark landmark, String where, List<String> problems) {
        Optional<ExclusionZone> zone = landmark.exclusionZone();
        if (zone.isEmpty() || structureSets.test(zone.get().otherSet())) return landmark;
        problems.add(
                where
                        + "exclusion zone ignored: no installed mod or Minecraft ships the structure set '"
                        + zone.get().otherSet()
                        + "'");
        return landmark.withoutExclusionZone();
    }

    /** Drops what an anchor asks for that this game does not have. */
    private Landmark anchor(Landmark landmark, String where, List<String> problems) {
        if (landmark.anchor().isEmpty()) return landmark;
        return landmark.withAnchor(
                anchors.apply(landmark.anchor(), warning -> problems.add(where + warning)));
    }

    /** The first position that is not inside a building of this size. */
    private static Optional<String> outside(Positions at, Point size) {
        Stream<String> anchor =
                at.anchor().stream()
                        .filter(point -> !within(point, size))
                        .map(point -> "the anchor is at " + describe(point, size));
        return Stream.concat(
                        Stream.concat(
                                outside("resident", at.residents(), size),
                                outside("loot", at.loot(), size)),
                        anchor)
                .findFirst();
    }

    /**
     * The anchor's place must be part of the template: where a template holds no block at all, the
     * ground stays and the landmark would count as destroyed at once.
     */
    private static Optional<String> hole(Positions at, Map<Point, String> blocks) {
        if (blocks.isEmpty()) return Optional.empty();
        return at.anchor()
                .filter(point -> !blocks.containsKey(point))
                .map(point -> "the template has no block where the anchor goes");
    }

    private static Stream<String> outside(
            String kind, Map<String, List<Point>> places, Point size) {
        return new TreeMap<>(places)
                .entrySet().stream()
                        .flatMap(entry ->
                                entry.getValue().stream()
                                        .filter(point -> !within(point, size))
                                        .map(point ->
                                                kind
                                                        + " '"
                                                        + entry.getKey()
                                                        + "' is at "
                                                        + describe(point, size)));
    }

    private static boolean within(Point point, Point size) {
        return point.x() < size.x() && point.y() < size.y() && point.z() < size.z();
    }

    private static String describe(Point point, Point size) {
        return "["
                + point.x()
                + ", "
                + point.y()
                + ", "
                + point.z()
                + "], outside its size "
                + size.x()
                + "x"
                + size.y()
                + "x"
                + size.z();
    }

    /** Every variant must be usable: leaving one out would change which buildings generate. */
    private Optional<LoadedLandmark> templates(
            Landmark landmark, String where, List<String> problems) {
        Map<String, byte[]> templates = new LinkedHashMap<>();
        Map<String, Set<String>> containers = new HashMap<>();
        for (Variant variant : landmark.variants()) {
            String template = variant.template();
            byte[] bytes;
            try {
                bytes = Files.readAllBytes(directory.resolve(TEMPLATES_FOLDER).resolve(template));
            } catch (IOException | RuntimeException unreadable) {
                problems.add(
                        where
                                + "cannot read template '"
                                + template
                                + "', put it in "
                                + TEMPLATES_FOLDER
                                + "/, landmark skipped ("
                                + unreadable
                                + ")");
                return Optional.empty();
            }
            TemplateCheck check = inspector.apply(bytes);
            if (check.problem().isPresent()) {
                problems.add(
                        where
                                + "template '"
                                + template
                                + "' cannot be used, landmark skipped: "
                                + check.problem().get());
                return Optional.empty();
            }
            check.warning()
                    .ifPresent(warning ->
                            problems.add(where + "template '" + template + "': " + warning));
            Optional<String> outside = outside(variant.at(), check.size());
            if (outside.isPresent()) {
                problems.add(
                        where
                                + "template '"
                                + template
                                + "': "
                                + outside.get()
                                + ", landmark skipped");
                return Optional.empty();
            }
            variant.at()
                    .loot()
                    .forEach((name, points) ->
                            points.forEach(point ->
                                    containers
                                            .computeIfAbsent(name, key -> new HashSet<>())
                                            .add(
                                                    check.blocks()
                                                            .getOrDefault(
                                                                    point, "minecraft:air"))));
            Optional<String> hole = hole(variant.at(), check.blocks());
            if (hole.isPresent()) {
                problems.add(
                        where
                                + "template '"
                                + template
                                + "': "
                                + hole.get()
                                + ", landmark skipped");
                return Optional.empty();
            }
            long placed = check.blocks().values().stream().filter(ANCHOR::equals).count();
            if (placed > 0)
                problems.add(
                        where
                                + "template '"
                                + template
                                + "' has a placed anchor block, which does nothing: give the position"
                                + " with \"anchor\": {\"at\": ...}");
            check.containers().keySet().stream()
                    .sorted()
                    .forEach(name ->
                            problems.add(
                                    where
                                            + "template '"
                                            + template
                                            + "' has a container named for loot '"
                                            + name
                                            + "', which does nothing: give its position with \"at\""));
            check.slots().stream()
                    .sorted()
                    .forEach(slot ->
                            problems.add(
                                    where
                                            + "template '"
                                            + template
                                            + "' has a marker for '"
                                            + slot
                                            + "', which does nothing: give the position with \"at\""));
            templates.put(template, bytes);
        }
        landmark.residents().keySet().stream()
                .filter(slot ->
                        landmark.variants().stream()
                                .noneMatch(variant -> variant.at().residents().containsKey(slot)))
                .sorted()
                .forEach(slot ->
                        problems.add(
                                where
                                        + "resident '"
                                        + slot
                                        + "' has no position, so nobody spawns: add \"at\""));
        landmark.loot().keySet().stream()
                .filter(name -> !containers.containsKey(name))
                .sorted()
                .forEach(name ->
                        problems.add(
                                where
                                        + "loot '"
                                        + name
                                        + "' has no position, so no container gets it: add \"at\""));
        if (!landmark.anchor().isEmpty()
                && landmark.variants().stream()
                        .noneMatch(variant -> variant.at().anchor().isPresent()))
            problems.add(
                    where + "the anchor has no position, so it cannot be destroyed: add \"at\"");
        return Optional.of(new LoadedLandmark(landmark, templates, containers));
    }
}
