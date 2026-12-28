package com.steadings.features.reaction.data.parsers;

import static com.steadings.core.constants.Constants.Mod.RESOURCE_ID;
import static com.steadings.core.constants.Constants.Reaction.ATTACKED_COOLDOWN;
import static com.steadings.core.constants.Constants.Reaction.CONDITION_FIELDS;
import static com.steadings.core.constants.Constants.Reaction.DEFAULT_SECONDS;
import static com.steadings.core.constants.Constants.Reaction.MAX_ACTIONS;
import static com.steadings.core.constants.Constants.Reaction.MAX_ALIVE;
import static com.steadings.core.constants.Constants.Reaction.MAX_COMMAND;
import static com.steadings.core.constants.Constants.Reaction.MAX_COUNT;
import static com.steadings.core.constants.Constants.Reaction.MAX_FAVOR;
import static com.steadings.core.constants.Constants.Reaction.MAX_LANDMARK_LIMIT;
import static com.steadings.core.constants.Constants.Reaction.MAX_RULES;
import static com.steadings.core.constants.Constants.Reaction.MAX_SECONDS;
import static com.steadings.core.constants.Constants.Reaction.MAX_SPAWN_HEIGHT;
import static com.steadings.core.constants.Constants.Reaction.MAX_SPAWN_REACH;
import static com.steadings.core.constants.Constants.Reaction.MAX_TEXT;
import static com.steadings.core.constants.Constants.Reaction.RULE_FIELDS;
import static com.steadings.core.constants.Constants.Reaction.SAVED_NAME;
import static com.steadings.core.constants.Constants.Reaction.SPAWN_COOLDOWN;
import static com.steadings.core.constants.Constants.Reaction.STANDING_BOUND;
import static com.steadings.core.constants.Constants.Reaction.STANDING_FIELDS;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.steadings.core.constants.Enums.Audience;
import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.core.constants.Enums.Scope;
import com.steadings.core.errors.exceptions.FailureException;
import com.steadings.features.reaction.domain.entities.ActionEntity;
import com.steadings.features.reaction.domain.entities.AttackActionEntity;
import com.steadings.features.reaction.domain.entities.CommandActionEntity;
import com.steadings.features.reaction.domain.entities.ConditionEntity;
import com.steadings.features.reaction.domain.entities.FavorActionEntity;
import com.steadings.features.reaction.domain.entities.FleeActionEntity;
import com.steadings.features.reaction.domain.entities.LeaveActionEntity;
import com.steadings.features.reaction.domain.entities.LimitsEntity;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.reaction.domain.entities.RuleEntity;
import com.steadings.features.reaction.domain.entities.SayActionEntity;
import com.steadings.features.reaction.domain.entities.SpawnActionEntity;
import com.steadings.features.reaction.domain.entities.TargetsEntity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Reads the "reactions" of a landmark definition. Unlike elsewhere in the file an unknown field is
 * a mistake here: a misspelt "once" would hand out a reward again and again.
 */
public final class ReactionParser {

    /** The bounds of the file being read, which its conditions must lie within. */
    private LimitsEntity limits = LimitsEntity.USUAL;

    /** Whether the landmark has residents for a slot name. */
    private final Predicate<String> slots;

    /** Gives the top-level keys of an SNBT compound. */
    private final Function<String, Set<String>> snbtKeys;

    /** Where odd but allowed input is reported. */
    private final List<String> warnings;

    /**
     * Reads rules for a landmark with these resident slots and reports odd but allowed input to
     * {@code warnings}. {@code snbtKeys} gives the top-level keys of an SNBT compound and throws
     * IllegalArgumentException when the text is not one.
     */
    public ReactionParser(
            Predicate<String> slots,
            Function<String, Set<String>> snbtKeys,
            List<String> warnings) {
        this.slots = slots;
        this.snbtKeys = snbtKeys;
        this.warnings = warnings;
    }

    /**
     * Reads a landmark's "reactions", throwing IllegalArgumentException that names what is wrong.
     */
    public ReactionsEntity parse(JsonElement value) {
        JsonObject root = object("reactions: ", value);
        known(
                "reactions: ",
                root,
                Set.of("attacked", "died", "destroyed", "reinforcements", "standing"));
        // Read first: a rule's standing condition has to lie within the range.
        limits = limits(root);
        return new ReactionsEntity(
                rules(root, LandmarkEventKind.ATTACKED),
                rules(root, LandmarkEventKind.DIED),
                rules(root, LandmarkEventKind.DESTROYED),
                root.toString(),
                limits,
                Optional.empty());
    }

