package com.steadings.features.reaction.usecases;

import static com.steadings.core.constants.ModConstants.TICKS_PER_SECOND;

import com.steadings.core.constants.Enums.Scope;
import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.CommandAction;
import com.steadings.features.reaction.domain.CommandText;
import com.steadings.features.reaction.domain.FavorAction;
import com.steadings.features.reaction.domain.LandmarkMemory;
import com.steadings.features.reaction.domain.Limits;
import com.steadings.features.reaction.domain.Reactions;
import com.steadings.features.reaction.domain.Rule;
import com.steadings.features.reaction.domain.RuleMark;
import com.steadings.features.reaction.domain.Step;
import com.steadings.features.reaction.domain.Trigger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Runs the rules for one event: first records everything they will change, saves it if something
 * must not happen twice, and only then acts. Rules run in the order the creator wrote them, and all
 * of them see the standing from before the event. Nothing is retried.
 */
public final class RunReactionsUseCase {

    /** Matches the rules of one event, records what they change, saves it and then acts. */
    public void execute(RunReactionsParams params) {
        Reactions reactions = params.reactions();
        LandmarkMemory memory = params.memory();
        Trigger trigger = params.trigger();
        ReactionStage stage = params.stage();
        BiConsumer<Action, RuntimeException> failed = params.failed();
        List<Rule> rules = reactions.on(trigger.kind());
        if (rules.isEmpty()) return;
        memory.forgetCooled(trigger.now());
        Runnable restoreMemory = memory.restorePoint();
        Runnable restoreStage = stage.restorePoint();
        List<PlannedAction> planned = new ArrayList<>();
        boolean durable = false;
        boolean recorded = false;
        try {
            // Before the event: what one rule gives or takes does not decide whether the next one
            // matches.
            int standing = trigger.player().map(memory::standing).orElse(0);
            for (int i = 0; i < rules.size(); i++) {
                Rule rule = rules.get(i);
                String key = trigger.kind().name().toLowerCase(Locale.ROOT) + "/" + i;
                if (!matches(rule, key, memory, trigger, standing)) continue;
                boolean acted = false;
                for (int j = 0; j < rule.then().size(); j++) {
                    Action action = rule.then().get(j);
                    Optional<Step> step =
                            action instanceof FavorAction favor
                                    ? favor(favor, params.reactions().limits(), memory, trigger)
                                    : stage.prepare(key + "/" + j, action);
                    if (step.isEmpty()) continue;
                    // At once, so that the next one sees what this one has taken up.
                    step.get().record().run();
                    planned.add(new PlannedAction(action, step.get()));
                    durable |= step.get().durable();
                    acted = true;
                }
                // A rule that could do nothing is not used up.
                if (!acted) continue;
                recorded = true;
                if (rule.once().isPresent()) {
                    memory.use(mark(key, rule.once().get(), trigger));
                    durable = true;
                }
                if (rule.cooldownSeconds() > 0) {
                    memory.cool(
                            mark(key, rule.cooldownPer(), trigger),
                            trigger.now() + rule.cooldownSeconds() * TICKS_PER_SECOND);
                }
            }
        } catch (RuntimeException broken) {
            restoreMemory.run();
            restoreStage.run();
            throw broken;
        }
        if (!recorded) return;
        stage.changed();
        boolean saved = false;
        try {
            saved = !durable || stage.save();
        } finally {
            // Also when saving threw. Nothing has happened outside, so nothing stays used up.
            if (!saved) {
                restoreMemory.run();
                restoreStage.run();
            }
        }
        if (!saved) return;
        for (PlannedAction next : planned) {
            try {
                next.step().perform().run();
            } catch (RuntimeException broken) {
                failed.accept(next.action(), broken);
            }
        }
    }

    /**
     * Whether a rule applies to what happened, with its conditions, cooldown and once-only mark.
     */
    private static boolean matches(
            Rule rule, String key, LandmarkMemory memory, Trigger trigger, int standing) {
        Optional<UUID> player = trigger.player();
        if (!rule.listensTo(trigger.slot())) return false;
        if (player.isEmpty()
                && (rule.condition().asksStanding()
                        || rule.once().filter(Scope.PLAYER::equals).isPresent())) return false;
        if (!rule.condition().holds(standing, trigger.afterDestruction())) return false;
        // A reward must not be half given, so a command that cannot name its player holds the whole
        // rule back.
        for (Action action : rule.then()) {
            if (!(action instanceof CommandAction command)) continue;
            if (CommandText.needsPlayer(command.command()) && player.isEmpty()) return false;
            if (CommandText.namesPlayer(command.command()) && trigger.name().isEmpty())
                return false;
        }
        if (rule.once().isPresent() && memory.used(mark(key, rule.once().get(), trigger)))
            return false;
        return rule.cooldownSeconds() == 0
                || !memory.cooling(mark(key, rule.cooldownPer(), trigger), trigger.now());
    }

    /** The mark of a rule, for the player or for the whole landmark. */
    private static RuleMark mark(String key, Scope scope, Trigger trigger) {
        return new RuleMark(key, scope == Scope.PLAYER ? trigger.player() : Optional.empty());
    }

    private static Optional<Step> favor(
            FavorAction favor, Limits limits, LandmarkMemory memory, Trigger trigger) {
        return trigger.player()
                .map(player ->
                        new Step(
                                () -> memory.favor(player, favor.amount(), limits),
                                Step.NOTHING,
                                false));
    }
}
