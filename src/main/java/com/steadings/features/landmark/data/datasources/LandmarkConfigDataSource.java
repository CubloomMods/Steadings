package com.steadings.features.landmark.data.datasources;

import static com.steadings.core.constants.Constants.Landmark.AIR;
import static com.steadings.core.constants.Constants.Landmark.JSON_EXTENSION;
import static com.steadings.core.constants.Constants.Landmark.LANDMARKS_FOLDER;
import static com.steadings.core.constants.Constants.Landmark.LOOT_TABLES_FOLDER;
import static com.steadings.core.constants.Constants.Landmark.TEMPLATES_FOLDER;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.landmark.data.dtos.ParsedLandmarkDto;
import com.steadings.features.landmark.data.parsers.LandmarkParser;
import com.steadings.features.landmark.domain.entities.ExclusionZoneEntity;
import com.steadings.features.landmark.domain.entities.LandmarkEntity;
import com.steadings.features.landmark.domain.entities.LandmarkSnapshotEntity;
import com.steadings.features.landmark.domain.entities.LoadedLandmarkEntity;
import com.steadings.features.landmark.domain.entities.TemplateCheckEntity;
import com.steadings.features.landmark.domain.entities.VariantEntity;
import com.steadings.features.loot.data.datasources.LootTableDataSource;
import com.steadings.features.loot.domain.parsers.LootTableIdParser;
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
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Reads landmarks/*.json, their templates and the loot tables from the config folder. A broken
 * landmark is left out and reported; the others load.
 */
public final class LandmarkConfigDataSource {

    /** The config folder that is read. */
    private final Path directory;

    /** Reads and checks one landmark file. */
    private final LandmarkParser parser;

    /** Looks into the bytes of a template. */
    private final Function<byte[], TemplateCheckEntity> inspector;

    /** Whether a structure set is certain to exist in any world. */
    private final Predicate<String> structureSets;

    /** Drops the anchor settings this game cannot show, saying which. */
    private final BiFunction<AnchorSettingsEntity, Consumer<String>, AnchorSettingsEntity> anchors;

    /**
     * Reads with game checks: template contents, certain structure sets and what an anchor may ask.
     */
    public LandmarkConfigDataSource(
            Path directory,
            LandmarkParser parser,
            Function<byte[], TemplateCheckEntity> inspector,
            Predicate<String> structureSets,
            BiFunction<AnchorSettingsEntity, Consumer<String>, AnchorSettingsEntity> anchors) {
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
    public LandmarkSnapshotEntity load() {
        List<LoadedLandmarkEntity> landmarks = new ArrayList<>();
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
        Map<String, byte[]> lootTables = LootTableDataSource.read(directory, problems);
        files.forEach(file -> load(file, lootTables.keySet(), landmarks, problems));
        return new LandmarkSnapshotEntity(landmarks, lootTables, problems);
    }

    /** Reads one landmark file and its templates, adding what is wrong to the problems. */
    private void load(
            Path file,
            Set<String> lootTables,
            List<LoadedLandmarkEntity> landmarks,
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
        ParsedLandmarkDto parsed =
                parser.parse(name.substring(0, name.length() - JSON_EXTENSION.length()), root);
        parsed.problems().forEach(problem -> problems.add(where + problem));
        if (parsed.landmark().isEmpty()) {
            problems.add(where + "landmark skipped");
        } else if (parsed.landmark().get().enabled()
                && ownTablesExist(parsed.landmark().get(), lootTables, where, problems)) {
            LandmarkEntity usable =
                    anchor(exclusion(parsed.landmark().get(), where, problems), where, problems);
            templates(usable, where, problems).ifPresent(landmarks::add);
        }
    }

    /**
     * A table of the creator's own that cannot be used would leave a reward empty, so the landmark
     * does not generate without it.
     */
    private static boolean ownTablesExist(
            LandmarkEntity landmark, Set<String> lootTables, String where, List<String> problems) {
        List<String> missing =
                Stream.concat(landmark.loot().values().stream(), landmark.anchor().drops().stream())
                        .filter(table ->
                                LootTableIdParser.localPath(table)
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
    private LandmarkEntity exclusion(LandmarkEntity landmark, String where, List<String> problems) {
        Optional<ExclusionZoneEntity> zone = landmark.exclusionZone();
        if (zone.isEmpty() || structureSets.test(zone.get().otherSet())) return landmark;
        problems.add(
                where
                        + "exclusion zone ignored: no installed mod or Minecraft ships the structure set '"
                        + zone.get().otherSet()
                        + "'");
        return landmark.withoutExclusionZone();
    }

    /** Drops what an anchor asks for that this game does not have. */
    private LandmarkEntity anchor(LandmarkEntity landmark, String where, List<String> problems) {
        if (landmark.anchor().isEmpty()) return landmark;
        return landmark.withAnchor(
                anchors.apply(landmark.anchor(), warning -> problems.add(where + warning)));
    }

    /** Every variant must be usable: leaving one out would change which buildings generate. */
    private Optional<LoadedLandmarkEntity> templates(
            LandmarkEntity landmark, String where, List<String> problems) {
        Map<String, byte[]> templates = new LinkedHashMap<>();
        Map<String, Set<String>> containers = new HashMap<>();
        for (VariantEntity variant : landmark.variants()) {
            // An installed template can only be read once a server has its files.
            if (variant.installed()) continue;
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
            TemplateCheckEntity check = inspector.apply(bytes);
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
            Optional<String> misplaced =
                    variant.at()
                            .problem(check.size(), check.blocks().keySet())
                            .or(() -> check.keepProblem(landmark.anchor(), variant.at().anchor()));
            if (misplaced.isPresent()) {
                problems.add(
                        where
                                + "template '"
                                + template
                                + "': "
                                + misplaced.get()
                                + ", landmark skipped");
                return Optional.empty();
            }
            variant.at()
                    .loot()
                    .forEach((name, points) ->
                            points.forEach(point ->
                                    containers
                                            .computeIfAbsent(name, key -> new HashSet<>())
                                            .add(check.blocks().getOrDefault(point, AIR))));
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
                .filter(name ->
                        landmark.variants().stream()
                                .noneMatch(variant -> variant.at().loot().containsKey(name)))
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
        return Optional.of(new LoadedLandmarkEntity(landmark, templates, containers));
    }
}