    /** The rules of a landmark that has a name, which is saved with them. */
    public static ReactionsEntity named(ReactionsEntity read, String name) {
        JsonObject source = JsonParser.parseString(read.source()).getAsJsonObject();
        source.addProperty(SAVED_NAME, name);
        return new ReactionsEntity(
                read.attacked(),
                read.died(),
                read.destroyed(),
                source.toString(),
                read.limits(),
                Optional.of(name));
    }

    /**
     * Reads what was saved with a generated landmark, which passed the full checks when its file
     * was read.
     *
     * @throws IllegalArgumentException when this version cannot read it
     */
    public static ReactionsEntity stored(String source) {
        if (source.isEmpty()) return ReactionsEntity.NONE;
        try {
            JsonElement saved = JsonParser.parseString(source);
            // The name is the landmark's, not one of the rules, so it is taken off before reading.
            JsonElement name =
                    saved.isJsonObject() ? saved.getAsJsonObject().remove(SAVED_NAME) : null;
            ReactionsEntity read =
                    new ReactionParser(slot -> true, snbt -> Set.of(), new ArrayList<>())
                            .parse(saved);
            if (name == null) return read;
            if (!name.isJsonPrimitive() || !name.getAsJsonPrimitive().isString())
                throw FailureException.unreadable("the saved name is not text", null);
            return named(read, name.getAsString());
        } catch (com.google.gson.JsonParseException unreadable) {
            throw FailureException.unreadable(unreadable.getMessage(), unreadable);
        }
    }

    /** The bounds the landmark sets; what is not written stays as usual. */
    private LimitsEntity limits(JsonObject root) {
        LimitsEntity usual = LimitsEntity.USUAL;
        String where = "reactions: ";
        JsonObject arriving = section(root, "reinforcements", Set.of("reach", "height", "limit"));
        JsonObject standing = section(root, "standing", Set.of("min", "max"));
        return new LimitsEntity(
                integer(where, arriving, "reach", usual.reach(), 1, MAX_SPAWN_REACH),
                integer(where, arriving, "height", usual.height(), 0, MAX_SPAWN_HEIGHT),
                integer(where, arriving, "limit", usual.alive(), 1, MAX_LANDMARK_LIMIT),
                integer(where, standing, "min", usual.minStanding(), -STANDING_BOUND, 0),
                integer(where, standing, "max", usual.maxStanding(), 0, STANDING_BOUND));
    }

    /** An optional object of settings, empty when it is not written. */
    private JsonObject section(JsonObject root, String name, Set<String> fields) {
        if (!root.has(name)) return new JsonObject();
        String where = "reactions: \"" + name + "\": ";
        JsonObject section = object(where, root.get(name));
        known(where, section, fields);
        return section;
    }

    /** Reads the rules of one kind of event. */
    private List<RuleEntity> rules(JsonObject root, LandmarkEventKind kind) {
        String name = kind.name().toLowerCase(Locale.ROOT);
        JsonElement value = root.get(name);
        if (value == null) return List.of();
        if (!value.isJsonArray() || value.getAsJsonArray().size() > MAX_RULES) {
            throw FailureException.invalid(
                    "reactions: \""
                            + name
                            + "\" must be a list of at most "
                            + MAX_RULES
                            + " rules");
        }
        List<RuleEntity> rules = new ArrayList<>();
        for (JsonElement entry : value.getAsJsonArray()) {
            String where = "reactions, " + name + " rule " + (rules.size() + 1) + ": ";
            rules.add(rule(where, kind, object(where, entry)));
        }
        return rules;
    }

