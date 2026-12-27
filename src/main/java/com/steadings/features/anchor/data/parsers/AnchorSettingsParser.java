package com.steadings.features.anchor.data.parsers;

import static com.steadings.core.constants.Constants.Anchor.ANCHOR_FIELDS;
import static com.steadings.core.constants.Constants.Anchor.BLOCK_STATE;
import static com.steadings.core.constants.Constants.Anchor.KEEP_BLOCK;
import static com.steadings.core.constants.Constants.Anchor.MAX_AMBIENCE_RANGE;
import static com.steadings.core.constants.Constants.Anchor.MAX_AMBIENCE_RATE;
import static com.steadings.core.constants.Constants.Anchor.MAX_BLAST_RESISTANCE;
import static com.steadings.core.constants.Constants.Anchor.MAX_CONTACT_DAMAGE;
import static com.steadings.core.constants.Constants.Anchor.MAX_EFFECT_SECONDS;
import static com.steadings.core.constants.Constants.Anchor.MAX_HARDNESS;
import static com.steadings.core.constants.Constants.Anchor.MAX_LIGHT;
import static com.steadings.core.constants.Constants.Anchor.MAX_SINK;
import static com.steadings.core.constants.Constants.Anchor.UNBREAKABLE;
import static com.steadings.core.constants.Constants.Mod.RESOURCE_ID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.steadings.core.constants.Enums.AnchorTool;
import com.steadings.core.constants.Enums.ContactType;
import com.steadings.core.constants.Enums.Side;
import com.steadings.core.errors.exceptions.FailureException;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.domain.entities.ContactEntity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Reads the {@code anchor} object of a landmark file. Only the form is checked here; whether a
 * block, sound or particle exists is for AnchorSettingsMapper, which has the game.
 */
public final class AnchorSettingsParser {

    /** No instances: only static members. */
    private AnchorSettingsParser() {}

    /** Says that a field does nothing, and what took its place when something did. */
    private static String ignored(String field) {
        if (field.equals("contactDamage") || field.equals("contactType"))
            return "anchor: \""
                    + field
                    + "\" was replaced by \"contact\", which is set by side: {\"all\": \"prick\"} hurts"
                    + " all round, {\"top\": \"none\"} stops magma burning. It is ignored";
        return "anchor: unknown field \"" + field + "\" is ignored";
    }

    /** Reads and checks an anchor's settings, reporting what it does not know. */
    public static AnchorSettingsEntity parse(JsonElement value, Consumer<String> problems) {
        if (!value.isJsonObject()) {
            throw FailureException.invalid(
                    "\"anchor\" must be an object, such as {\"block\": \"minecraft:stone\"}");
        }
        JsonObject anchor = value.getAsJsonObject();
        anchor.keySet().stream()
                .filter(field -> !ANCHOR_FIELDS.contains(field))
                .forEach(field -> problems.accept(ignored(field)));
        return new AnchorSettingsEntity(
                block(anchor),
                hardness(anchor),
                number(anchor, "blastResistance", 0.0F, MAX_BLAST_RESISTANCE),
                choice(anchor, "tool", AnchorTool.values()),
                whole(anchor, "light", MAX_LIGHT),
                text(
                        anchor,
                        "soundsLike",
                        RESOURCE_ID,
                        "a block id such as \"minecraft:white_wool\""),
                text(
                        anchor,
                        "ambientSound",
                        RESOURCE_ID,
                        "a sound id such as \"minecraft:block.beacon.ambient\""),
                text(
                        anchor,
                        "particle",
                        RESOURCE_ID,
                        "a particle id such as \"minecraft:end_rod\""),
                contact(anchor, problems),
                whole(anchor, "sink", MAX_SINK),
                text(
                        anchor,
                        "drops",
                        RESOURCE_ID,
                        "a loot table id such as \"minecraft:chests/simple_dungeon\""),
                flag(anchor, "flammable"),
                flag(anchor, "quicksand"),
                number(anchor, "ambienceRange", 1.0F, MAX_AMBIENCE_RANGE),
                number(anchor, "ambienceRate", 0.0F, MAX_AMBIENCE_RATE));
    }

    /**
     * Reads back what {@link AnchorSettingsEntity#json()} wrote; anything else, such as hand-edited
     * world data, means a plain anchor.
     */
    public static AnchorSettingsEntity saved(String text, Consumer<String> problems) {
        if (text.isEmpty()) return AnchorSettingsEntity.NONE;
        try {
            return parse(JsonParser.parseString(text), problem -> {});
        } catch (IllegalArgumentException | JsonParseException unreadable) {
            problems.accept(
                    "Anchor settings that cannot be read are a plain anchor: "
                            + unreadable.getMessage());
            return AnchorSettingsEntity.NONE;
        }
    }

