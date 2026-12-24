package com.steadings.anchor;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Reads the {@code anchor} object of a landmark file. Only the form is checked here; whether a block, sound or particle exists is for
 * AnchorInspector, which has the game.
 */
public final class AnchorSettingsParser {
    private static final Set<String> FIELDS = Set.of("block", "hardness", "blastResistance", "tool", "light", "soundsLike",
            "ambientSound", "particle", "contactDamage", "sink", "drops", "flammable", "quicksand", "real", "contactType");
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern STATE = Pattern.compile(ID.pattern() + "(\\[[a-z0-9_]+=[a-z0-9_]+(,[a-z0-9_]+=[a-z0-9_]+)*])?");

    private static final float UNBREAKABLE = -1.0F;
    private static final float MAX_HARDNESS = 1000.0F;
    private static final float MAX_BLAST_RESISTANCE = 3_600_000.0F;   // bedrock's
    private static final int MAX_LIGHT = 15;
    private static final float MAX_CONTACT_DAMAGE = 100.0F;
    private static final int MAX_SINK = 16;

    private AnchorSettingsParser() {}

    /**
     * @param problems gets a message for every unknown field
     * @throws IllegalArgumentException for a value that cannot be meant
     */
    public static AnchorSettings parse(JsonElement value, Consumer<String> problems) {
        if (!value.isJsonObject()) {
            throw new IllegalArgumentException("\"anchor\" must be an object, such as {\"block\": \"minecraft:stone\"}");
        }
        JsonObject anchor = value.getAsJsonObject();
        anchor.keySet().stream().filter(field -> !FIELDS.contains(field))
                .forEach(field -> problems.accept("anchor: unknown field \"" + field + "\" is ignored"));
        return new AnchorSettings(text(anchor, "block", STATE, "a block such as \"minecraft:oak_log[axis=x]\""),
                hardness(anchor),
                number(anchor, "blastResistance", 0.0F, MAX_BLAST_RESISTANCE),
                choice(anchor, "tool", AnchorTool.values()),
                whole(anchor, "light", MAX_LIGHT),
                text(anchor, "soundsLike", ID, "a block id such as \"minecraft:white_wool\""),
                text(anchor, "ambientSound", ID, "a sound id such as \"minecraft:block.beacon.ambient\""),
                text(anchor, "particle", ID, "a particle id such as \"minecraft:end_rod\""),
                number(anchor, "contactDamage", 0.0F, MAX_CONTACT_DAMAGE),
                whole(anchor, "sink", MAX_SINK),
                text(anchor, "drops", ID, "a loot table id such as \"minecraft:chests/simple_dungeon\""),
                flag(anchor, "flammable"),
                flag(anchor, "quicksand"),
                flag(anchor, "real"),
                choice(anchor, "contactType", ContactType.values()));
    }

    /** Reads back what {@link AnchorSettings#json()} wrote; anything else, such as hand-edited world data, means a plain anchor. */
    public static AnchorSettings saved(String text) {
        if (text.isEmpty()) return AnchorSettings.NONE;
        try {
            return parse(JsonParser.parseString(text), problem -> {});
        } catch (IllegalArgumentException | JsonParseException unreadable) {
            return AnchorSettings.NONE;
        }
    }

    private static Optional<String> text(JsonObject anchor, String field, Pattern form, String expected) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString() || !form.matcher(value.getAsString()).matches()) {
            throw new IllegalArgumentException("anchor: \"" + field + "\" must be " + expected);
        }
        return Optional.of(value.getAsString());
    }

    private static Optional<Float> hardness(JsonObject anchor) {
        JsonElement value = anchor.get("hardness");
        if (value == null) return Optional.empty();
        if (isNumber(value)) {
            double number = value.getAsDouble();
            if (number == UNBREAKABLE || number >= 0.0 && number <= MAX_HARDNESS) return Optional.of((float) number);
        }
        throw new IllegalArgumentException("anchor: \"hardness\" must be -1 (unbreakable) or a number from 0 to " + (int) MAX_HARDNESS);
    }

    private static Optional<Float> number(JsonObject anchor, String field, float min, float max) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        if (isNumber(value)) {
            double number = value.getAsDouble();
            if (number >= min && number <= max) return Optional.of((float) number);
        }
        throw new IllegalArgumentException("anchor: \"" + field + "\" must be a number from " + (long) min + " to " + (long) max);
    }

    private static Optional<Integer> whole(JsonObject anchor, String field, int max) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        if (isNumber(value)) {
            double number = value.getAsDouble();
            if (number >= 0 && number <= max && number == (int) number) return Optional.of((int) number);
        }
        throw new IllegalArgumentException("anchor: \"" + field + "\" must be a whole number from 0 to " + max);
    }

    private static Optional<Boolean> flag(JsonObject anchor, String field) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("anchor: \"" + field + "\" must be true or false");
        }
        return Optional.of(value.getAsBoolean());
    }

    private static boolean isNumber(JsonElement value) {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber();
    }

    private static <E extends Enum<E>> Optional<E> choice(JsonObject anchor, String field, E[] choices) {
        JsonElement value = anchor.get(field);
        if (value == null) return Optional.empty();
        List<String> allowed = new ArrayList<>();
        for (E choice : choices) {
            String name = choice.name().toLowerCase(Locale.ROOT);
            if (value.isJsonPrimitive() && value.getAsString().equals(name)) return Optional.of(choice);
            allowed.add(name);
        }
        throw new IllegalArgumentException("anchor: \"" + field + "\" must be one of " + String.join(", ", allowed));
    }
}
