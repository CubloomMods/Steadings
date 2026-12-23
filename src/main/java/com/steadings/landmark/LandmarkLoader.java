package com.steadings.landmark;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Reads landmarks/*.json and their templates from the config folder. A broken landmark is left out and reported; the others load. */
public final class LandmarkLoader {
    static final String LANDMARKS = "landmarks";
    static final String TEMPLATES = "templates";
    private static final String EXTENSION = ".json";

    private final Path directory;
    private final LandmarkParser parser;
    private final Function<byte[], TemplateCheck> inspector;

    private final Predicate<String> structureSets;

    /** @param structureSets whether a structure set is certain to exist in any world */
    public LandmarkLoader(Path directory, LandmarkParser parser, Function<byte[], TemplateCheck> inspector,
                          Predicate<String> structureSets) {
        this.directory = directory;
        this.parser = parser;
        this.inspector = inspector;
        this.structureSets = structureSets;
    }

    public LandmarkSnapshot load() {
        List<LoadedLandmark> landmarks = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        try {
            ExampleLandmark.writeIfAbsent(directory);
        } catch (IOException failed) {
            problems.add("could not write the example landmark into " + directory + " (" + failed + ")");
        }
        List<Path> files = List.of();
        try (Stream<Path> listed = Files.list(directory.resolve(LANDMARKS))) {
            files = listed.filter(file -> file.getFileName().toString().endsWith(EXTENSION)).sorted().toList();
        } catch (IOException failed) {
            problems.add("could not list " + directory.resolve(LANDMARKS) + " (" + failed + ")");
        }
        files.forEach(file -> load(file, landmarks, problems));
        return new LandmarkSnapshot(landmarks, problems);
    }

    private void load(Path file, List<LoadedLandmark> landmarks, List<String> problems) {
        String name = file.getFileName().toString();
        String where = LANDMARKS + "/" + name + ": ";
        JsonObject root;
        try {
            root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException unreadable) {
            problems.add(where + "not a readable JSON object, landmark skipped (" + unreadable.getMessage() + ")");
            return;
        }
        ParsedLandmark parsed = parser.parse(name.substring(0, name.length() - EXTENSION.length()), root);
        parsed.problems().forEach(problem -> problems.add(where + problem));
        if (parsed.landmark().isEmpty()) {
            problems.add(where + "landmark skipped");
        } else if (parsed.landmark().get().enabled()) {
            template(exclusion(parsed.landmark().get(), where, problems), where, problems).ifPresent(landmarks::add);
        }
    }

    private Landmark exclusion(Landmark landmark, String where, List<String> problems) {
        Optional<ExclusionZone> zone = landmark.exclusionZone();
        if (zone.isEmpty() || structureSets.test(zone.get().otherSet())) return landmark;
        problems.add(where + "exclusion zone ignored: no installed mod or Minecraft ships the structure set '" + zone.get().otherSet() + "'");
        return landmark.withoutExclusionZone();
    }

    private Optional<LoadedLandmark> template(Landmark landmark, String where, List<String> problems) {
        Path templates = directory.resolve(TEMPLATES).toAbsolutePath().normalize();
        byte[] bytes;
        try {
            Path file = templates.resolve(landmark.template()).normalize();
            if (!file.startsWith(templates)) throw new IOException("it is outside the templates folder");
            bytes = Files.readAllBytes(file);
        } catch (IOException | RuntimeException unreadable) {
            problems.add(where + "cannot read template '" + landmark.template() + "', landmark skipped (" + unreadable + ")");
            return Optional.empty();
        }
        TemplateCheck check = inspector.apply(bytes);
        if (check.problem().isPresent()) {
            problems.add(where + "template '" + landmark.template() + "' cannot be used, landmark skipped: " + check.problem().get());
            return Optional.empty();
        }
        check.warning().ifPresent(warning -> problems.add(where + "template '" + landmark.template() + "': " + warning));
        landmark.residents().keySet().stream().filter(slot -> !check.slots().contains(slot)).sorted()
                .forEach(slot -> problems.add(where + "the template has no marker for resident slot '" + slot + "'"));
        return Optional.of(new LoadedLandmark(landmark, bytes));
    }
}