    /**
     * Each face is named, else one of the walls has what "sides" says, else what "all" says, else
     * nothing.
     */
    private static Map<Side, ContactEntity> contact(JsonObject anchor, Consumer<String> problems) {
        JsonElement value = anchor.get("contact");
        if (value == null) return Map.of();
        if (!value.isJsonObject()) {
            throw FailureException.invalid(
                    "anchor: \"contact\" must be an object of sides, such as {\"top\": \"lava\"}");
        }
        JsonObject written = value.getAsJsonObject();
        written.keySet().stream()
                .filter(key ->
                        !key.equals("all")
                                && !key.equals("sides")
                                && Arrays.stream(Side.values())
                                        .noneMatch(side -> name(side).equals(key)))
                .forEach(key ->
                        problems.accept(
                                "anchor: contact: there is no side \""
                                        + key
                                        + "\", it is ignored"));
        Optional<ContactEntity> all = face(written, "all");
        Optional<ContactEntity> walls = face(written, "sides");
        Map<Side, ContactEntity> faces = new EnumMap<>(Side.class);
        for (Side side : Side.values()) {
            face(written, name(side))
                    .or(() -> side.isWall() ? walls : Optional.empty())
                    .or(() -> all)
                    .ifPresent(what -> faces.put(side, what));
        }
        return faces;
    }

    /** A type by its name, or an object with a "type", a "damage" or both. */
    private static Optional<ContactEntity> face(JsonObject contact, String side) {
        JsonElement value = contact.get(side);
        if (value == null) return Optional.empty();
        JsonObject face = new JsonObject();
        if (value.isJsonObject()) face = value.getAsJsonObject();
        else face.add("type", value);
        ContactType type = choice(face, "type", ContactType.values()).orElse(ContactType.PRICK);
        float damage = number(face, "damage", 0.0F, MAX_CONTACT_DAMAGE).orElse(type.damage());
        float seconds =
                number(face, "seconds", 0.0F, MAX_EFFECT_SECONDS)
                        .orElse(ContactEntity.usualSeconds(type));
        return Optional.of(new ContactEntity(type, damage, seconds));
    }

    /** The word a landmark file uses for a side. */
    private static String name(Side side) {
        return side.name().toLowerCase(Locale.ROOT);
    }

    /** An optional text field, rejected when it does not have the expected form. */
    private static Optional<String> text(
            JsonObject anchor, String field, Pattern form, String expected) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        if (!value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()
                || !form.matcher(value.getAsString()).matches()) {
            throw FailureException.invalid("anchor: \"" + field + "\" must be " + expected);
        }
        return Optional.of(value.getAsString());
    }

    /** Reads {@code block}: a block state, or the word that keeps the template's own block. */
    private static Optional<String> block(JsonObject anchor) {
        JsonElement value = anchor.get("block");
        if (value != null && value.isJsonPrimitive() && KEEP_BLOCK.equals(value.getAsString()))
            return Optional.of(KEEP_BLOCK);
        return text(
                anchor,
                "block",
                BLOCK_STATE,
                "a block such as \"minecraft:oak_log[axis=x]\", or \"keep\"");
    }

    /** Reads {@code hardness}: the value that means unbreakable, or a number up to the limit. */
    private static Optional<Float> hardness(JsonObject anchor) {
        JsonElement value = anchor.get("hardness");
        if (value == null) return Optional.empty();
        if (isNumber(value)) {
            double number = value.getAsDouble();
            if (number == UNBREAKABLE || number >= 0.0 && number <= MAX_HARDNESS)
                return Optional.of((float) number);
        }
        throw FailureException.invalid(
                "anchor: \"hardness\" must be -1 (unbreakable) or a number from 0 to "
                        + (int) MAX_HARDNESS);
    }

    /** An optional number, rejected outside its range. */
    private static Optional<Float> number(JsonObject anchor, String field, float min, float max) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        if (isNumber(value)) {
            double number = value.getAsDouble();
            if (number >= min && number <= max) return Optional.of((float) number);
        }
        throw FailureException.invalid(
                "anchor: \""
                        + field
                        + "\" must be a number from "
                        + (long) min
                        + " to "
                        + (long) max);
    }

    /** An optional whole number from 0 to a maximum. */
    private static Optional<Integer> whole(JsonObject anchor, String field, int max) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        if (isNumber(value)) {
            double number = value.getAsDouble();
            if (number >= 0 && number <= max && number == (int) number)
                return Optional.of((int) number);
        }
        throw FailureException.invalid(
                "anchor: \"" + field + "\" must be a whole number from 0 to " + max);
    }

    /** An optional field that must be true or false. */
    private static Optional<Boolean> flag(JsonObject anchor, String field) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw FailureException.invalid("anchor: \"" + field + "\" must be true or false");
        }
        return Optional.of(value.getAsBoolean());
    }

    /** Whether a JSON value is a number. */
    private static boolean isNumber(JsonElement value) {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber();
    }

    /** An optional field that must name one of the given choices, in lower case. */
    private static <E extends Enum<E>> Optional<E> choice(
            JsonObject anchor, String field, E[] choices) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        List<String> allowed = new ArrayList<>();
        for (E choice : choices) {
            String name = choice.name().toLowerCase(Locale.ROOT);
            if (value.isJsonPrimitive() && value.getAsString().equals(name))
                return Optional.of(choice);
            allowed.add(name);
        }
        throw FailureException.invalid(
                "anchor: \"" + field + "\" must be one of " + String.join(", ", allowed));
    }
}
