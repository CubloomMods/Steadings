package com.steadings.features.landmark.integration;

import static com.steadings.core.constants.LootConstants.LOOT_MARKER_PREFIX;
import static com.steadings.core.constants.ModConstants.MOD_ID;

import com.steadings.Steadings;
import com.steadings.features.generation.LandmarkStructure;
import com.steadings.features.landmark.domain.Landmark;
import com.steadings.features.landmark.domain.LoadedLandmark;
import com.steadings.features.loot.LootContainers;
import com.steadings.features.loot.LootMarkers;
import com.steadings.features.loot.LootTableIds;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * What only the loaded game can say about a landmark's loot. It runs before any chunk generates, so
 * a landmark whose own loot table Minecraft did not accept is still kept from generating. A table
 * of another mod that is missing is only reported.
 */
final class LootStartupCheck {
    private LootStartupCheck() {}

    /**
     * Checks one landmark's loot against the loaded game, and keeps it from generating when its own
     * table is rejected.
     */
    static void check(MinecraftServer server, LoadedLandmark loaded) {
        Landmark landmark = loaded.landmark();
        String where = "Landmark '" + landmark.id() + "'";
        new TreeMap<>(loaded.containers())
                .forEach((name, blocks) -> container(where, landmark.loot(), name, blocks));
        new TreeMap<>(landmark.loot())
                .forEach((name, table) ->
                        table(
                                server,
                                landmark.id(),
                                where,
                                table,
                                "'" + LOOT_MARKER_PREFIX + name + "' stays empty"));
        landmark.anchor()
                .drops()
                .ifPresent(table ->
                        table(server, landmark.id(), where, table, "the anchor drops nothing"));
    }

    /**
     * @param withoutIt what happens without a table of another mod
     */
    private static void table(
            MinecraftServer server, String id, String where, String table, String withoutIt) {
        ResourceKey<LootTable> key =
                ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(table));
        if (LootTableIds.localPath(table).isPresent()) {
            // Empty stands for a table that failed to parse, or that its conditions or another mod
            // switched off.
            if (server.reloadableRegistries().getLootTable(key) != LootTable.EMPTY) return;
            Steadings.LOG.error(
                    "{}: Minecraft did not load the loot table '{}' (see the error above), so it will not generate",
                    where,
                    table);
            suspend(server, id);
        } else if (!server.reloadableRegistries()
                .getKeys(Registries.LOOT_TABLE)
                .contains(key.location())) {
            Steadings.LOG.warn(
                    "{}: there is no loot table '{}' (is its mod installed?); {}",
                    where,
                    table,
                    withoutIt);
        }
    }

    /** Checks that a marked container has a loot entry and can take one. */
    private static void container(
            String where, Map<String, String> loot, String name, Set<String> blocks) {
        if (!loot.containsKey(name)) {
            if (LootMarkers.validName(name)) {
                Steadings.LOG.warn(
                        "{}: a container is named '{}{}' but \"loot\" has no '{}'; it is left as built",
                        where,
                        LOOT_MARKER_PREFIX,
                        name,
                        name);
            }
            return;
        }
        // A template can name a block that does not exist here, or no resource at all; neither may
        // stop the server.
        blocks.stream()
                .sorted()
                .filter(block -> !LootContainers.takesLoot(block(block).defaultBlockState()))
                .forEach(block ->
                        Steadings.LOG.warn(
                                "{}: '{}{}' is on {}, which cannot take a loot table; it is left as built",
                                where,
                                LOOT_MARKER_PREFIX,
                                name,
                                block));
    }

    /** The block with an id, or air when the id cannot be read. */
    private static Block block(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(parsed);
    }

    /** Keeps a landmark from generating in this world. */
    private static void suspend(MinecraftServer server, String id) {
        if (server.registryAccess()
                        .registryOrThrow(Registries.STRUCTURE)
                        .get(ResourceLocation.fromNamespaceAndPath(MOD_ID, id))
                instanceof LandmarkStructure structure) {
            structure.suspend();
        }
    }
}
