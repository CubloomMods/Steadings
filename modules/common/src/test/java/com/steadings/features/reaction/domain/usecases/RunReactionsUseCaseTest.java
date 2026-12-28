package com.steadings.features.reaction.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.features.reaction.data.parsers.ReactionParser;
import com.steadings.features.reaction.domain.dtos.TriggerDto;
import com.steadings.features.reaction.domain.entities.ActionEntity;
import com.steadings.features.reaction.domain.entities.CommandActionEntity;
import com.steadings.features.reaction.domain.entities.LandmarkMemoryEntity;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.reaction.domain.entities.SayActionEntity;
import com.steadings.features.reaction.domain.entities.StepEntity;
import com.steadings.features.reaction.domain.gateways.ReactionGateway;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RunReactionsUseCaseTest {
    private static final String REWARD =
            "{'once': 'player', 'then': [{'do': 'favor', 'amount': 10},"
                    + " {'do': 'command', 'command': 'give {player} stick'}]}";

    private final LandmarkMemoryEntity memory = new LandmarkMemoryEntity();
    private final UUID player = UUID.randomUUID();
    private final Stage stage = new Stage();
    private final List<ActionEntity> failures = new ArrayList<>();

    /**
     * Records what was asked of it; "say" texts and commands appear in the log as they are done.
     */
    private static final class Stage implements ReactionGateway {
        final List<String> log = new ArrayList<>();

        /** Stands for state outside the memory that recording changes, such as a closed slot. */
        final List<String> recorded = new ArrayList<>();

        final List<String> places = new ArrayList<>();
        boolean saves = true;
        boolean saveThrows;
        String breaks = "";
        String impossible = "";

        @Override
        public Optional<StepEntity> prepare(String place, ActionEntity action) {
            places.add(place);
            String name =
                    action instanceof SayActionEntity say
                            ? say.text()
                            : ((CommandActionEntity) action).command();
            if (name.equals(impossible)) return Optional.empty();
            if (name.equals("unpreparable")) throw new IllegalStateException();
            return Optional.of(
                    new StepEntity(
                            () -> recorded.add(name),
                            () -> {
                                if (name.equals(breaks)) throw new IllegalStateException();
                                log.add(name);
                            },
                            action instanceof CommandActionEntity));
        }

        @Override
        public Runnable restorePoint() {
            List<String> before = List.copyOf(recorded);
            return () -> {
                recorded.clear();
                recorded.addAll(before);
            };
        }

        @Override
        public void changed() {}

        @Override
        public boolean save() {
            log.add("save");
            if (saveThrows) throw new IllegalStateException();
            return saves;
        }
    }

    private static String say(String text) {
        return "{'then': [{'do': 'say', 'text': '" + text + "'}]}";
    }

    private static ReactionsEntity died(String... rules) {
        String json = "{'died': [" + String.join(",", rules) + "]}";
        return new ReactionParser(slot -> true, snbt -> Set.of(), new ArrayList<>())
                .parse(JsonParser.parseString(json.replace('\'', '"')));
    }

    private void run(ReactionsEntity reactions, UUID who, String name, long now) {
        new RunReactionsUseCase()
                .execute(
                        new RunReactionsParams(
                                reactions,
                                memory,
                                new TriggerDto(
                                        LandmarkEventKind.DIED,
                                        Optional.of("bully"),
                                        Optional.ofNullable(who),
                                        Optional.ofNullable(name),
                                        false,
                                        now),
                                stage,
                                (action, failed) -> failures.add(action)));
    }

    private void run(ReactionsEntity reactions) {
        run(reactions, player, "Alex", 1000);
    }

    @Nested
    @DisplayName("Method execute() behaves correctly")
    class ExecuteMethod {
        @Test
        void executeClampsFavorToTheWrittenRange() {
            ReactionsEntity reactions =
                    new ReactionParser(slot -> true, snbt -> Set.of(), new ArrayList<>())
                            .parse(
                                    JsonParser.parseString(
                                            ("{'standing': {'min': -5}, 'died': [{'then': [{'do': 'favor',"
                                                            + " 'amount': -50}]}]}")
                                                    .replace('\'', '"')));

            run(reactions);

            assertEquals(-5, memory.standing(player));
        }

        @Test
        void executeFollowsTheOrderOfRulesAndActionsAsWritten() {
            run(
                    died(
                            say("one"),
                            "{'then': [{'do': 'say', 'text': 'two'}, {'do': 'say', 'text': 'three'}]}",
                            say("four")));

            assertEquals(List.of("one", "two", "three", "four"), stage.log);
        }

        @Test
        void executeSavesEverythingBeforeDoingAnything() {
            run(died(say("hello"), REWARD));

            assertEquals(List.of("save", "hello", "give {player} stick"), stage.log);
        }

        @Test
        void executeGivesAOnceOnlyRewardOnce() {
            run(died(REWARD));
            run(died(REWARD));

            assertEquals(10, memory.standing(player));
            assertEquals(1, stage.log.stream().filter("give {player} stick"::equals).count());
        }

        @Test
        void executeDoesNothingAndUsesNothingUpAfterAFailedSave() {
            stage.saves = false;
            run(died(say("hello"), REWARD));

            assertEquals(List.of("save"), stage.log);
            assertEquals(List.of(), stage.recorded);
            assertEquals(0, memory.standing(player));
            assertTrue(memory.used().isEmpty());
            assertTrue(memory.coolingDown().isEmpty());

            stage.saves = true;
            run(died(say("hello"), REWARD));
            assertEquals(10, memory.standing(player));
            assertTrue(stage.log.contains("give {player} stick"));
        }

        @Test
        void executeContinuesPastAThrowingActionWithoutApplyingAnythingTwice() {
            stage.breaks = "boom";
            String rule =
                    "{'once': 'landmark', 'then': [{'do': 'favor', 'amount': 1}, {'do': 'say', 'text': 'boom'},"
                            + " {'do': 'say', 'text': 'after'}]}";

            run(died(rule));
            run(died(rule));

            assertEquals(List.of("save", "after"), stage.log);
            assertEquals(1, memory.standing(player));
            assertEquals(List.of("boom", "after"), stage.recorded);
            assertEquals(1, failures.size());
        }

        @Test
        void executeRecordsNothingAfterAnErrorWhilePreparing() {
            assertThrows(IllegalStateException.class, () -> run(died(REWARD, say("unpreparable"))));

            assertEquals(List.of(), stage.log);
            assertEquals(List.of(), stage.recorded);
            assertEquals(0, memory.standing(player));
            assertTrue(memory.used().isEmpty());
        }

        @Test
        void executeShowsEveryRuleTheStandingFromBeforeTheEvent() {
            ReactionsEntity reactions =
                    died(
                            "{'then': [{'do': 'favor', 'amount': -10}]}",
                            "{'if': {'standing': {'atMost': -10}}, 'then': [{'do': 'say', 'text': 'enough'}]}");

            run(reactions);
            assertFalse(stage.log.contains("enough"));
            run(reactions);
            assertTrue(stage.log.contains("enough"));
        }

        @Test
        void executeSharesACooldownAsTheRuleSays() {
            ReactionsEntity reactions =
                    died(
                            "{'cooldownSeconds': 10, 'then': [{'do': 'say', 'text': 'mine'}]}",
                            "{'cooldownSeconds': 10, 'cooldownPer': 'landmark', 'then': [{'do': 'say', 'text': 'ours'}]}");

            run(reactions, player, "Alex", 1000);
            run(reactions, UUID.randomUUID(), "Sam", 1199);
            run(reactions, player, "Alex", 1200);

            assertEquals(List.of("mine", "ours", "mine", "mine", "ours"), stage.log);
        }

        @Test
        void executeDoesOnlyWhatNeedsNoPlayerWhenThereIsNone() {
            run(
                    died(
                            REWARD,
                            "{'if': {'standing': {'atMost': 0}}, 'then': [{'do': 'say', 'text': 'no'}]}",
                            "{'then': [{'do': 'favor', 'amount': -1}, {'do': 'say', 'text': 'yes'}]}"),
                    null,
                    null,
                    0);

            assertEquals(List.of("yes"), stage.log);
            assertTrue(memory.used().isEmpty());
        }

        @Test
        void executeKeepsAnOfflinePlayersRewardButStillChangesFavor() {
            run(died(REWARD, "{'then': [{'do': 'favor', 'amount': 5}]}"), player, null, 0);

            assertEquals(5, memory.standing(player));
            assertTrue(memory.used().isEmpty());
        }

        @Test
        void executeDoesNotUseUpARuleThatCouldDoNothing() {
            stage.impossible = "hello";
            ReactionsEntity reactions =
                    died(
                            "{'once': 'landmark', 'cooldownSeconds': 9, 'then': [{'do': 'say', 'text': 'hello'}]}");

            run(reactions);

            assertTrue(memory.used().isEmpty());
            assertTrue(memory.coolingDown().isEmpty());
        }

        @Test
        void executeUsesNothingUpWhenSavingThrows() {
            stage.saveThrows = true;

            assertThrows(IllegalStateException.class, () -> run(died(REWARD)));

            assertEquals(List.of("save"), stage.log);
            assertEquals(List.of(), stage.recorded);
            assertEquals(0, memory.standing(player));
            assertTrue(memory.used().isEmpty());
        }

        @Test
        void executeSavesNothingAtOnceForWhatMayRepeat() {
            run(died(say("hello")));

            assertEquals(List.of("hello"), stage.log);
        }

        @Test
        void executeFiresOnceForEverybodyWhenOncePerLandmark() {
            ReactionsEntity reactions =
                    died("{'once': 'landmark', 'then': [{'do': 'say', 'text': 'first'}]}");

            run(reactions);
            run(reactions, UUID.randomUUID(), "Sam", 2000);

            assertEquals(List.of("save", "first"), stage.log);
        }

        @Test
        void executeTellsASurvivorsRuleThatTheDestructionHappened() {
            ReactionsEntity reactions =
                    died(
                            "{'if': {'destroyed': true}, 'then': [{'do': 'say', 'text': 'ruins'}]}",
                            "{'if': {'destroyed': false}, 'then': [{'do': 'say', 'text': 'standing'}]}");

            new RunReactionsUseCase()
                    .execute(
                            new RunReactionsParams(
                                    reactions,
                                    memory,
                                    new TriggerDto(
                                            LandmarkEventKind.DIED,
                                            Optional.of("bully"),
                                            Optional.of(player),
                                            Optional.of("Alex"),
                                            true,
                                            0),
                                    stage,
                                    (action, failed) -> failures.add(action)));

            assertEquals(List.of("ruins"), stage.log);
        }

        @Test
        void executeGivesEveryActionItsOwnPlace() {
            run(
                    died(
                            say("one"),
                            "{'then': [{'do': 'favor', 'amount': 1}, {'do': 'say', 'text': 'two'}]}"));

            assertEquals(List.of("died/0/0", "died/1/1"), stage.places);
        }

        @Test
        void executeKeepsARuleForAnotherSlotQuiet() {
            run(
                    died(
                            "{'of': 'guard', 'then': [{'do': 'say', 'text': 'no'}]}",
                            "{'of': 'bully', 'then': [{'do': 'say', 'text': 'yes'}]}"));

            assertEquals(List.of("yes"), stage.log);
        }
    }
}
