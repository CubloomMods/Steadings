package com.steadings.resident;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.steadings.Steadings;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/steadings/residents.json: parsed once and again whenever it changes on disk. A sample file is written when it is missing. */
final class ResidentsFile {
    private static final Gson GSON = new Gson();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve(Steadings.MOD_ID).resolve("residents.json");

    private static ResidentsConfig value = ResidentsConfig.parse(new JsonObject());
    private static long stamp = Long.MIN_VALUE;

    private ResidentsFile() {}

    static synchronized ResidentsConfig current() {
        try {
            if (!Files.exists(FILE)) {
                Files.createDirectories(FILE.getParent());
                Files.writeString(FILE, ResidentsConfig.SAMPLE, StandardCharsets.UTF_8);
            }
            long modified = Files.getLastModifiedTime(FILE).toMillis();
            if (modified != stamp) {
                try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                    value = ResidentsConfig.parse(GSON.fromJson(reader, JsonObject.class));
                }
                stamp = modified;
                Steadings.LOG.info("Loaded residents.json: {} slot(s) configured", value.residents().size());
                value.problems().forEach(problem -> Steadings.LOG.warn("residents.json: {}", problem));
            }
        } catch (IOException | RuntimeException ex) {
            Steadings.LOG.error("Could not read {}; keeping previous values", FILE, ex);
        }
        return value;
    }
}
