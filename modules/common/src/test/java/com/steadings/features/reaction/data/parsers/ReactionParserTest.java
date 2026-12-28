package com.steadings.features.reaction.data.parsers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.steadings.core.constants.Enums.Audience;
import com.steadings.core.constants.Enums.Scope;
import com.steadings.features.reaction.domain.entities.AttackActionEntity;
import com.steadings.features.reaction.domain.entities.CommandActionEntity;
import com.steadings.features.reaction.domain.entities.ConditionEntity;
import com.steadings.features.reaction.domain.entities.FleeActionEntity;
import com.steadings.features.reaction.domain.entities.LeaveActionEntity;
import com.steadings.features.reaction.domain.entities.LimitsEntity;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.reaction.domain.entities.RuleEntity;
import com.steadings.features.reaction.domain.entities.SayActionEntity;
import com.steadings.features.reaction.domain.entities.SpawnActionEntity;
import com.steadings.features.reaction.domain.entities.TargetsEntity;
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

    private ReactionsEntity parse(String json) {
        return parser.parse(JsonParser.parseString(json.replace('\'', '"')));
    }

    private RuleEntity rule(String kind, String fields) {
        ReactionsEntity reactions = parse("{'" + kind + "': [{" + fields + "}]}");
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
        void parseAcceptsEveryLimitAtItsBounds() {
            assertEquals(
                    new LimitsEntity(1, 0, 1, -10_000, 0),
                    parse(
                                    "{'reinforcements': {'reach': 1, 'height': 0, 'limit': 1},"
                                            + " 'standing': {'min': -10000, 'max': 0}}")
                            .limits());
            assertEquals(
                    new LimitsEntity(16, 16, 128, 0, 10_000),
                    parse(
                                    "{'reinforcements': {'reach': 16, 'height': 16, 'limit': 128},"
                                            + " 'standing': {'min': 0, 'max': 10000}}")
                            .limits());
        }

        @Test
        void parseRejectsAnUnknownLimitSetting() {
            for (String limits :
                    List.of("'reinforcements': {'speed': 2}", "'standing': {'start': 0}")) {
                assertThrows(
                        IllegalArgumentException.class, () -> parse("{" + limits + "}"), limits);
            }
        }

        @Test
        void parseGivesTheUsualLimitsAndReadsWrittenOnesBackFromTheSavedText() {
            ReactionsEntity written =
                    parse(
                            "{'reinforcements': {'reach': 8, 'height': 0, 'limit': 3},"
                                    + " 'standing': {'min': -5, 'max': 500}}");

            assertEquals(LimitsEntity.USUAL, parse("{}").limits());
            assertEquals(new LimitsEntity(8, 0, 3, -5, 500), written.limits());
            assertEquals(written.limits(), ReactionParser.stored(written.source()).limits());
        }

        @Test
        void parseChecksAStandingConditionAgainstTheLandmarksRange() {
            String rule = "'attacked': [{'if': {'standing': {'atLeast': 150}}, " + FAVOR + "}]";

            assertEquals(1, parse("{'standing': {'max': 200}, " + rule + "}").attacked().size());
            assertThrows(IllegalArgumentException.class, () -> parse("{" + rule + "}"));
        }

        @Test
        void parseRejectsLimitsOutOfBounds() {
            for (String limits :
                    List.of(
                            "'reinforcements': {'reach': 0}",
                            "'reinforcements': {'height': 17}",
                            "'reinforcements': {'limit': 129}",
                            "'standing': {'min': 1}",
                            "'standing': {'max': -1}",
                            "'reinforcements': []")) {
                assertThrows(
                        IllegalArgumentException.class, () -> parse("{" + limits + "}"), limits);
            }
        }

        @Test
        void parseChoosesDefaultsByEventAndActions() {
            assertEquals(10, rule("attacked", FAVOR).cooldownSeconds());
            assertEquals(0, rule("died", FAVOR).cooldownSeconds());
            assertEquals(Scope.PLAYER, rule("died", FAVOR).cooldownPer());
            RuleEntity spawns =
                    rule("attacked", "'then': [{'do': 'spawn', 'entity': 'minecraft:pillager'}]");
            assertEquals(60, spawns.cooldownSeconds());
            assertEquals(Scope.LANDMARK, spawns.cooldownPer());
            assertEquals(
                    new SpawnActionEntity(
                            "minecraft:pillager", Optional.empty(), 1, 1, Optional.empty(), false),
                    spawns.then().get(0));
        }

        @Test
        void parseReadsEveryActionInOrder() {
            RuleEntity rule =
                    rule(
                            "died",
                            "'of': 'guard', 'once': 'player', 'if': {'standing': {'atLeast': -5, 'atMost': 5}, 'destroyed': true},"
                                    + " 'then': [{'do': 'say', 'speaker': 'captive', 'text': 'Thanks'}, {'do': 'command', 'command': 'say hi'},"
                                    + " {'do': 'leave', 'who': 'self'}, {'do': 'attack', 'who': '*', 'permanent': true, 'ignoreHome': true},"
                                    + " {'do': 'flee', 'who': ['guard', 'captive']}]");

            assertEquals(Set.of("guard"), rule.of());
            assertEquals(Optional.of(Scope.PLAYER), rule.once());
            assertEquals(
                    new ConditionEntity(Optional.of(-5), Optional.of(5), Optional.of(true)),
                    rule.condition());
            assertEquals(
                    List.of(
                            new SayActionEntity(Optional.of("captive"), "Thanks", Audience.PLAYER),
                            new CommandActionEntity("say hi"),
                            new LeaveActionEntity(new TargetsEntity(Set.of(), false, true)),
                            new AttackActionEntity(
                                    new TargetsEntity(Set.of(), true, false),
                                    Optional.empty(),
                                    true),
                            new FleeActionEntity(
                                    new TargetsEntity(Set.of("guard", "captive"), false, false),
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
        void parseReadsWhoHearsALine() {
            assertEquals(
                    new SayActionEntity(Optional.empty(), "x", Audience.ALL),
                    rule("destroyed", "'then': [{'do': 'say', 'text': 'x', 'to': 'all'}]")
                            .then()
                            .get(0));
            assertEquals(
                    new SayActionEntity(Optional.empty(), "x", Audience.PLAYER),
                    rule("destroyed", "'then': [{'do': 'say', 'text': 'x', 'to': 'player'}]")
                            .then()
                            .get(0));
        }

        @Test
        void parseRefusesAnUnknownHearer() {
            for (String to : List.of("'everyone'", "'ALL'", "true", "null")) {
                assertTrue(
                        refused(
                                        "destroyed",
                                        "'then': [{'do': 'say', 'text': 'x', 'to': " + to + "}]")
                                .contains("\"to\""),
                        to);
            }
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
    @DisplayName("Method stored() behaves correctly")
    class StoredMethod {
        @Test
        void storedReadsWhatWasSavedTheSameAgain() {
            ReactionsEntity read = parse("{'died': [{'of': 'guard', " + FAVOR + "}]}");

            assertEquals(read, ReactionParser.stored(read.source()));
            assertEquals(ReactionsEntity.NONE, ReactionParser.stored(""));
            assertThrows(
                    IllegalArgumentException.class,
                    () -> ReactionParser.stored("{'healed': []}".replace('\'', '"')));
            assertThrows(IllegalArgumentException.class, () -> ReactionParser.stored("{"));
        }

        @Test
        void storedKeepsTheNameSavedWithTheRules() {
            ReactionsEntity named =
                    ReactionParser.named(
                            parse("{'died': [{'of': 'guard', " + FAVOR + "}]}"), "Old Tower");

            assertEquals(named, ReactionParser.stored(named.source()));
            assertEquals(Optional.of("Old Tower"), ReactionParser.stored(named.source()).name());
            assertEquals(Optional.empty(), ReactionParser.stored("{}").name());
        }

        @Test
        void storedKeepsWhoHearsALine() {
            ReactionsEntity read =
                    parse("{'destroyed': [{'then': [{'do': 'say', 'text': 'x', 'to': 'all'}]}]}");

            assertEquals(read, ReactionParser.stored(read.source()));
        }

        @Test
        void storedRefusesASavedNameThatIsNotText() {
            for (String saved : List.of("{'name': null}", "{'name': {}}", "{'name': 5}")) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ReactionParser.stored(saved.replace('\'', '"')),
                        saved);
            }
        }

        @Test
        void parseRefusesANameWrittenAmongTheRules() {
            assertThrows(IllegalArgumentException.class, () -> parse("{'name': 'Tower'}"));
        }
    }

    @Nested
    @DisplayName("Method parse() behaves correctly when a field is missing")
    class ParseMissingFields {
        @Test
        void parseNamesWhatAMissingFieldNeeds() {
            for (String[] missing :
                    new String[][] {
                        {
                            "'if': {}",
                            "reactions, died rule 1: \"then\" must be a list of 1 to 8 actions"
                        },
                        {
                            "'then': [{}]",
                            "reactions, died rule 1: action 1: \"do\" must be text of at most 32 characters"
                        },
                        {
                            "'then': [{'do': 'say'}]",
                            "reactions, died rule 1: action 1: \"text\" must be text of at most 256 characters"
                        },
                        {
                            "'then': [{'do': 'leave'}]",
                            "reactions, died rule 1: action 1: needs \"who\": a slot name, a list, \"*\" or \"self\""
                        },
                        {
                            "'then': [{'do': 'flee'}]",
                            "reactions, died rule 1: action 1: needs \"who\": a slot name, a list, \"*\" or \"self\""
                        },
                        {
                            "'then': [{'do': 'attack'}]",
                            "reactions, died rule 1: action 1: needs \"who\": a slot name, a list, \"*\" or \"self\""
                        },
                        {
                            "'then': [{'do': 'spawn'}]",
                            "reactions, died rule 1: action 1: \"entity\" must be text of at most 256 characters"
                        },
                        {
                            "'then': [{'do': 'command'}]",
                            "reactions, died rule 1: action 1: \"command\" must be text of at most 1000 characters"
                        },
                    }) {
                assertEquals(missing[1], refused("died", missing[0]), missing[0]);
            }
        }

        @Test
        void parseGivesTheDefaultsForARuleWithOnlyItsActions() {
            RuleEntity bare = rule("died", FAVOR);

            assertEquals(ConditionEntity.NONE, bare.condition());
            assertTrue(bare.of().isEmpty());
        }
    }
}
