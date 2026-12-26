package com.steadings.features.landmark.data;

import static com.steadings.core.constants.GenerationConstants.LAKE_MARGIN;
import static com.steadings.core.constants.GenerationConstants.MAX_LAKE_MARGIN;
import static com.steadings.core.constants.LandmarkConstants.ANY_TERRAIN;
import static com.steadings.core.constants.LandmarkConstants.DEFAULT_MAX_HEIGHT_DIFFERENCE;
import static com.steadings.core.constants.LandmarkConstants.DEFAULT_MIN_DISTANCE;
import static com.steadings.core.constants.LandmarkConstants.DEFAULT_SEPARATION;
import static com.steadings.core.constants.LandmarkConstants.DEFAULT_SPACING;
import static com.steadings.core.constants.LandmarkConstants.MAX_EXCLUSION_CHUNKS;
import static com.steadings.core.constants.LandmarkConstants.MAX_HEIGHT_DIFFERENCE;
import static com.steadings.core.constants.LandmarkConstants.MAX_HOME_RADIUS;
import static com.steadings.core.constants.LandmarkConstants.MAX_MIN_DISTANCE;
import static com.steadings.core.constants.LandmarkConstants.MAX_RESPAWN_SECONDS;
import static com.steadings.core.constants.LandmarkConstants.MAX_SPACING;
import static com.steadings.core.constants.LandmarkConstants.MAX_WEIGHT;
import static com.steadings.core.constants.LandmarkConstants.MAX_Y_OFFSET;
import static com.steadings.core.constants.LandmarkConstants.MIN_HOME_RADIUS;
import static com.steadings.core.constants.LandmarkConstants.TEMPLATE_EXTENSION;
import static com.steadings.core.constants.ResidentConstants.MAX_RANGE;
import static com.steadings.core.constants.ResidentConstants.MAX_SPEED;
import static com.steadings.core.constants.ResidentConstants.MIN_SPEED;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.steadings.core.constants.Enums.BuildingRotation;
import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.DecorationStep;
import com.steadings.core.constants.Enums.Protection;
import com.steadings.core.constants.Enums.SurfaceHeightmap;
import com.steadings.core.constants.Enums.TerrainAdaptation;
import com.steadings.core.errors.Failure;
import com.steadings.core.errors.FailureException;
import com.steadings.core.errors.InvalidFailure;
import com.steadings.features.anchor.data.AnchorSettingsParser;
import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.features.landmark.domain.Building;
import com.steadings.features.landmark.domain.ExclusionZone;
import com.steadings.features.landmark.domain.Landmark;
import com.steadings.features.landmark.domain.ParsedLandmark;
import com.steadings.features.landmark.domain.Positions;
import com.steadings.features.landmark.domain.Variant;
import com.steadings.features.loot.LootNames;
import com.steadings.features.reaction.data.ReactionParser;
import com.steadings.features.reaction.domain.Reactions;
import com.steadings.features.resident.domain.Manner;
import com.steadings.features.resident.domain.Resident;
import com.steadings.features.resident.domain.ResidentPolicy;
import com.steadings.features.resident.domain.SlotNames;
import com.steadings.shared.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Reads one landmark definition. A wrong value rejects the landmark, because Minecraft refuses to
 * load a world with invalid world generation; an unknown field or a protected NBT key is only
 * reported.
 */
public final class LandmarkParser {
    private static final Set<String> FIELDS =
            Set.of(
                    "enabled",
                    "template",
                    "variants",
                    "biomes",
                    "spacing",
                    "separation",
                    "salt",
                    "frequency",
                    "terrainAdaptation",
                    "heightmap",
                    "yOffset",
                    "maxHeightDifference",
                    "allowWater",
                    "minDistance",
                    "residents",
                    "loot",
                    "exclusionZone",
                    "reactions",
                    "anchor",
                    "rotation",
                    "step",
                    "lakeMargin");

    /** The fields of one entry of "variants". */
    private static final Set<String> VARIANT_FIELDS = Set.of("template", "weight", "at");

    /** The fields of a variant's "at". */
    private static final Set<String> AT_FIELDS = Set.of("residents", "loot", "anchor");

    /** The fields of one "loot" entry. */
    private static final Set<String> LOOT_FIELDS = Set.of("table", "at");

