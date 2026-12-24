package com.steadings.features.world.integration;

import com.steadings.Steadings;
import com.steadings.features.landmark.domain.Landmark;
import com.steadings.features.landmark.integration.LandmarkPackResources;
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
                    check(loaded.landmark(), biomes);
                    LootStartupCheck.check(server, loaded);
                });
    }

    /** Warns about the biomes and entities of one landmark that this world does not have. */
    private static void check(Landmark landmark, Registry<Biome> biomes) {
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
                Steadings.LOG.warn(
                        "Landmark '{}': there is no biome or tag '{}'", landmark.id(), biome);
        }
        landmark.residents()
                .forEach((slot, resident) -> {
                    if (!BuiltInRegistries.ENTITY_TYPE.containsKey(
                            ResourceLocation.parse(resident.entity()))) {
                        Steadings.LOG.warn(
                                "Landmark '{}', resident '{}': there is no entity '{}' (is its mod installed?)",
                                landmark.id(),
                                slot,
                                resident.entity());
                    }
                });
    }
}
