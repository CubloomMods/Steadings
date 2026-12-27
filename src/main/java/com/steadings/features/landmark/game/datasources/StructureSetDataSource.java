package com.steadings.features.landmark.game.datasources;

import static com.steadings.core.constants.Constants.Log.LOG;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.neoforged.fml.ModList;

/**
 * Whether a structure set is certain to exist. A reference to a missing one stops the world from
 * loading, and the sets of the world being loaded are not known yet, so only those shipped by
 * Minecraft or by an installed mod under its own id count.
 */
public final class StructureSetDataSource {
    /** No instances: only static members. */
    private StructureSetDataSource() {}

    /** Whether the structure set comes with Minecraft or an installed mod. */
    public static boolean isShipped(String id) {
        ResourceLocation set = ResourceLocation.parse(id);
        String file = "worldgen/structure_set/" + set.getPath() + ".json";
        if (set.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)) {
            return ServerPacksSource.createVanillaPackSource()
                            .getResource(
                                    PackType.SERVER_DATA,
                                    ResourceLocation.withDefaultNamespace(file))
                    != null;
        }
        var mod = ModList.get().getModFileById(set.getNamespace());
        if (mod == null) return false;
        Path shipped =
                mod.getFile()
                        .findResource(
                                "data",
                                set.getNamespace(),
                                "worldgen",
                                "structure_set",
                                set.getPath() + ".json");
        return Files.isRegularFile(shipped) && !isConditional(shipped);
    }

    /** A file with load conditions may be skipped by NeoForge, so it is not certain. */
    private static boolean isConditional(Path file) {
        try {
            return Files.readString(file).contains("neoforge:conditions");
        } catch (IOException unreadable) {
            LOG.warn("Could not read {}, so it is treated as conditional", file, unreadable);
            return true;
        }
    }
}