    private static final Set<String> EXCLUSION_ZONE_FIELDS = Set.of("otherSet", "chunkCount");
    private static final Set<String> RESIDENT_FIELDS =
            Set.of(
                    "entity",
                    "nbt",
                    "respawnSeconds",
                    "combat",
                    "homeRadius",
                    "protectFrom",
                    "dropLoot",
                    "at",
                    "facing",
                    "homeSpeed",
                    "chaseRange",
                    "flee");

    /** The fields of a resident's "flee". */
    private static final Set<String> FLEE_FIELDS = Set.of("near", "away", "speed");

    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");

    /**
     * A relative path of folders and an .nbt file that is also a resource path; no segment is "."
     * or "..".
     */
    private static final Pattern TEMPLATE =
            Pattern.compile("((?!\\.\\.?/)[a-z0-9_.-]+/)*[a-z0-9_.-]+\\.nbt");

    /** A "." or ".." folder, which must never reach the file system. */
    private static final Pattern DOT_SEGMENT = Pattern.compile("[:/]\\.\\.?(/|$)");

    private static final Pattern RESOURCE_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    private final Function<String, Set<String>> snbtKeys;

    /**
     * @param snbtKeys the top-level keys of an SNBT compound; throws IllegalArgumentException when
     *     the text is not one
     */
    public LandmarkParser(Function<String, Set<String>> snbtKeys) {
        this.snbtKeys = snbtKeys;
    }

    /** Whether a name is a safe relative path of an .nbt file in the templates folder. */
    public static boolean isTemplateFile(String name) {
        return TEMPLATE.matcher(name).matches();
    }

    /** Reads one landmark file. A wrong value rejects the landmark, and every problem is listed. */
    public ParsedLandmark parse(String id, JsonObject root) {
        List<String> problems = new ArrayList<>();
        if (!ID.matcher(id).matches()) {
            Failure failure =
                    new InvalidFailure(
                            "the file name may only use lower case letters, digits and underscores");
            return new ParsedLandmark(
                    Optional.empty(), List.of(failure.message()), Optional.of(failure));
        }
        try {
            unknownFields("", root, FIELDS, problems);
            int spacing = integer(root, "spacing", DEFAULT_SPACING, 1, MAX_SPACING);
            int separation = integer(root, "separation", DEFAULT_SEPARATION, 0, MAX_SPACING);
            if (separation >= spacing) {
                throw FailureException.invalid(
                        "\"separation\" ("
                                + separation
                                + ") must be smaller than \"spacing\" ("
                                + spacing
                                + ")");
            }
            SurfaceHeightmap heightmap =
                    option(root, "heightmap", SurfaceHeightmap.WORLD_SURFACE_WG);
            Map<String, Resident> residents = residents(root, problems);
            Map<String, String> loot = loot(root, problems);
            Landmark landmark =
                    new Landmark(
                            id,
                            bool(root, "enabled", true),
                            variants(root, residents.keySet(), loot.keySet(), problems),
                            biomes(root),
                            spacing,
                            separation,
                            integer(
                                    root,
                                    "salt",
                                    id.hashCode() & Integer.MAX_VALUE,
                                    0,
                                    Integer.MAX_VALUE),
                            frequency(root),
                            option(root, "terrainAdaptation", TerrainAdaptation.BEARD_THIN),
                            heightmap,
                            integer(root, "yOffset", 0, -MAX_Y_OFFSET, MAX_Y_OFFSET),
                            maxHeightDifference(root, heightmap, problems),
                            allowWater(root, heightmap, problems),
                            integer(root, "minDistance", DEFAULT_MIN_DISTANCE, 0, MAX_MIN_DISTANCE),
                            residents,
                            loot,
                            exclusionZone(root, problems),
                            reactions(root, residents.keySet(), problems),
                            anchor(root, problems),
                            new Building(
                                    option(root, "rotation", BuildingRotation.RANDOM),
                                    option(root, "step", DecorationStep.SURFACE_STRUCTURES),
                                    integer(root, "lakeMargin", LAKE_MARGIN, -1, MAX_LAKE_MARGIN)));
            return new ParsedLandmark(Optional.of(landmark), problems, Optional.empty());
        } catch (IllegalArgumentException invalid) {
            Failure failure = FailureException.of(invalid);
            problems.add(failure.message());
            return new ParsedLandmark(Optional.empty(), problems, Optional.of(failure));
        }
    }

