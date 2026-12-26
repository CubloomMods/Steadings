package com.steadings.features.world.integration;

import com.steadings.Steadings;
import com.steadings.features.landmark.domain.Landmark;
import com.steadings.features.landmark.domain.TemplateReport;
import com.steadings.features.landmark.integration.LandmarkPackResources;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Names the biomes, entities and loot that only the loaded world's registries can show to be
 * missing or unusable.
 */
public final class LandmarkStartupCheck {
    /** No instances: only static members. */
    private LandmarkStartupCheck() {}

    /** Warns about biomes, entities and loot that the loaded world does not have. */
    public static void check(MinecraftServer server) {
        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        server.getResourceManager()
                .listPacks()
                .filter(LandmarkPackResources.class::isInstance)
                .flatMap(pack -> ((LandmarkPackResources) pack).snapshot().stream())
                .flatMap(snapshot -> snapshot.landmarks().stream())
                .forEach(loaded -> {
                    missing(loaded.landmark(), biomes)
                            .forEach(problem -> Steadings.LOG.warn("{}", problem));
                    LootStartupCheck.check(server, loaded);
                    TemplateReport report = InstalledTemplates.check(server, loaded);
                    report.warnings().forEach(warning -> Steadings.LOG.warn("{}", warning));
                    report.fatal()
                            .forEach(problem ->
                                    Steadings.LOG.error("{}, so it will not generate", problem));
                    LootStartupCheck.containers(loaded.landmark().id(), report.containers());
                    if (!report.fatal().isEmpty())
                        LootStartupCheck.suspend(server, loaded.landmark().id());
                });
    }

    /** The biomes and entities one landmark names that this world does not have. */
    public static List<String> missing(Landmark landmark, Registry<Biome> biomes) {
        List<String> missing = new ArrayList<>();
        for (String biome : landmark.biomes()) {
            boolean known =
                    biome.startsWith("#")
                            ? biomes.getTag(
                                            TagKey.create(
                                                    Registries.BIOME,
                                                    ResourceLocation.parse(biome.substring(1))))
                                    .isPresent()
                            : biomes.containsKey(ResourceLocation.parse(biome));
            if (!known)
                missing.add(
                        "Landmark '"
                                + landmark.id()
                                + "': there is no biome or tag '"
                                + biome
                                + "'");
        }
        landmark.residents().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    String entity = entry.getValue().entity();
                    if (!BuiltInRegistries.ENTITY_TYPE.containsKey(
                            ResourceLocation.parse(entity))) {
                        missing.add(
                                "Landmark '"
                                        + landmark.id()
                                        + "', resident '"
                                        + entry.getKey()
                                        + "': there is no entity '"
                                        + entity
                                        + "' (is its mod installed?)");
                    }
                });
        return missing;
    }
}
