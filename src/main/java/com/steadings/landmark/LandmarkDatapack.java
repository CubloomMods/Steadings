package com.steadings.landmark;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.steadings.resident.CombatMode;
import com.steadings.resident.Resident;
import com.steadings.resident.ResidentPolicy;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Turns landmarks into the files of an ordinary datapack, in Minecraft's own world generation format. */
public final class LandmarkDatapack {
    private static final Gson GSON = new Gson();

    private LandmarkDatapack() {}

    /** @return file contents by their path under data/&lt;namespace&gt;/ */
    public static Map<String, byte[]> files(String namespace, LandmarkSnapshot snapshot) {
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (LoadedLandmark loaded : snapshot.landmarks()) {
            Landmark landmark = loaded.landmark();
            String id = landmark.id();
            files.put("structure/" + id + ".nbt", loaded.template());
            files.put("tags/worldgen/biome/landmark/" + id + ".json", json(biomeTag(landmark)));
            files.put("worldgen/template_pool/" + id + "/start.json", json(pool(namespace, landmark)));
            files.put("worldgen/structure/" + id + ".json", json(structure(namespace, landmark)));
            files.put("worldgen/structure_set/" + id + ".json", json(set(namespace, landmark)));
        }
        return files;
    }

    private static byte[] json(JsonObject object) {
        return GSON.toJson(object).getBytes(StandardCharsets.UTF_8);
    }

    /** Every entry is optional, so a biome of an absent mod is left out instead of stopping the world from loading. */
    private static JsonObject biomeTag(Landmark landmark) {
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

    private static JsonObject pool(String namespace, Landmark landmark) {
        JsonObject residents = new JsonObject();
        new TreeMap<>(landmark.residents()).forEach((slot, resident) -> residents.add(slot, resident(resident)));
        JsonObject element = new JsonObject();
        element.addProperty("element_type", namespace + ":resident_element");
        element.addProperty("location", namespace + ":" + landmark.id());
        element.addProperty("processors", "minecraft:empty");
        element.addProperty("projection", "rigid");
        element.add("residents", residents);
        JsonObject weighted = new JsonObject();
        weighted.addProperty("weight", 1);
        weighted.add("element", element);
        JsonArray elements = new JsonArray();
        elements.add(weighted);
        JsonObject pool = new JsonObject();
        pool.addProperty("fallback", "minecraft:empty");
        pool.add("elements", elements);
        return pool;
    }

    private static JsonObject resident(Resident resident) {
        JsonObject object = new JsonObject();
        object.addProperty("entity", resident.entity());
        resident.nbt().ifPresent(nbt -> object.addProperty("nbt", nbt));
        resident.respawnSeconds().ifPresent(seconds -> object.addProperty("respawnSeconds", seconds));
        policy(resident.policy(), object);
        return object;
    }

    /** Only what differs from native behaviour. */
    private static void policy(ResidentPolicy policy, JsonObject resident) {
        if (policy.combat() != CombatMode.NATIVE) resident.addProperty("combat", name(policy.combat()));
        policy.homeRadius().ifPresent(radius -> resident.addProperty("homeRadius", radius));
        if (!policy.protectFrom().isEmpty()) {
            JsonArray protections = new JsonArray();
            policy.protectFrom().stream().sorted().forEach(protection -> protections.add(name(protection)));
            resident.add("protectFrom", protections);
        }
        if (!policy.dropLoot()) resident.addProperty("dropLoot", false);
    }

    private static String name(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    private static JsonObject structure(String namespace, Landmark landmark) {
        JsonObject height = new JsonObject();
        height.addProperty("absolute", landmark.yOffset());
        JsonObject structure = new JsonObject();
        structure.addProperty("type", "minecraft:jigsaw");
        structure.addProperty("biomes", "#" + namespace + ":landmark/" + landmark.id());
        structure.addProperty("step", "surface_structures");
        structure.add("spawn_overrides", new JsonObject());
        structure.addProperty("terrain_adaptation", name(landmark.terrainAdaptation()));
        structure.addProperty("start_pool", namespace + ":" + landmark.id() + "/start");
        structure.addProperty("size", 1);
        structure.add("start_height", height);
        if (landmark.heightmap() != SurfaceHeightmap.NONE) {
            structure.addProperty("project_start_to_heightmap", landmark.heightmap().name());
        }
        structure.addProperty("max_distance_from_center", 80);
        structure.addProperty("use_expansion_hack", false);
        return structure;
    }

    private static JsonObject set(String namespace, Landmark landmark) {
        JsonObject entry = new JsonObject();
        entry.addProperty("structure", namespace + ":" + landmark.id());
        entry.addProperty("weight", 1);
        JsonArray structures = new JsonArray();
        structures.add(entry);
        JsonObject placement = new JsonObject();
        placement.addProperty("type", "minecraft:random_spread");
        placement.addProperty("spacing", landmark.spacing());
        placement.addProperty("separation", landmark.separation());
        placement.addProperty("salt", landmark.salt());
        placement.addProperty("frequency", landmark.frequency());
        landmark.exclusionZone().ifPresent(zone -> {
            JsonObject exclusion = new JsonObject();
            exclusion.addProperty("other_set", zone.otherSet());
            exclusion.addProperty("chunk_count", zone.chunkCount());
            placement.add("exclusion_zone", exclusion);
        });
        JsonObject set = new JsonObject();
        set.add("structures", structures);
        set.add("placement", placement);
        return set;
    }
}
