package com.steadings.landmark;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** On the first start, puts the disabled Training Hall into the config folder for a creator to read, enable or delete. */
final class ExampleLandmark {
    private static final String RESOURCES = "/examples/";
    private static final String NAME = "training_hall";

    private ExampleLandmark() {}

    static void writeIfAbsent(Path directory) throws IOException {
        Path landmarks = directory.resolve(LandmarkLoader.LANDMARKS);
        if (Files.exists(landmarks)) return;
        Path templates = Files.createDirectories(directory.resolve(LandmarkLoader.TEMPLATES));
        copy(NAME + ".nbt", templates);
        copy(NAME + ".json", Files.createDirectories(landmarks));
    }

    private static void copy(String file, Path into) throws IOException {
        Path target = into.resolve(file);
        if (Files.exists(target)) return;
        try (InputStream source = ExampleLandmark.class.getResourceAsStream(RESOURCES + file)) {
            if (source == null) throw new IOException("missing from the mod jar: " + file);
            Files.copy(source, target);
        }
    }
}