    /** Reads one rule and fills in its defaults. */
    private RuleEntity rule(String where, LandmarkEventKind kind, JsonObject rule) {
        known(where, rule, RULE_FIELDS);
        boolean destroyedEvent = kind == LandmarkEventKind.DESTROYED;
        Set<String> of = Set.of();
        if (rule.has("of")) {
            if (destroyedEvent)
                throw FailureException.invalid(
                        where + "\"of\" does not apply, no resident is destroyed");
            of = slotNames(where, "of", rule.get("of"));
        }
        List<ActionEntity> actions = actions(where, kind, Optional.ofNullable(rule.get("then")));
        boolean spawns = actions.stream().anyMatch(SpawnActionEntity.class::isInstance);
        Optional<Scope> once =
                rule.has("once")
                        ? Optional.of(scope(where, "once", rule.get("once")))
                        : Optional.empty();
        int cooldown =
                integer(
                        where,
                        rule,
                        "cooldownSeconds",
                        spawns
                                ? SPAWN_COOLDOWN
                                : kind == LandmarkEventKind.ATTACKED ? ATTACKED_COOLDOWN : 0,
                        0,
                        MAX_SECONDS);
        Scope cooldownPer =
                rule.has("cooldownPer")
                        ? scope(where, "cooldownPer", rule.get("cooldownPer"))
                        : spawns ? Scope.LANDMARK : Scope.PLAYER;
        if (spawns && cooldownPer == Scope.PLAYER) {
            throw FailureException.invalid(
                    where + "a rule that spawns shares its cooldown by \"landmark\"");
        }
        boolean repeatable = bool(where, rule, "repeatable", false);
        if (repeatable && once.isPresent()) {
            throw FailureException.invalid(
                    where + "\"once\" and \"repeatable\" contradict each other");
        }
        // A destroyed rule can only ever fire once; the others fire as often as residents are hit
        // or die.
        if (!destroyedEvent && once.isEmpty()) {
            if (!repeatable && actions.stream().anyMatch(CommandActionEntity.class::isInstance)) {
                throw FailureException.invalid(
                        where
                                + "its command can run again and again: set \"once\", or \"repeatable\": true "
                                + "if that is meant");
            }
            if (actions.stream()
                    .anyMatch(action ->
                            action instanceof FavorActionEntity favor && favor.amount() > 0)) {
                warnings.add(
                        where
                                + "standing can be farmed, because without \"once\" this gives favor every time");
            }
        }
        return new RuleEntity(
                of,
                condition(where, kind, Optional.ofNullable(rule.get("if"))),
                once,
                cooldown,
                cooldownPer,
                repeatable,
                actions);
    }

    /** Reads the {@code if} part of a rule. */
    private ConditionEntity condition(
            String where, LandmarkEventKind kind, Optional<JsonElement> written) {
        if (written.isEmpty()) return ConditionEntity.NONE;
        JsonObject condition = object(where + "\"if\": ", written.get());
        known(where + "\"if\": ", condition, CONDITION_FIELDS);
        Optional<Integer> atLeast = Optional.empty();
        Optional<Integer> atMost = Optional.empty();
        if (condition.has("standing")) {
            JsonObject standing = object(where + "\"standing\": ", condition.get("standing"));
            known(where + "\"standing\": ", standing, STANDING_FIELDS);
            atLeast = standingBound(where, standing, "atLeast");
            atMost = standingBound(where, standing, "atMost");
            if (atLeast.isEmpty() && atMost.isEmpty()) {
                throw FailureException.invalid(
                        where + "\"standing\" needs \"atLeast\" or \"atMost\"");
            }
            if (atLeast.isPresent() && atMost.isPresent() && atLeast.get() > atMost.get()) {
                throw FailureException.invalid(
                        where + "\"atLeast\" is above \"atMost\", so this never holds");
            }
        }
        Optional<Boolean> destroyed = Optional.empty();
        if (condition.has("destroyed")) {
            if (kind == LandmarkEventKind.DESTROYED) {
                throw FailureException.invalid(
                        where + "\"destroyed\" does not apply to the destruction itself");
            }
            destroyed = Optional.of(bool(where, condition, "destroyed", false));
        }
        return new ConditionEntity(atLeast, atMost, destroyed);
    }

    /** One optional bound of a standing condition. */
    private Optional<Integer> standingBound(String where, JsonObject standing, String field) {
        return standing.has(field)
                ? Optional.of(
                        integer(
                                where,
                                standing,
                                field,
                                0,
                                limits.minStanding(),
                                limits.maxStanding()))
                : Optional.empty();
    }

    /** Reads the actions of a rule. */
    private List<ActionEntity> actions(
            String where, LandmarkEventKind kind, Optional<JsonElement> written) {
        JsonElement value = written.orElse(JsonNull.INSTANCE);
        if (!value.isJsonArray()
                || value.getAsJsonArray().isEmpty()
                || value.getAsJsonArray().size() > MAX_ACTIONS) {
            throw FailureException.invalid(
                    where + "\"then\" must be a list of 1 to " + MAX_ACTIONS + " actions");
        }
        List<ActionEntity> actions = new ArrayList<>();
        for (JsonElement entry : value.getAsJsonArray()) {
            String at = where + "action " + (actions.size() + 1) + ": ";
            actions.add(action(at, kind, object(at, entry)));
        }
        return actions;
    }

