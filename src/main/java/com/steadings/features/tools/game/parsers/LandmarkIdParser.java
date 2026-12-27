package com.steadings.features.tools.game.parsers;

import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.landmark.generation.game.structures.LandmarkStructure;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/** The landmark ids the commands accept. */
public final class LandmarkIdParser {
    /** No instances: only static members. */
    private LandmarkIdParser() {}

    /** The Steadings landmarks the world has, by name. */
    public static List<ResourceLocation> in(ServerLevel level) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).entrySet().stream()
                .filter(entry -> entry.getValue() instanceof LandmarkStructure)
                .map(entry -> entry.getKey().location())
                .sorted(Comparator.comparing(ResourceLocation::toString))
                .toList();
    }

    /** A typed id; one without a namespace reads as Minecraft's, so it means a Steadings one. */
    public static ResourceLocation meant(ResourceLocation given) {
        return given.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)
                ? ResourceLocation.fromNamespaceAndPath(MOD_ID, given.getPath())
                : given;
    }
}
