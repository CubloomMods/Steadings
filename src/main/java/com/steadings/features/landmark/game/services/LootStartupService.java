package com.steadings.features.landmark.game.services;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.landmark.domain.entities.LandmarkEntity;
import com.steadings.features.landmark.domain.entities.LoadedLandmarkEntity;
import com.steadings.features.landmark.generation.game.structures.LandmarkStructure;
import com.steadings.features.loot.domain.parsers.LootTableIdParser;
import com.steadings.features.loot.game.calculators.LootContainerCalculator;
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
public final class LootStartupService {
    /** No instances: only static members. */
    private LootStartupService() {}

    /**
     * Checks one landmark's loot against the loaded game, and keeps it from generating when its own
     * table is rejected.
     */
    public static void check(MinecraftServer server, LoadedLandmarkEntity loaded) {
        LandmarkEntity landmark = loaded.landmark();
        String where = "Landmark '" + landmark.id() + "'";
        containers(landmark.id(), loaded.containers());
        new TreeMap<>(landmark.loot())
                .forEach((name, table) ->
                        table(
                                server,
                                landmark.id(),
                                where,
                                table,
                                "the containers of '" + name + "' stay empty"));
        landmark.anchor()
                .drops()
                .ifPresent(table ->
                        table(server, landmark.id(), where, table, "the anchor drops nothing"));
    }

    /** Checks the blocks at each loot name's positions. */
    public static void containers(String id, Map<String, Set<String>> byName) {
        new TreeMap<>(byName)
                .forEach((name, blocks) -> container("Landmark '" + id + "'", name, blocks));
    }

    /** Warns about one loot table that does not exist, saying what happens without it. */
    private static void table(
            MinecraftServer server, String id, String where, String table, String withoutIt) {
        ResourceKey<LootTable> key =
                ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(table));
        if (LootTableIdParser.localPath(table).isPresent()) {
            // Empty stands for a table that failed to parse, or that its conditions or another mod
            // switched off.
            if (server.reloadableRegistries().getLootTable(key) != LootTable.EMPTY) return;
            LOG.error(
                    "{}: Minecraft did not load the loot table '{}' (see the error above), so it will not generate",
                    where,
                    table);
            suspend(server, id);
        } else if (!server.reloadableRegistries()
                .getKeys(Registries.LOOT_TABLE)
                .contains(key.location())) {
            LOG.warn(
                    "{}: there is no loot table '{}' (is its mod installed?); {}",
                    where,
                    table,
                    withoutIt);
        }
    }

    /** Checks that every block at a loot position can take a loot table. */
    private static void container(String where, String name, Set<String> blocks) {
        // A template can name a block that does not exist here, or no resource at all; neither may
        // stop the server.
        blocks.stream()
                .sorted()
                .filter(block ->
                        !LootContainerCalculator.takesLoot(block(block).defaultBlockState()))
                .forEach(block ->
                        LOG.warn(
                                "{}: a position of loot '{}' is {}, which cannot take a loot table",
                                where,
                                name,
                                block));
    }

    /** The block with an id, or air when the id cannot be read. */
    private static Block block(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(parsed);
    }

    /** Keeps a landmark from generating in this world. */
    public static void suspend(MinecraftServer server, String id) {
        if (server.registryAccess()
                        .registryOrThrow(Registries.STRUCTURE)
                        .get(ResourceLocation.fromNamespaceAndPath(MOD_ID, id))
                instanceof LandmarkStructure structure) {
            structure.suspend();
        }
    }
}