    /** Reads one action according to its {@code do} field. */
    private ActionEntity action(String where, LandmarkEventKind kind, JsonObject action) {
        String name = text(where, action, "do", 32);
        switch (name) {
            case "say" -> {
                known(where, action, Set.of("do", "speaker", "text", "to"));
                Optional<String> speaker =
                        action.has("speaker")
                                ? Optional.of(slot(where, "speaker", action.get("speaker")))
                                : Optional.empty();
                Audience to =
                        action.has("to") ? audience(where, action.get("to")) : Audience.PLAYER;
                return new SayActionEntity(speaker, text(where, action, "text", MAX_TEXT), to);
            }
            case "favor" -> {
                known(where, action, Set.of("do", "amount"));
                int amount = integer(where, action, "amount", 0, -MAX_FAVOR, MAX_FAVOR);
                if (amount == 0)
                    throw FailureException.invalid(
                            where + "\"amount\" must be a number other than 0");
                return new FavorActionEntity(amount);
            }
            case "spawn" -> {
                return spawn(where, action);
            }
            case "leave" -> {
                known(where, action, Set.of("do", "who"));
                return new LeaveActionEntity(
                        targets(where, kind, Optional.ofNullable(action.get("who"))));
            }
            case "command" -> {
                known(where, action, Set.of("do", "command"));
                return new CommandActionEntity(text(where, action, "command", MAX_COMMAND));
            }
            case "attack" -> {
                known(where, action, Set.of("do", "who", "seconds", "permanent", "ignoreHome"));
                Optional<Integer> seconds = duration(where, action);
                boolean ignoreHome = bool(where, action, "ignoreHome", false);
                if (ignoreHome && seconds.isPresent()) {
                    throw FailureException.invalid(
                            where + "\"ignoreHome\" needs \"permanent\": true");
                }
                return new AttackActionEntity(
                        targets(where, kind, Optional.ofNullable(action.get("who"))),
                        seconds,
                        ignoreHome);
            }
            case "flee" -> {
                known(where, action, Set.of("do", "who", "seconds", "permanent"));
                return new FleeActionEntity(
                        targets(where, kind, Optional.ofNullable(action.get("who"))),
                        duration(where, action));
            }
            default ->
                    throw FailureException.invalid(
                            where
                                    + "\"do\" must be one of say, favor, spawn, leave, command, attack, flee");
        }
    }

    /** Reads a spawn action. */
    private ActionEntity spawn(String where, JsonObject action) {
        known(where, action, Set.of("do", "entity", "nbt", "count", "maxAlive", "at", "attack"));
        String entity = text(where, action, "entity", 256);
        if (!RESOURCE_ID.matcher(entity).matches()) {
            throw FailureException.invalid(
                    where + "\"entity\" must be an id such as \"minecraft:pillager\"");
        }
        Optional<String> nbt = Optional.empty();
        if (action.has("nbt")) {
            nbt = Optional.of(text(where, action, "nbt", MAX_COMMAND));
            try {
                var unused = snbtKeys.apply(nbt.get()); // Only to check that it parses.
            } catch (IllegalArgumentException invalid) {
                throw FailureException.within(where + "bad \"nbt\": ", invalid);
            }
        }
        int count = integer(where, action, "count", 1, 1, MAX_COUNT);
        int maxAlive = integer(where, action, "maxAlive", count, count, MAX_ALIVE);
        Optional<String> at =
                action.has("at")
                        ? Optional.of(slot(where, "at", action.get("at")))
                        : Optional.empty();
        return new SpawnActionEntity(
                entity, nbt, count, maxAlive, at, bool(where, action, "attack", false));
    }

    /** How long an attack or flight lasts, empty when it is permanent. */
    private static Optional<Integer> duration(String where, JsonObject action) {
        boolean permanent = bool(where, action, "permanent", false);
        if (permanent && action.has("seconds")) {
            throw FailureException.invalid(where + "set either \"seconds\" or \"permanent\"");
        }
        return permanent
                ? Optional.empty()
                : Optional.of(integer(where, action, "seconds", DEFAULT_SECONDS, 1, MAX_SECONDS));
    }

