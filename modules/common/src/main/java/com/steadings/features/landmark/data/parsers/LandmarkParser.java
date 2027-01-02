package com.steadings.features.landmark.data.parsers;

import static com.steadings.core.constants.Constants.Generation.MAX_CLEAR_ABOVE;
import static com.steadings.core.constants.Constants.Generation.MAX_CLEAR_BELOW;
import static com.steadings.core.constants.Constants.Generation.MAX_CLEAR_SIDES;
import static com.steadings.core.constants.Constants.Landmark.AT_FIELDS;
import static com.steadings.core.constants.Constants.Landmark.CLEAR_FIELDS;
import static com.steadings.core.constants.Constants.Landmark.DEFAULT_SPACING;
import static com.steadings.core.constants.Constants.Landmark.DISPLAY_NAME;
import static com.steadings.core.constants.Constants.Landmark.DOT_SEGMENT;
import static com.steadings.core.constants.Constants.Landmark.FLEE_FIELDS;
import static com.steadings.core.constants.Constants.Landmark.FOUNDATION_FIELDS;
import static com.steadings.core.constants.Constants.Landmark.LANDMARK_FIELDS;
import static com.steadings.core.constants.Constants.Landmark.LANDMARK_ID;
import static com.steadings.core.constants.Constants.Landmark.LOOT_FIELDS;
import static com.steadings.core.constants.Constants.Landmark.MAX_FOUNDATION_DEPTH;
import static com.steadings.core.constants.Constants.Landmark.MAX_FOUNDATION_SLOPE;
import static com.steadings.core.constants.Constants.Landmark.MAX_HOME_RADIUS;
import static com.steadings.core.constants.Constants.Landmark.MAX_KEEP_OUT_MARGIN;
import static com.steadings.core.constants.Constants.Landmark.MAX_RESPAWN_SECONDS;
import static com.steadings.core.constants.Constants.Landmark.MAX_SPACING;
import static com.steadings.core.constants.Constants.Landmark.MAX_SPAWN_MARGIN;
import static com.steadings.core.constants.Constants.Landmark.MAX_WEIGHT;
import static com.steadings.core.constants.Constants.Landmark.MAX_Y_OFFSET;
import static com.steadings.core.constants.Constants.Landmark.MIN_HOME_RADIUS;
import static com.steadings.core.constants.Constants.Landmark.RESIDENT_FIELDS;
import static com.steadings.core.constants.Constants.Landmark.TEMPLATE_EXTENSION;
import static com.steadings.core.constants.Constants.Landmark.TEMPLATE_PATH;
import static com.steadings.core.constants.Constants.Landmark.VARIANT_FIELDS;
import static com.steadings.core.constants.Constants.Mod.RESOURCE_ID;
import static com.steadings.core.constants.Constants.Resident.MAX_RANGE;
import static com.steadings.core.constants.Constants.Resident.MAX_SPEED;
import static com.steadings.core.constants.Constants.Resident.MIN_SPEED;
import static com.steadings.core.constants.Constants.Resident.PROTECTED_NBT_KEYS;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.steadings.core.constants.Enums.BuildingRotation;
import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.DecorationStep;
import com.steadings.core.constants.Enums.FoundationStyle;
import com.steadings.core.constants.Enums.KeepOut;
import com.steadings.core.constants.Enums.PlaceOn;
import com.steadings.core.constants.Enums.Protection;
import com.steadings.core.constants.Enums.TerrainShaping;
import com.steadings.core.errors.exceptions.FailureException;
import com.steadings.core.errors.failures.Failure;
import com.steadings.core.errors.failures.InvalidFailure;
import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.landmark.data.dtos.ParsedLandmarkDto;
import com.steadings.features.landmark.domain.entities.BuildingEntity;
import com.steadings.features.landmark.domain.entities.ClearEntity;
import com.steadings.features.landmark.domain.entities.FoundationEntity;
import com.steadings.features.landmark.domain.entities.KeepOutEntity;
import com.steadings.features.landmark.domain.entities.LandmarkEntity;
import com.steadings.features.landmark.domain.entities.PlaceOnEntity;
import com.steadings.features.landmark.domain.entities.PositionsEntity;
import com.steadings.features.landmark.domain.entities.VariantEntity;
import com.steadings.features.loot.domain.calculators.LootNameCalculator;
import com.steadings.features.reaction.data.parsers.ReactionParser;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.resident.domain.calculators.SlotNameCalculator;
import com.steadings.features.resident.domain.entities.MannerEntity;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentPolicyEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.ArrayList;
import java.util.EnumSet;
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

    /** Gives the top-level keys of an SNBT compound. */
    private final Function<String, Set<String>> snbtKeys;

    /**
     * Reads landmarks, using snbtKeys to get an SNBT compound's keys, which throws
     * IllegalArgumentException for other text.
     */
    public LandmarkParser(Function<String, Set<String>> snbtKeys) {
        this.snbtKeys = snbtKeys;
    }

    /** Whether a name is a safe relative path of an .nbt file in the templates folder. */
    public static boolean isTemplateFile(String name) {
        return TEMPLATE_PATH.matcher(name).matches();
    }

    /** A block id with its namespace. */
    private static final Pattern BLOCK_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/_.-]+");

    /** Reads one landmark file. A wrong value rejects the landmark, and every problem is listed. */
    public ParsedLandmarkDto parse(String id, JsonObject root) {
        List<String> problems = new ArrayList<>();
        if (!LANDMARK_ID.matcher(id).matches()) {
            Failure failure =
                    new InvalidFailure(
                            "the file name may only use lower case letters, digits and underscores");
            return new ParsedLandmarkDto(
                    Optional.empty(), List.of(failure.message()), Optional.of(failure));
        }
        try {
            unknownFields("", root, LANDMARK_FIELDS, problems);
            int spacing = integer(root, "spacing", DEFAULT_SPACING, 1, MAX_SPACING);
            PlaceOnEntity placeOn = placeOn(root);
            Map<String, ResidentEntity> residents = residents(root, problems);
            Map<String, String> loot = loot(root, problems);
            LandmarkEntity landmark =
                    new LandmarkEntity(
                            id,
                            bool(root, "enabled", true),
                            variants(root, residents.keySet(), loot.keySet(), problems),
                            biomes(root),
                            spacing,
                            placeOn,
                            option(
                                    root,
                                    "terrain",
                                    // Blending under a dock or a ship would raise an island.
                                    placeOn.surface() == PlaceOn.WATER
                                            ? TerrainShaping.NONE
                                            : TerrainShaping.SMOOTH),
                            integer(root, "yOffset", 0, -MAX_Y_OFFSET, MAX_Y_OFFSET),
                            residents,
                            loot,
                            reactions(root, residents.keySet(), problems),
                            anchor(root, problems),
                            new BuildingEntity(
                                    option(root, "rotation", BuildingRotation.RANDOM),
                                    option(root, "step", DecorationStep.SURFACE_STRUCTURES),
                                    clear(root, problems),
                                    keepOut(root),
                                    foundation(root, problems)),
                            noMonsterSpawns(root));
            return new ParsedLandmarkDto(Optional.of(landmark), problems, Optional.empty());
        } catch (IllegalArgumentException invalid) {
            Failure failure = FailureException.of(invalid);
            problems.add(failure.message());
            return new ParsedLandmarkDto(Optional.empty(), problems, Optional.of(failure));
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

    /** Whether a JSON value is a string. */
    private static boolean isString(JsonElement value) {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isString();
    }

    /** "template" is the short form of one variant. */
    private static List<VariantEntity> variants(
            JsonObject root, Set<String> slots, Set<String> tables, List<String> problems) {
        JsonElement single = root.get("template");
        JsonElement list = root.get("variants");
        if ((single == null) == (list == null)) {
            throw FailureException.invalid("set either \"template\" or \"variants\"");
        }
        if (single != null) {
            PositionsEntity at =
                    apart(
                            "",
                            new PositionsEntity(
                                    residentPositions(root),
                                    lootPositions(root),
                                    anchorPosition(root)));
            return List.of(new VariantEntity(template("", Optional.of(single)), 1, at));
        }
        rejectSharedPositions(root);
        String message =
                "\"variants\" must be a list such as [{\"template\": \"a.nbt\", \"weight\": 3}]";
        if (!list.isJsonArray() || list.getAsJsonArray().isEmpty())
            throw FailureException.invalid(message);
        Map<String, VariantEntity> variants = new LinkedHashMap<>();
        for (JsonElement entry : list.getAsJsonArray()) {
            if (!entry.isJsonObject()) throw FailureException.invalid(message);
            String where = "variant " + (variants.size() + 1) + ": ";
            JsonObject object = entry.getAsJsonObject();
            unknownFields(where, object, VARIANT_FIELDS, problems);
            String template = template(where, Optional.ofNullable(object.get("template")));
            int weight;
            try {
                weight = integer(object, "weight", 1, 1, MAX_WEIGHT);
            } catch (IllegalArgumentException invalid) {
                throw FailureException.within(where, invalid);
            }
            PositionsEntity at =
                    positions(
                            where, Optional.ofNullable(object.get("at")), slots, tables, problems);
            if (variants.put(template, new VariantEntity(template, weight, at)) != null) {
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
    private static Map<String, List<PointEntity>> residentPositions(JsonObject root) {
        Map<String, List<PointEntity>> places = new LinkedHashMap<>();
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
    private static Map<String, List<PointEntity>> lootPositions(JsonObject root) {
        Map<String, List<PointEntity>> places = new LinkedHashMap<>();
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
    private static Optional<PointEntity> anchorPosition(JsonObject root) {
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
    private static PositionsEntity positions(
            String where,
            Optional<JsonElement> written,
            Set<String> slots,
            Set<String> tables,
            List<String> problems) {
        if (written.isEmpty()) return PositionsEntity.NONE;
        JsonElement value = written.get();
        if (!(value instanceof JsonObject at)) throw FailureException.invalid(atForm(where));
        unknownFields(where + "at: ", at, AT_FIELDS, problems);
        return apart(
                where,
                new PositionsEntity(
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
    private static Map<String, List<PointEntity>> named(
            String where,
            JsonObject at,
            String field,
            String kind,
            Set<String> known,
            List<String> problems) {
        Map<String, List<PointEntity>> places = new LinkedHashMap<>();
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
    private static PositionsEntity apart(String where, PositionsEntity at) {
        List<PointEntity> containers = at.loot().values().stream().flatMap(List::stream).toList();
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
    private static List<PointEntity> points(String where, JsonElement value) {
        String message = where + "\"at\" must be a list of positions such as [[4, 1, 2]]";
        if (!(value instanceof JsonArray list) || list.isEmpty())
            throw FailureException.invalid(message);
        List<PointEntity> points = new ArrayList<>();
        for (JsonElement entry : list) {
            PointEntity point = point(message, entry);
            if (points.contains(point))
                throw FailureException.invalid(
                        where + "the same position is listed twice in \"at\"");
            points.add(point);
        }
        return points;
    }

    /** One position of three whole numbers that are not below zero. */
    private static PointEntity point(String message, JsonElement value) {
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
        return new PointEntity(axes[0], axes[1], axes[2]);
    }

    /** Checks that a variant names a template file by a safe relative path. */
    private static String template(String where, Optional<JsonElement> value) {
        Optional<String> text =
                value.filter(LandmarkParser::isString).map(JsonElement::getAsString);
        if (text.isPresent()) {
            String named = text.get();
            if (RESOURCE_ID.matcher(named).matches()
                    && !named.endsWith(TEMPLATE_EXTENSION)
                    && !DOT_SEGMENT.matcher(named).find()) return named;
        }
        if (text.isEmpty() || !TEMPLATE_PATH.matcher(text.get()).matches()) {
            throw FailureException.invalid(
                    where
                            + "\"template\" must be an installed template's id, such as \"minecraft:igloo/top\","
                            + " or an .nbt file in the templates folder, with a relative "
                            + "path of lower case letters, digits, '_', '-', '.' and '/'");
        }
        return text.get();
    }

    /** Reads the optional {@code noMonsterSpawns}: a margin in blocks. */
    private static Optional<Integer> noMonsterSpawns(JsonObject root) {
        return root.has("noMonsterSpawns")
                ? Optional.of(integer(root, "noMonsterSpawns", 0, 0, MAX_SPAWN_MARGIN))
                : Optional.empty();
    }

    /** Reads the optional {@code clear}: how far to empty above, below and around. */
    private static ClearEntity clear(JsonObject root, List<String> problems) {
        JsonElement value = root.get("clear");
        if (value == null) return ClearEntity.NONE;
        if (!value.isJsonObject())
            throw FailureException.invalid(
                    "\"clear\" must be {\"above\": blocks, \"below\": blocks, \"sides\": blocks}");
        JsonObject clear = value.getAsJsonObject();
        unknownFields("clear: ", clear, CLEAR_FIELDS, problems);
        return new ClearEntity(
                integer(clear, "above", 0, 0, MAX_CLEAR_ABOVE),
                integer(clear, "below", 0, 0, MAX_CLEAR_BELOW),
                integer(clear, "sides", 0, 0, MAX_CLEAR_SIDES));
    }

    /** Reads {@code keepOut} and {@code keepOutMargin}. */
    private static KeepOutEntity keepOut(JsonObject root) {
        Optional<Integer> margin =
                root.has("keepOutMargin")
                        ? Optional.of(integer(root, "keepOutMargin", 0, 0, MAX_KEEP_OUT_MARGIN))
                        : Optional.empty();
        JsonElement value = root.get("keepOut");
        if (value == null) return new KeepOutEntity(KeepOutEntity.DEFAULT.kinds(), margin);
        Map<String, KeepOut> named = new LinkedHashMap<>();
        for (KeepOut kind : KeepOut.values()) {
            named.put(kind.name().toLowerCase(Locale.ROOT), kind);
        }
        String message = "\"keepOut\" must be a list of " + String.join(", ", named.keySet());
        if (!value.isJsonArray()) throw FailureException.invalid(message);
        Set<KeepOut> kinds = EnumSet.noneOf(KeepOut.class);
        for (JsonElement entry : value.getAsJsonArray()) {
            if (!isString(entry) || !named.containsKey(entry.getAsString()))
                throw FailureException.invalid(message);
            kinds.add(named.get(entry.getAsString()));
        }
        return new KeepOutEntity(kinds, margin);
    }

    /** Reads {@code foundation}; whether its blocks exist is for the game to say. */
    private static FoundationEntity foundation(JsonObject root, List<String> problems) {
        JsonElement value = root.get("foundation");
        if (value == null) return FoundationEntity.DEFAULT;
        if (!value.isJsonObject())
            throw FailureException.invalid(
                    "\"foundation\" must be {\"style\": name, \"depth\": blocks, \"slope\": blocks,"
                            + " \"blocks\": [ids]}");
        JsonObject foundation = value.getAsJsonObject();
        unknownFields("foundation: ", foundation, FOUNDATION_FIELDS, problems);
        try {
            return new FoundationEntity(
                    option(foundation, "style", FoundationStyle.NATURAL),
                    integer(
                            foundation,
                            "depth",
                            FoundationEntity.DEFAULT.depth(),
                            0,
                            MAX_FOUNDATION_DEPTH),
                    integer(
                            foundation,
                            "slope",
                            FoundationEntity.DEFAULT.slope(),
                            0,
                            MAX_FOUNDATION_SLOPE),
                    foundationBlocks(foundation));
        } catch (IllegalArgumentException invalid) {
            throw FailureException.within("foundation: ", invalid);
        }
    }

    /** The block ids of a foundation's own mix. */
    private static List<String> foundationBlocks(JsonObject foundation) {
        JsonElement value = foundation.get("blocks");
        if (value == null) return List.of();
        String message = "\"blocks\" must be a list of block ids such as \"minecraft:cobblestone\"";
        if (!value.isJsonArray()) throw FailureException.invalid(message);
        List<String> blocks = new ArrayList<>();
        for (JsonElement entry : value.getAsJsonArray()) {
            if (!isString(entry) || !BLOCK_ID.matcher(entry.getAsString()).matches())
                throw FailureException.invalid(message);
            blocks.add(entry.getAsString());
        }
        return blocks;
    }

    /** Reads {@code placeOn}: a surface by name, or a height. */
    private static PlaceOnEntity placeOn(JsonObject root) {
        JsonElement value = root.get("placeOn");
        if (value == null) return PlaceOnEntity.GROUND;
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber())
            return PlaceOnEntity.fixed(integer(root, "placeOn", 0, -MAX_Y_OFFSET, MAX_Y_OFFSET));
        for (PlaceOn surface : PlaceOn.values()) {
            if (surface != PlaceOn.FIXED
                    && isString(value)
                    && value.getAsString().equals(surface.name().toLowerCase(Locale.ROOT)))
                return PlaceOnEntity.of(surface);
        }
        throw FailureException.invalid(
                "\"placeOn\" must be ground, water, sea_floor or a height as a whole number");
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

    /** What the landmark is called, when the file says. */
    private static Optional<String> displayName(JsonObject root) {
        JsonElement value = root.get("name");
        if (value == null) return Optional.empty();
        if (!isString(value)
                || value.getAsString().isBlank()
                || !DISPLAY_NAME.matcher(value.getAsString()).matches()) {
            throw FailureException.invalid(
                    "\"name\" must be 1 to 64 characters, without quotes, backslashes or "
                            + "formatting codes");
        }
        return Optional.of(value.getAsString());
    }

    /** Reads the reaction rules, which may name only the landmark's own slots. */
    private ReactionsEntity reactions(JsonObject root, Set<String> slots, List<String> problems) {
        Optional<String> name = displayName(root);
        JsonElement value = root.get("reactions");
        if (value == null) return ReactionsEntity.NONE;
        ReactionsEntity read = new ReactionParser(slots::contains, snbtKeys, problems).parse(value);
        // Kept with the rules, which are the only thing that says it, so that a landmark keeps the
        // name it generated with.
        return name.map(given -> ReactionParser.named(read, given)).orElse(read);
    }

    /** Reads the anchor settings, or none. */
    private static AnchorSettingsEntity anchor(JsonObject root, List<String> problems) {
        JsonElement value = root.get("anchor");
        return value == null
                ? AnchorSettingsEntity.NONE
                : AnchorSettingsParser.parse(value, problems::add);
    }

    /** Reads the resident of each slot. */
    private Map<String, ResidentEntity> residents(JsonObject root, List<String> problems) {
        JsonElement value = root.get("residents");
        if (value == null) return Map.of();
        if (!value.isJsonObject())
            throw FailureException.invalid("\"residents\" must be an object of slot names");
        Map<String, ResidentEntity> residents = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : value.getAsJsonObject().entrySet()) {
            String slot = entry.getKey();
            String where = "resident '" + slot + "': ";
            if (!SlotNameCalculator.validSlot(slot))
                throw FailureException.invalid(
                        where + "slot names use lower case letters, digits and underscores");
            if (!entry.getValue().isJsonObject())
                throw FailureException.invalid(where + "needs an object with an \"entity\" id");
            JsonObject resident = entry.getValue().getAsJsonObject();
            unknownFields(where, resident, RESIDENT_FIELDS, problems);
            JsonElement entity = resident.get("entity");
            if (entity == null
                    || !isString(entity)
                    || !RESOURCE_ID.matcher(entity.getAsString()).matches()) {
                throw FailureException.invalid(
                        where + "\"entity\" must be an id such as \"minecraft:villager\"");
            }
            residents.put(
                    slot,
                    new ResidentEntity(
                            entity.getAsString(),
                            nbt(where, Optional.ofNullable(resident.get("nbt")), problems),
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
            if (!LootNameCalculator.validName(entry.getKey())) {
                throw FailureException.invalid(
                        where + "loot names use lower case letters, digits and underscores");
            }
            if (!(entry.getValue() instanceof JsonObject container))
                throw FailureException.invalid(where + "needs an object such as " + form);
            unknownFields(where, container, LOOT_FIELDS, problems);
            JsonElement table = container.get("table");
            if (table == null
                    || !isString(table)
                    || !RESOURCE_ID.matcher(table.getAsString()).matches()) {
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
    private static ResidentPolicyEntity policy(
            String where, JsonObject resident, List<String> problems) {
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
            return new ResidentPolicyEntity(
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
    private static MannerEntity manner(String where, JsonObject resident, List<String> problems) {
        JsonElement value = resident.get("flee");
        if (value != null && !value.isJsonObject())
            throw FailureException.invalid(
                    "\"flee\" must be an object such as {\"near\": 16, \"away\": 16}");
        JsonObject flee = value == null ? new JsonObject() : value.getAsJsonObject();
        unknownFields(where + "flee: ", flee, FLEE_FIELDS, problems);
        MannerEntity usual = MannerEntity.USUAL;
        return new MannerEntity(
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
    private Optional<String> nbt(
            String where, Optional<JsonElement> written, List<String> problems) {
        if (written.isEmpty()) return Optional.empty();
        JsonElement value = written.get();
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
                .filter(PROTECTED_NBT_KEYS::contains)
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