    /** Warns about fields that are not known, which are ignored. */
    private static void unknownFields(
            String where, JsonObject object, Set<String> known, List<String> problems) {
        for (String field : object.keySet()) {
            if (!known.contains(field))
                problems.add(where + "unknown field \"" + field + "\" is ignored");
        }
    }

    /** A true or false field with a default. */
    private static boolean bool(JsonObject root, String field, boolean fallback) {
        JsonElement value = root.get(field);
        if (value == null) return fallback;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw FailureException.invalid("\"" + field + "\" must be true or false");
        }
        return value.getAsBoolean();
    }

    /** A whole number field with a default and a range. */
    private static int integer(JsonObject root, String field, int fallback, int min, int max) {
        JsonElement value = root.get(field);
        if (value == null) return fallback;
        String message = "\"" + field + "\" must be a whole number from " + min + " to " + max;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber())
            throw FailureException.invalid(message);
        try {
            int number = value.getAsBigDecimal().intValueExact();
            if (number < min || number > max) throw FailureException.invalid(message);
            return number;
        } catch (ArithmeticException notWhole) {
            throw FailureException.invalid(message);
        }
    }

    /** Reads {@code frequency}, a number from 0 to 1. */
    private static float frequency(JsonObject root) {
        JsonElement value = root.get("frequency");
        if (value == null) return 1.0F;
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            float number = value.getAsFloat();
            if (number >= 0.0F && number <= 1.0F) return number;
        }
        throw FailureException.invalid("\"frequency\" must be a number from 0 to 1");
    }

    /** A field that must name one of an enum's values, in lower case. */
    private static <E extends Enum<E>> E option(JsonObject root, String field, E fallback) {
        JsonElement value = root.get(field);
        if (value == null) return fallback;
        List<String> allowed = new ArrayList<>();
        for (E constant : fallback.getDeclaringClass().getEnumConstants()) {
            String name = constant.name().toLowerCase(Locale.ROOT);
            if (isString(value) && value.getAsString().equals(name)) return constant;
            allowed.add(name);
        }
        throw FailureException.invalid(
                "\"" + field + "\" must be one of " + String.join(", ", allowed));
    }

    private static boolean isString(JsonElement value) {
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString();
    }

    /** "template" is the short form of one variant. */
    private static List<Variant> variants(
            JsonObject root, Set<String> slots, Set<String> tables, List<String> problems) {
        JsonElement single = root.get("template");
        JsonElement list = root.get("variants");
        if ((single == null) == (list == null)) {
            throw FailureException.invalid("set either \"template\" or \"variants\"");
        }
        if (single != null) {
            Positions at =
                    apart(
                            "",
                            new Positions(
                                    residentPositions(root),
                                    lootPositions(root),
                                    anchorPosition(root)));
            return List.of(new Variant(template("", single), 1, at));
        }
        rejectSharedPositions(root);
        String message =
                "\"variants\" must be a list such as [{\"template\": \"a.nbt\", \"weight\": 3}]";
        if (!list.isJsonArray() || list.getAsJsonArray().isEmpty())
            throw FailureException.invalid(message);
        Map<String, Variant> variants = new LinkedHashMap<>();
        for (JsonElement entry : list.getAsJsonArray()) {
            if (!entry.isJsonObject()) throw FailureException.invalid(message);
            String where = "variant " + (variants.size() + 1) + ": ";
            JsonObject object = entry.getAsJsonObject();
            unknownFields(where, object, VARIANT_FIELDS, problems);
            String template = template(where, object.get("template"));
            int weight;
            try {
                weight = integer(object, "weight", 1, 1, MAX_WEIGHT);
            } catch (IllegalArgumentException invalid) {
                throw FailureException.within(where, invalid);
            }
            Positions at = positions(where, object.get("at"), slots, tables, problems);
            if (variants.put(template, new Variant(template, weight, at)) != null) {
                throw FailureException.invalid(
                        where
                                + "'"
                                + template
                                + "' is listed twice; give it one larger \"weight\"");
            }
        }
        return List.copyOf(variants.values());
    }

    /** With one building, each resident says where it stands. */
    private static Map<String, List<Point>> residentPositions(JsonObject root) {
        Map<String, List<Point>> places = new LinkedHashMap<>();
        if (!(root.get("residents") instanceof JsonObject residents)) return places;
        for (Map.Entry<String, JsonElement> entry : residents.entrySet()) {
            if (entry.getValue() instanceof JsonObject resident && resident.has("at")) {
                String where = "resident '" + entry.getKey() + "': ";
                places.put(entry.getKey(), points(where, resident.get("at")));
            }
        }
        return places;
    }

    /** With one building, each loot entry says which containers it fills. */
    private static Map<String, List<Point>> lootPositions(JsonObject root) {
        Map<String, List<Point>> places = new LinkedHashMap<>();
        if (!(root.get("loot") instanceof JsonObject loot)) return places;
        for (Map.Entry<String, JsonElement> entry : loot.entrySet()) {
            if (entry.getValue() instanceof JsonObject table && table.has("at")) {
                String where = "loot '" + entry.getKey() + "': ";
                places.put(entry.getKey(), points(where, table.get("at")));
            }
        }
        return places;
    }

    /** With one building, the anchor says where it goes. */
    private static Optional<Point> anchorPosition(JsonObject root) {
        if (!(root.get("anchor") instanceof JsonObject anchor) || !anchor.has("at"))
            return Optional.empty();
        String message = "anchor: \"at\" must be a position such as [7, 0, 7]";
        return Optional.of(point(message, anchor.get("at")));
    }

    /** With variants a position belongs to one building, so none may be shared. */
    private static void rejectSharedPositions(JsonObject root) {
        if (!residentPositions(root).isEmpty()
                || !lootPositions(root).isEmpty()
                || anchorPosition(root).isPresent())
            throw FailureException.invalid(
                    "with \"variants\", each variant says where its residents, loot and anchor are, in its own "
                            + "\"at\"");
    }

    /** A variant's "at": where its residents and containers are. */
    private static Positions positions(
            String where,
            JsonElement value,
            Set<String> slots,
            Set<String> tables,
            List<String> problems) {
        if (value == null) return Positions.NONE;
        if (!(value instanceof JsonObject at)) throw FailureException.invalid(atForm(where));
        unknownFields(where + "at: ", at, AT_FIELDS, problems);
        return apart(
                where,
                new Positions(
                        named(where, at, "residents", "resident", slots, problems),
                        named(where, at, "loot", "loot entry", tables, problems),
                        at.has("anchor")
                                ? Optional.of(point(atForm(where), at.get("anchor")))
                                : Optional.empty()));
    }

    /** The message that shows how "at" is written. */
    private static String atForm(String where) {
        return where + "\"at\" must be such as {\"residents\": {\"guard\": [[4, 1, 2]]}}";
    }

    /** The positions under one field of "at", for the names the landmark has. */
    private static Map<String, List<Point>> named(
            String where,
            JsonObject at,
            String field,
            String kind,
            Set<String> known,
            List<String> problems) {
        Map<String, List<Point>> places = new LinkedHashMap<>();
        if (!at.has(field)) return places;
        if (!(at.get(field) instanceof JsonObject byName))
            throw FailureException.invalid(atForm(where));
        for (Map.Entry<String, JsonElement> entry : byName.entrySet()) {
            if (!known.contains(entry.getKey())) {
                problems.add(
                        where
                                + "no "
                                + kind
                                + " is called '"
                                + entry.getKey()
                                + "', its positions are ignored");
                continue;
            }
            places.put(
                    entry.getKey(),
                    points(where + kind + " '" + entry.getKey() + "': ", entry.getValue()));
        }
        return places;
    }

    /** A container can only get one table. */
    private static Positions apart(String where, Positions at) {
        List<Point> containers = at.loot().values().stream().flatMap(List::stream).toList();
        if (containers.stream().distinct().count() != containers.size())
            throw FailureException.invalid(
                    where + "two loot entries name the same container position");
        if (at.anchor().filter(containers::contains).isPresent())
            throw FailureException.invalid(
                    where
                            + "the anchor cannot share a position with a loot container, give it its own");
        return at;
    }

    /** A list of positions, each three whole numbers counted from the template's corner. */
    private static List<Point> points(String where, JsonElement value) {
        String message = where + "\"at\" must be a list of positions such as [[4, 1, 2]]";
        if (!(value instanceof JsonArray list) || list.isEmpty())
            throw FailureException.invalid(message);
        List<Point> points = new ArrayList<>();
        for (JsonElement entry : list) {
            Point point = point(message, entry);
            if (points.contains(point))
                throw FailureException.invalid(
                        where + "the same position is listed twice in \"at\"");
            points.add(point);
        }
        return points;
    }

    /** One position of three whole numbers that are not below zero. */
    private static Point point(String message, JsonElement value) {
        if (!(value instanceof JsonArray numbers) || numbers.size() != 3)
            throw FailureException.invalid(message);
        int[] axes = new int[3];
        for (int i = 0; i < 3; i++) {
            if (!(numbers.get(i) instanceof JsonPrimitive number) || !number.isNumber())
                throw FailureException.invalid(message);
            double exact = number.getAsDouble();
            if (exact != Math.floor(exact) || exact < 0 || exact > Integer.MAX_VALUE)
                throw FailureException.invalid(message);
            axes[i] = (int) exact;
        }
        return new Point(axes[0], axes[1], axes[2]);
    }

    /** Checks that a variant names a template file by a safe relative path. */
    private static String template(String where, JsonElement value) {
        if (isString(value)) {
            String named = value.getAsString();
            if (RESOURCE_ID.matcher(named).matches()
                    && !named.endsWith(TEMPLATE_EXTENSION)
                    && !DOT_SEGMENT.matcher(named).find()) return named;
        }
        if (!isString(value) || !TEMPLATE.matcher(value.getAsString()).matches()) {
            throw FailureException.invalid(
                    where
                            + "\"template\" must be an installed template's id, such as \"minecraft:igloo/top\","
                            + " or an .nbt file in the templates folder, with a relative "
                            + "path of lower case letters, digits, '_', '-', '.' and '/'");
        }
        return value.getAsString();
    }

    /** The height difference allowed, which does not apply without a surface heightmap. */
    private static int maxHeightDifference(
            JsonObject root, SurfaceHeightmap heightmap, List<String> problems) {
        int difference =
                integer(
                        root,
                        "maxHeightDifference",
                        DEFAULT_MAX_HEIGHT_DIFFERENCE,
                        ANY_TERRAIN,
                        MAX_HEIGHT_DIFFERENCE);
        if (heightmap != SurfaceHeightmap.NONE) return difference;
        if (root.has("maxHeightDifference")) {
            problems.add(
                    "\"maxHeightDifference\" is ignored: with \"heightmap\": \"none\" the height does not follow the ground");
        }
        return ANY_TERRAIN;
    }

    /** Whether water is allowed, which only applies with the surface heightmap. */
    private static boolean allowWater(
            JsonObject root, SurfaceHeightmap heightmap, List<String> problems) {
        boolean allowed = bool(root, "allowWater", false);
        if (heightmap == SurfaceHeightmap.WORLD_SURFACE_WG) return allowed;
        if (root.has("allowWater")) {
            problems.add(
                    "\"allowWater\" is ignored: it only applies with \"heightmap\": \"world_surface_wg\"");
        }
        return true;
    }

    /** Reads {@code biomes}: at least one biome id or tag. */
    private static List<String> biomes(JsonObject root) {
        JsonElement value = root.get("biomes");
        String message =
                "\"biomes\" must be a list of biome ids or #tags, such as [\"minecraft:plains\", \"#minecraft:is_forest\"]";
        if (value == null || !value.isJsonArray() || value.getAsJsonArray().isEmpty())
            throw FailureException.invalid(message);
        List<String> biomes = new ArrayList<>();
        for (JsonElement entry : value.getAsJsonArray()) {
            if (!isString(entry)) throw FailureException.invalid(message);
            String biome = entry.getAsString();
            if (!RESOURCE_ID
                    .matcher(biome.startsWith("#") ? biome.substring(1) : biome)
                    .matches()) {
                throw FailureException.invalid(
                        "\"biomes\": '" + biome + "' is not a biome id or #tag");
            }
            biomes.add(biome);
        }
        return biomes;
    }

    /** Reads the optional exclusion zone. */
    private static Optional<ExclusionZone> exclusionZone(JsonObject root, List<String> problems) {
        JsonElement value = root.get("exclusionZone");
        if (value == null) return Optional.empty();
        String message =
                "\"exclusionZone\" must be {\"otherSet\": \"minecraft:villages\", \"chunkCount\": 1 to "
                        + MAX_EXCLUSION_CHUNKS
                        + "}";
        if (!value.isJsonObject()) throw FailureException.invalid(message);
        JsonObject zone = value.getAsJsonObject();
        unknownFields("exclusionZone: ", zone, EXCLUSION_ZONE_FIELDS, problems);
        JsonElement otherSet = zone.get("otherSet");
        if (!isString(otherSet)
                || !RESOURCE_ID.matcher(otherSet.getAsString()).matches()
                || !zone.has("chunkCount")) {
            throw FailureException.invalid(message);
        }
        return Optional.of(
                new ExclusionZone(
                        otherSet.getAsString(),
                        integer(zone, "chunkCount", 0, 1, MAX_EXCLUSION_CHUNKS)));
    }

    /** Reads the reaction rules, which may name only the landmark's own slots. */
    private Reactions reactions(JsonObject root, Set<String> slots, List<String> problems) {
        JsonElement value = root.get("reactions");
        return value == null
                ? Reactions.NONE
                : new ReactionParser(slots::contains, snbtKeys, problems).parse(value);
    }

    /** Reads the anchor settings, or none. */
    private static AnchorSettings anchor(JsonObject root, List<String> problems) {
        JsonElement value = root.get("anchor");
        return value == null
                ? AnchorSettings.NONE
                : AnchorSettingsParser.parse(value, problems::add);
    }

    /** Reads the resident of each slot. */
    private Map<String, Resident> residents(JsonObject root, List<String> problems) {
        JsonElement value = root.get("residents");
        if (value == null) return Map.of();
        if (!value.isJsonObject())
            throw FailureException.invalid("\"residents\" must be an object of slot names");
        Map<String, Resident> residents = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : value.getAsJsonObject().entrySet()) {
            String slot = entry.getKey();
            String where = "resident '" + slot + "': ";
            if (!SlotNames.validSlot(slot))
                throw FailureException.invalid(
                        where + "slot names use lower case letters, digits and underscores");
            if (!entry.getValue().isJsonObject())
                throw FailureException.invalid(where + "needs an object with an \"entity\" id");
            JsonObject resident = entry.getValue().getAsJsonObject();
            unknownFields(where, resident, RESIDENT_FIELDS, problems);
            JsonElement entity = resident.get("entity");
            if (!isString(entity) || !RESOURCE_ID.matcher(entity.getAsString()).matches()) {
                throw FailureException.invalid(
                        where + "\"entity\" must be an id such as \"minecraft:villager\"");
            }
            residents.put(
                    slot,
                    new Resident(
                            entity.getAsString(),
                            nbt(where, resident.get("nbt"), problems),
                            respawnSeconds(where, resident),
                            policy(where, resident, problems)));
        }
        return residents;
    }

    /** Reads which loot table each container name gets. */
    private static Map<String, String> loot(JsonObject root, List<String> problems) {
        JsonElement value = root.get("loot");
        if (value == null) return Map.of();
        String form = "{\"table\": \"minecraft:chests/simple_dungeon\", \"at\": [[2, 1, 3]]}";
        if (!value.isJsonObject())
            throw FailureException.invalid(
                    "\"loot\" must be an object of names, each such as " + form);
        Map<String, String> loot = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : value.getAsJsonObject().entrySet()) {
            String where = "loot '" + entry.getKey() + "': ";
            if (!LootNames.validName(entry.getKey())) {
                throw FailureException.invalid(
                        where + "loot names use lower case letters, digits and underscores");
            }
            if (!(entry.getValue() instanceof JsonObject container))
                throw FailureException.invalid(where + "needs an object such as " + form);
            unknownFields(where, container, LOOT_FIELDS, problems);
            JsonElement table = container.get("table");
            if (!isString(table) || !RESOURCE_ID.matcher(table.getAsString()).matches()) {
                throw FailureException.invalid(
                        where
                                + "\"table\" must be a loot table id such as \"minecraft:chests/simple_dungeon\"");
            }
            loot.put(entry.getKey(), table.getAsString());
        }
        return loot;
    }

    /** Reads the optional respawn time, naming the slot when it is wrong. */
    private static Optional<Integer> respawnSeconds(String where, JsonObject resident) {
        if (!resident.has("respawnSeconds")) return Optional.empty();
        try {
            return Optional.of(integer(resident, "respawnSeconds", 0, 1, MAX_RESPAWN_SECONDS));
        } catch (IllegalArgumentException invalid) {
            throw FailureException.within(where, invalid);
        }
    }

    /** Reads what a landmark changes about one resident's behaviour. */
    private static ResidentPolicy policy(String where, JsonObject resident, List<String> problems) {
        try {
            Optional<Integer> homeRadius =
                    resident.has("homeRadius")
                            ? Optional.of(
                                    integer(
                                            resident,
                                            "homeRadius",
                                            0,
                                            MIN_HOME_RADIUS,
                                            MAX_HOME_RADIUS))
                            : Optional.empty();
            return new ResidentPolicy(
                    option(resident, "combat", CombatMode.NATIVE),
                    homeRadius,
                    protections(resident),
                    bool(resident, "dropLoot", true),
                    manner(where, resident, problems));
        } catch (IllegalArgumentException invalid) {
            throw FailureException.within(where, invalid);
        }
    }

    /** How the resident stands and moves; what is not written stays as usual. */
    private static Manner manner(String where, JsonObject resident, List<String> problems) {
        JsonElement value = resident.get("flee");
        if (value != null && !value.isJsonObject())
            throw FailureException.invalid(
                    "\"flee\" must be an object such as {\"near\": 16, \"away\": 16}");
        JsonObject flee = value == null ? new JsonObject() : value.getAsJsonObject();
        unknownFields(where + "flee: ", flee, FLEE_FIELDS, problems);
        Manner usual = Manner.USUAL;
        return new Manner(
                option(resident, "facing", usual.facing()),
                decimal(resident, "homeSpeed", usual.homeSpeed(), MIN_SPEED, MAX_SPEED),
                decimal(resident, "chaseRange", usual.chaseRange(), 1, MAX_RANGE),
                decimal(flee, "near", usual.fleeNear(), 1, MAX_RANGE),
                integer(flee, "away", usual.fleeAway(), 1, MAX_RANGE),
                decimal(flee, "speed", usual.fleeSpeed(), MIN_SPEED, MAX_SPEED));
    }

    /** A number within bounds, or the fallback. */
    private static double decimal(
            JsonObject root, String field, double fallback, double min, double max) {
        JsonElement value = root.get(field);
        if (value == null) return fallback;
        if (value instanceof JsonPrimitive number && number.isNumber()) {
            double given = number.getAsDouble();
            if (given >= min && given <= max) return given;
        }
        throw FailureException.invalid(
                "\"" + field + "\" must be a number from " + min + " to " + max);
    }

    /** Reads {@code protectFrom}. */
    private static Set<Protection> protections(JsonObject resident) {
        JsonElement value = resident.get("protectFrom");
        if (value == null) return Set.of();
        Map<String, Protection> names = new LinkedHashMap<>();
        for (Protection protection : Protection.values())
            names.put(protection.name().toLowerCase(Locale.ROOT), protection);
        String message = "\"protectFrom\" must be a list of " + String.join(", ", names.keySet());
        if (!value.isJsonArray()) throw FailureException.invalid(message);
        Set<Protection> protections = new HashSet<>();
        for (JsonElement entry : value.getAsJsonArray()) {
            if (!isString(entry) || !names.containsKey(entry.getAsString()))
                throw FailureException.invalid(message);
            protections.add(names.get(entry.getAsString()));
        }
        return protections;
    }

    /** Checks that a resident's nbt can be read, and warns about keys that are ignored. */
    private Optional<String> nbt(String where, JsonElement value, List<String> problems) {
        if (value == null) return Optional.empty();
        if (!isString(value))
            throw FailureException.invalid(
                    where + "\"nbt\" must be SNBT text, such as \"{NoGravity:1b}\"");
        Set<String> keys;
        try {
            keys = snbtKeys.apply(value.getAsString());
        } catch (IllegalArgumentException invalid) {
            throw FailureException.within(where + "bad \"nbt\": ", invalid);
        }
        keys.stream()
                .filter(Resident.PROTECTED_NBT_KEYS::contains)
                .sorted()
                .forEach(key ->
                        problems.add(
                                where
                                        + "nbt key \""
                                        + key
                                        + "\" is set by Steadings and is ignored"));
        return Optional.of(value.getAsString());
    }
}
