package com.steadings.features.reaction.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.steadings.core.constants.Enums.Scope;
import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.Condition;
import com.steadings.features.reaction.domain.Reactions;
import com.steadings.features.reaction.domain.Rule;
import com.steadings.features.reaction.domain.Standing;
import com.steadings.features.reaction.domain.Targets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ReactionParserTest {
    private final List<String> warnings = new ArrayList<>();
    private final ReactionParser parser =
            new ReactionParser(
                    Set.of("guard", "captive")::contains,
                    snbt -> {
                        if (!snbt.startsWith("{"))
                            throw new IllegalArgumentException("expected a compound");
                        return Set.of();
                    },
                    warnings);

    private Reactions parse(String json) {
        return parser.parse(JsonParser.parseString(json.replace('\'', '"')));
    }

    private Rule rule(String kind, String fields) {
        Reactions reactions = parse("{'" + kind + "': [{" + fields + "}]}");
        return kind.equals("attacked")
                ? reactions.attacked().get(0)
                : kind.equals("died") ? reactions.died().get(0) : reactions.destroyed().get(0);
    }

    private String refused(String kind, String fields) {
        return assertThrows(IllegalArgumentException.class, () -> rule(kind, fields)).getMessage();
    }

    private static final String FAVOR = "'then': [{'do': 'favor', 'amount': -1}]";

    @Nested
    @DisplayName("Method parse() behaves correctly")
    class ParseMethod {
        @Test
        void parseChoosesDefaultsByEventAndActions() {
            assertEquals(10, rule("attacked", FAVOR).cooldownSeconds());
            assertEquals(0, rule("died", FAVOR).cooldownSeconds());
            assertEquals(Scope.PLAYER, rule("died", FAVOR).cooldownPer());
            Rule spawns =
                    rule("attacked", "'then': [{'do': 'spawn', 'entity': 'minecraft:pillager'}]");
            assertEquals(60, spawns.cooldownSeconds());
            assertEquals(Scope.LANDMARK, spawns.cooldownPer());
            assertEquals(
                    new Action.Spawn(
                            "minecraft:pillager", Optional.empty(), 1, 1, Optional.empty(), false),
                    spawns.then().get(0));
        }

        @Test
        void parseReadsEveryActionInOrder() {
            Rule rule =
                    rule(
                            "died",
                            "'of': 'guard', 'once': 'player', 'if': {'standing': {'atLeast': -5, 'atMost': 5}, 'destroyed': true},"
                                    + " 'then': [{'do': 'say', 'speaker': 'captive', 'text': 'Thanks'}, {'do': 'command', 'command': 'say hi'},"
                                    + " {'do': 'leave', 'who': 'self'}, {'do': 'attack', 'who': '*', 'permanent': true, 'ignoreHome': true},"
                                    + " {'do': 'flee', 'who': ['guard', 'captive']}]");

            assertEquals(Set.of("guard"), rule.of());
            assertEquals(Optional.of(Scope.PLAYER), rule.once());
            assertEquals(
                    new Condition(Optional.of(-5), Optional.of(5), Optional.of(true)),
                    rule.condition());
            assertEquals(
                    List.of(
                            new Action.Say(Optional.of("captive"), "Thanks"),
                            new Action.Command("say hi"),
                            new Action.Leave(new Targets(Set.of(), false, true)),
                            new Action.Attack(
                                    new Targets(Set.of(), true, false), Optional.empty(), true),
                            new Action.Flee(
                                    new Targets(Set.of("guard", "captive"), false, false),
                                    Optional.of(60))),
                    rule.then());
        }

        @Test
        void parseRequiresARepeatableCommandToSaySo() {
            String command = "'then': [{'do': 'command', 'command': 'say hi'}]";

            assertTrue(refused("died", command).contains("repeatable"));
            assertTrue(refused("attacked", command).contains("repeatable"));
            assertTrue(rule("died", "'repeatable': true, " + command).repeatable());
            rule("died", "'once': 'landmark', " + command);
            rule("destroyed", command);
            refused("died", "'once': 'landmark', 'repeatable': true, " + command);
        }

        @Test
        void parseReportsFavorThatCanBeFarmed() {
            rule("died", "'then': [{'do': 'favor', 'amount': 1}]");

            assertEquals(1, warnings.size());
        }

        @Test
        void parseDoesNotReportFavorThatCannotBeFarmed() {
            rule("died", "'once': 'player', 'then': [{'do': 'favor', 'amount': 1}]");
            rule("destroyed", "'then': [{'do': 'favor', 'amount': 1}]");
            rule("died", FAVOR);

            assertEquals(List.of(), warnings);
        }

        @Test
        void parseRefusesMistakes() {
            refused("died", "'onec': 'player', " + FAVOR);
            refused("died", "'of': 'nobody', " + FAVOR);
            refused("died", "'if': {'standing': {}}, " + FAVOR);
            refused("died", "'if': {'standing': {'atLeast': 2, 'atMost': 1}}, " + FAVOR);
            refused("died", "'if': {'standing': {'atLeast': 101}}, " + FAVOR);
            refused("died", "'once': 'always', " + FAVOR);
            refused("died", "'then': []");
            refused("died", "'then': [{'do': 'dance'}]");
            refused("died", "'then': [{'do': 'favor', 'amount': 0}]");
            refused("died", "'then': [{'do': 'say', 'text': ' '}]");
            refused("died", "'then': [{'do': 'say', 'speaker': 'nobody', 'text': 'a'}]");
            refused("died", "'then': [{'do': 'flee'}]");
            refused("died", "'then': [{'do': 'flee', 'who': []}]");
            refused(
                    "died",
                    "'then': [{'do': 'flee', 'who': 'guard', 'seconds': 5, 'permanent': true}]");
            refused("died", "'then': [{'do': 'attack', 'who': 'guard', 'ignoreHome': true}]");
            refused("died", "'then': [{'do': 'spawn', 'entity': 'pillager'}]");
            refused(
                    "died",
                    "'then': [{'do': 'spawn', 'entity': 'a:b', 'count': 3, 'maxAlive': 2}]");
            refused("died", "'then': [{'do': 'spawn', 'entity': 'a:b', 'nbt': 'x'}]");
            refused("died", "'cooldownPer': 'player', 'then': [{'do': 'spawn', 'entity': 'a:b'}]");
        }

        @Test
        void parseRefusesWhatDestructionCannotHave() {
            refused("destroyed", "'of': 'guard', " + FAVOR);
            refused("destroyed", "'if': {'destroyed': true}, " + FAVOR);
            refused("destroyed", "'then': [{'do': 'leave', 'who': 'self'}]");
        }

        @Test
        void parseRefusesUnknownEventsAndTooManyRules() {
            assertThrows(IllegalArgumentException.class, () -> parse("{'healed': []}"));
            assertThrows(
                    IllegalArgumentException.class,
                    () ->
                            parse(
                                    "{'died': ["
                                            + String.join(
                                                    ",",
                                                    java.util.Collections.nCopies(
                                                            17, "{" + FAVOR + "}"))
                                            + "]}"));
        }
    }

    @Nested
    @DisplayName("Method holds() behaves correctly")
    class HoldsMethod {
        @Test
        void holdsIsTrueOnlyWithinTheConditionsBounds() {
            Condition condition =
                    new Condition(Optional.of(-5), Optional.of(5), Optional.of(false));

            assertTrue(condition.holds(-5, false));
            assertTrue(condition.holds(5, false));
            assertTrue(
                    !condition.holds(6, false)
                            && !condition.holds(-6, false)
                            && !condition.holds(0, true));
        }
    }

    @Nested
    @DisplayName("Method stored() behaves correctly")
    class StoredMethod {
        @Test
        void storedReadsWhatWasSavedTheSameAgain() {
            Reactions read = parse("{'died': [{'of': 'guard', " + FAVOR + "}]}");

            assertEquals(read, ReactionParser.stored(read.source()));
            assertEquals(Reactions.NONE, ReactionParser.stored(""));
            assertThrows(
                    IllegalArgumentException.class,
                    () -> ReactionParser.stored("{'healed': []}".replace('\'', '"')));
            assertThrows(IllegalArgumentException.class, () -> ReactionParser.stored("{"));
        }

        @Test
        void storedKeepsUnreadableTextWithoutRules() {
            Reactions kept = Reactions.unreadable("{\"healed\": []}");

            assertTrue(kept.isEmpty());
            assertEquals("{\"healed\": []}", kept.source());
        }
    }

    @Nested
    @DisplayName("Method add() behaves correctly")
    class AddMethod {
        @Test
        void addKeepsStandingWithinItsBounds() {
            assertEquals(100, Standing.add(90, 200));
            assertEquals(-100, Standing.add(-90, -200));
            assertEquals(3, Standing.add(1, 2));
        }
    }
}