    /** Reads {@code who}: slot names, every resident, or the one it happened to. */
    private TargetsEntity targets(
            String where, LandmarkEventKind kind, Optional<JsonElement> written) {
        if (written.isEmpty())
            throw FailureException.invalid(
                    where + "needs \"who\": a slot name, a list, \"*\" or \"self\"");
        JsonElement value = written.get();
        Set<String> named = new LinkedHashSet<>();
        boolean all = false;
        boolean self = false;
        for (JsonElement entry :
                value.isJsonArray() ? value.getAsJsonArray().asList() : List.of(value)) {
            if (!isString(entry))
                throw FailureException.invalid(where + "\"who\" must hold slot names");
            switch (entry.getAsString()) {
                case "*" -> all = true;
                case "self" -> self = true;
                default -> named.add(slot(where, "who", entry));
            }
        }
        if (self && kind == LandmarkEventKind.DESTROYED) {
            throw FailureException.invalid(
                    where + "\"self\" is nobody when a landmark is destroyed");
        }
        if (!all && !self && named.isEmpty())
            throw FailureException.invalid(where + "\"who\" is empty");
        return new TargetsEntity(named, all, self);
    }

    /** One slot name or a list of them, which must not be empty. */
    private Set<String> slotNames(String where, String field, JsonElement value) {
        Set<String> names = new LinkedHashSet<>();
        for (JsonElement entry :
                value.isJsonArray() ? value.getAsJsonArray().asList() : List.of(value)) {
            names.add(slot(where, field, entry));
        }
        if (names.isEmpty()) throw FailureException.invalid(where + "\"" + field + "\" is empty");
        return names;
    }

    /** A name that must be a slot under {@code residents}. */
    private String slot(String where, String field, JsonElement value) {
        if (!isString(value) || !slots.test(value.getAsString())) {
            throw FailureException.invalid(
                    where + "\"" + field + "\" must name a slot under \"residents\", not " + value);
        }
        return value.getAsString();
    }

    /** Reads who hears a chat line. */
    private static Audience audience(String where, JsonElement value) {
        if (isString(value)) {
            for (Audience audience : Audience.values()) {
                if (audience.name().toLowerCase(Locale.ROOT).equals(value.getAsString()))
                    return audience;
            }
        }
        throw FailureException.invalid(where + "\"to\" must be \"player\" or \"all\"");
    }

    /** Reads whether something counts for each player or for the landmark. */
    private static Scope scope(String where, String field, JsonElement value) {
        if (isString(value)) {
            for (Scope scope : Scope.values()) {
                if (scope.name().toLowerCase(Locale.ROOT).equals(value.getAsString())) return scope;
            }
        }
        throw FailureException.invalid(
                where + "\"" + field + "\" must be \"player\" or \"landmark\"");
    }

    /** Requires a JSON object. */
    private static JsonObject object(String where, JsonElement value) {
        if (!value.isJsonObject()) throw FailureException.invalid(where + "must be an object");
        return value.getAsJsonObject();
    }

    /** Rejects a field that is not known, so that a misspelling is not ignored. */
    private static void known(String where, JsonObject object, Set<String> fields) {
        for (String field : object.keySet()) {
            if (!fields.contains(field))
                throw FailureException.invalid(where + "unknown field \"" + field + "\"");
        }
    }

    /** Whether a JSON value is a string. */
    private static boolean isString(JsonElement value) {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isString();
    }

    /** A required text field with a longest length. */
    private static String text(String where, JsonObject object, String field, int max) {
        JsonElement value = object.get(field);
        if (value == null
                || !isString(value)
                || value.getAsString().isBlank()
                || value.getAsString().length() > max) {
            throw FailureException.invalid(
                    where + "\"" + field + "\" must be text of at most " + max + " characters");
        }
        return value.getAsString();
    }

    /** A true or false field with a default. */
    private static boolean bool(String where, JsonObject object, String field, boolean fallback) {
        JsonElement value = object.get(field);
        if (value == null) return fallback;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw FailureException.invalid(where + "\"" + field + "\" must be true or false");
        }
        return value.getAsBoolean();
    }

    /** A whole number field with a default and a range. */
    private static int integer(
            String where, JsonObject object, String field, int fallback, int min, int max) {
        JsonElement value = object.get(field);
        if (value == null) return fallback;
        String message =
                where + "\"" + field + "\" must be a whole number from " + min + " to " + max;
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
}
