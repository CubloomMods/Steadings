package com.steadings.features.landmark.data.mappers;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.steadings.core.constants.Enums.BuildingRotation;
import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.PlaceOn;
import com.steadings.core.constants.Enums.TerrainShaping;
import com.steadings.features.anchor.data.formatters.AnchorSettingsFormatter;
import com.steadings.features.landmark.data.dtos.PackFoldersDto;
import com.steadings.features.landmark.domain.entities.ClearEntity;
import com.steadings.features.landmark.domain.entities.FoundationEntity;
import com.steadings.features.landmark.domain.entities.KeepOutEntity;
import com.steadings.features.landmark.domain.entities.LandmarkEntity;
import com.steadings.features.landmark.domain.entities.LandmarkSnapshotEntity;
import com.steadings.features.landmark.domain.entities.LoadedLandmarkEntity;
import com.steadings.features.landmark.domain.entities.VariantEntity;
import com.steadings.features.resident.domain.entities.MannerEntity;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentPolicyEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Turns landmarks into the files of an ordinary datapack, in Minecraft's own world generation
 * format.
 */
public final class LandmarkDatapackMapper {
    /** Writes the JSON of the generated files. */
    private static final Gson GSON = new Gson();

    /** No instances: only static members. */
    private LandmarkDatapackMapper() {}

    /** The datapack files of the loaded landmarks, by path under the namespace's data folder. */
    public static Map<String, byte[]> files(
            String namespace, LandmarkSnapshotEntity snapshot, PackFoldersDto folders) {
        Map<String, byte[]> files = new LinkedHashMap<>();
        // The game's folder names, whatever the config folders are called.
        snapshot.lootTables()
                .forEach((path, bytes) ->
                        files.put(folders.lootTables() + "/" + path + ".json", bytes));
        for (LoadedLandmarkEntity loaded : snapshot.landmarks()) {
            LandmarkEntity landmark = loaded.landmark();
            String id = landmark.id();
            loaded.templates()
                    .forEach((template, bytes) ->
                            files.put(folders.structures() + "/" + id + "/" + template, bytes));
            files.put("tags/worldgen/biome/landmark/" + id + ".json", json(biomeTag(landmark)));
            files.put("worldgen/structure/" + id + ".json", json(structure(namespace, landmark)));
            files.put("worldgen/structure_set/" + id + ".json", json(set(namespace, landmark)));
        }
        return files;
    }

    /** A JSON object as file bytes. */
    private static byte[] json(JsonObject object) {
        return GSON.toJson(object).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Every entry is optional, so a biome of an absent mod is left out instead of stopping the
     * world from loading.
     */
    private static JsonObject biomeTag(LandmarkEntity landmark) {
        JsonArray values = new JsonArray();
        for (String biome : landmark.biomes()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", biome);
            entry.addProperty("required", false);
            values.add(entry);
        }
        JsonObject tag = new JsonObject();
        tag.add("values", values);
        return tag;
    }

    /** Sorted, so that reordering them in the file does not change which one a place draws. */
    private static JsonArray variants(String namespace, LandmarkEntity landmark) {
        JsonArray variants = new JsonArray();
        for (VariantEntity variant :
                landmark.variants().stream()
                        .sorted(Comparator.comparing(VariantEntity::template))
                        .toList()) {
            JsonObject entry = new JsonObject();
            entry.addProperty(
                    "template",
                    variant.installed()
                            ? variant.template()
                            : namespace + ":" + landmark.id() + "/" + variant.name());
            entry.addProperty("weight", variant.weight());
            if (!variant.at().residents().isEmpty())
                entry.add("residents", positions(variant.at().residents()));
            if (!variant.at().loot().isEmpty()) entry.add("loot", positions(variant.at().loot()));
            variant.at().anchor().ifPresent(point -> entry.add("anchor", position(point)));
            variants.add(entry);
        }
        return variants;
    }

    /** Positions by name, sorted so that the file is the same each time. */
    private static JsonObject positions(Map<String, List<PointEntity>> places) {
        JsonObject object = new JsonObject();
        new TreeMap<>(places)
                .forEach((name, points) -> {
                    JsonArray list = new JsonArray();
                    points.forEach(point -> list.add(position(point)));
                    object.add(name, list);
                });
        return object;
    }

    /** A position as three numbers. */
    private static JsonArray position(PointEntity point) {
        JsonArray position = new JsonArray();
        position.add(point.x());
        position.add(point.y());
        position.add(point.z());
        return position;
    }

    /** A resident as the structure file writes it. */
    private static JsonObject resident(ResidentEntity resident) {
        JsonObject object = new JsonObject();
        object.addProperty("entity", resident.entity());
        resident.nbt().ifPresent(nbt -> object.addProperty("nbt", nbt));
        resident.respawnSeconds()
                .ifPresent(seconds -> object.addProperty("respawnSeconds", seconds));
        policy(resident.policy(), object);
        return object;
    }

    /** Only what differs from native behaviour. */
    private static void policy(ResidentPolicyEntity policy, JsonObject resident) {
        if (policy.combat() != CombatMode.NATIVE)
            resident.addProperty("combat", name(policy.combat()));
        policy.homeRadius().ifPresent(radius -> resident.addProperty("homeRadius", radius));
        if (!policy.protectFrom().isEmpty()) {
            JsonArray protections = new JsonArray();
            policy.protectFrom().stream()
                    .sorted()
                    .forEach(protection -> protections.add(name(protection)));
            resident.add("protectFrom", protections);
        }
        if (!policy.dropLoot()) resident.addProperty("dropLoot", false);
        manner(policy.manner(), resident);
    }

    /** Only what differs from the usual, with the names the saved form uses. */
    private static void manner(MannerEntity manner, JsonObject resident) {
        MannerEntity usual = MannerEntity.USUAL;
        if (manner.facing() != usual.facing())
            resident.addProperty("facing", name(manner.facing()));
        if (manner.homeSpeed() != usual.homeSpeed())
            resident.addProperty("homeSpeed", manner.homeSpeed());
        if (manner.chaseRange() != usual.chaseRange())
            resident.addProperty("chaseRange", manner.chaseRange());
        if (manner.fleeNear() != usual.fleeNear())
            resident.addProperty("fleeNear", manner.fleeNear());
        if (manner.fleeAway() != usual.fleeAway())
            resident.addProperty("fleeAway", manner.fleeAway());
        if (manner.fleeSpeed() != usual.fleeSpeed())
            resident.addProperty("fleeSpeed", manner.fleeSpeed());
    }

    /** The lower-case name a file uses for an enum value. */
    private static String name(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    /** A steadings:landmark structure: see LandmarkStructure, which reads these fields. */
    private static JsonObject structure(String namespace, LandmarkEntity landmark) {
        JsonObject structure = new JsonObject();
        structure.addProperty("type", namespace + ":landmark");
        structure.addProperty("biomes", "#" + namespace + ":landmark/" + landmark.id());
        structure.addProperty("step", name(landmark.building().step()));
        if (landmark.building().rotation() != BuildingRotation.RANDOM)
            structure.addProperty("quarter_turns", quarterTurns(landmark.building().rotation()));
        ClearEntity clear = landmark.building().clear();
        if (!clear.equals(ClearEntity.NONE)) {
            JsonObject distances = new JsonObject();
            distances.addProperty("above", clear.above());
            distances.addProperty("below", clear.below());
            distances.addProperty("sides", clear.sides());
            structure.add("clear", distances);
        }
        KeepOutEntity keepOut = landmark.building().keepOut();
        if (!keepOut.equals(KeepOutEntity.DEFAULT)) structure.add("keep_out", keepOut(keepOut));
        FoundationEntity foundation = landmark.building().foundation();
        if (!foundation.equals(FoundationEntity.DEFAULT))
            structure.add("foundation", foundation(foundation));
        structure.add("spawn_overrides", new JsonObject());
        structure.addProperty("terrain_adaptation", adaptation(landmark.terrain()));
        structure.add("variants", variants(namespace, landmark));
        JsonObject residents = new JsonObject();
        new TreeMap<>(landmark.residents())
                .forEach((slot, resident) -> residents.add(slot, resident(resident)));
        structure.add("residents", residents);
        if (!landmark.loot().isEmpty()) {
            JsonObject loot = new JsonObject();
            new TreeMap<>(landmark.loot()).forEach(loot::addProperty);
            structure.add("loot", loot);
        }
        structure.addProperty("place_on", name(landmark.placeOn().surface()));
        if (landmark.placeOn().surface() == PlaceOn.FIXED)
            structure.addProperty("height", landmark.placeOn().height());
        if (!landmark.reactions().isEmpty())
            structure.addProperty("reactions", landmark.reactions().source());
        if (!landmark.anchor().isEmpty())
            structure.addProperty("anchor", AnchorSettingsFormatter.json(landmark.anchor()));
        landmark.noMonsterSpawns()
                .ifPresent(margin -> structure.addProperty("no_monster_spawns", margin));
        structure.addProperty("y_offset", landmark.yOffset());
        return structure;
    }

    /** What is kept out, with the kinds in one order whatever order the file had. */
    private static JsonObject keepOut(KeepOutEntity keepOut) {
        JsonObject written = new JsonObject();
        JsonArray kinds = new JsonArray();
        keepOut.kinds().stream().sorted().forEach(kind -> kinds.add(name(kind)));
        written.add("kinds", kinds);
        keepOut.margin().ifPresent(margin -> written.addProperty("margin", margin));
        return written;
    }

    /** A foundation that differs from the usual, whole. */
    private static JsonObject foundation(FoundationEntity foundation) {
        JsonObject written = new JsonObject();
        written.addProperty("style", name(foundation.style()));
        written.addProperty("depth", foundation.depth());
        written.addProperty("slope", foundation.slope());
        JsonArray blocks = new JsonArray();
        foundation.blocks().forEach(blocks::add);
        written.add("blocks", blocks);
        return written;
    }

    /** Minecraft's name for the way its terrain is shaped. */
    private static String adaptation(TerrainShaping terrain) {
        return switch (terrain) {
            case SMOOTH -> "beard_thin";
            case NONE -> "none";
            case BURY -> "bury";
        };
    }

    /** How many quarter turns clockwise put a building's front that way. */
    private static int quarterTurns(BuildingRotation rotation) {
        return switch (rotation) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            case NORTH, RANDOM -> 0;
        };
    }

    /** The structure set that places one landmark. */
    private static JsonObject set(String namespace, LandmarkEntity landmark) {
        JsonObject entry = new JsonObject();
        entry.addProperty("structure", namespace + ":" + landmark.id());
        entry.addProperty("weight", 1);
        JsonArray structures = new JsonArray();
        structures.add(entry);
        JsonObject placement = new JsonObject();
        placement.addProperty("type", "minecraft:random_spread");
        // One spot in each square of the grid, at least "spacing" chunks from the next square's,
        // so copies end up about one and a half times that apart.
        placement.addProperty("spacing", landmark.spacing() + landmark.spacing() / 2);
        placement.addProperty("separation", landmark.spacing() - 1);
        // From the id, so that landmarks with the same spacing are not offered the same chunks.
        placement.addProperty("salt", landmark.id().hashCode() & Integer.MAX_VALUE);
        JsonObject set = new JsonObject();
        set.add("structures", structures);
        set.add("placement", placement);
        return set;
    }
}
