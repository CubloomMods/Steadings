package com.steadings.features.reaction.domain.usecases;

import static com.steadings.core.constants.Constants.Mod.TICKS_PER_SECOND;

import com.steadings.core.constants.Enums.Scope;
import com.steadings.features.reaction.domain.dtos.PlannedActionDto;
import com.steadings.features.reaction.domain.dtos.TriggerDto;
import com.steadings.features.reaction.domain.entities.ActionEntity;
import com.steadings.features.reaction.domain.entities.CommandActionEntity;
import com.steadings.features.reaction.domain.entities.FavorActionEntity;
import com.steadings.features.reaction.domain.entities.LandmarkMemoryEntity;
import com.steadings.features.reaction.domain.entities.LimitsEntity;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.reaction.domain.entities.RuleEntity;
import com.steadings.features.reaction.domain.entities.RuleMarkEntity;
import com.steadings.features.reaction.domain.entities.StepEntity;
import com.steadings.features.reaction.domain.formatters.CommandFormatter;
import com.steadings.features.reaction.domain.gateways.ReactionGateway;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Matches a landmark's rules against an event and runs what fires. */
public final class RunReactionsUseCase {

    /** Matches the rules of one event, records what they change, saves it and then acts. */
    public void execute(RunReactionsParams params) {
        ReactionsEntity reactions = params.reactions();
        LandmarkMemoryEntity memory = params.memory();
        TriggerDto trigger = params.trigger();
        ReactionGateway stage = params.stage();
        BiConsumer<ActionEntity, RuntimeException> failed = params.failed();
        List<RuleEntity> rules = reactions.on(trigger.kind());
        if (rules.isEmpty()) return;
        memory.forgetCooled(trigger.now());
        Runnable restoreMemory = memory.restorePoint();
        Runnable restoreStage = stage.restorePoint();
        List<PlannedActionDto> planned = new ArrayList<>();
        boolean durable = false;
        boolean recorded = false;
        try {
            // Before the event: what one rule gives or takes does not decide whether the next one
            // matches.
            int standing = trigger.player().map(memory::standing).orElse(0);
            for (int i = 0; i < rules.size(); i++) {
                RuleEntity rule = rules.get(i);
                String key = trigger.kind().name().toLowerCase(Locale.ROOT) + "/" + i;
                if (!matches(rule, key, memory, trigger, standing)) continue;
                boolean acted = false;
                for (int j = 0; j < rule.then().size(); j++) {
                    ActionEntity action = rule.then().get(j);
                    Optional<StepEntity> step =
                            action instanceof FavorActionEntity favor
                                    ? favor(favor, params.reactions().limits(), memory, trigger)
                                    : stage.prepare(key + "/" + j, action);
                    if (step.isEmpty()) continue;
                    // At once, so that the next one sees what this one has taken up.
                    step.get().record().run();
                    planned.add(new PlannedActionDto(action, step.get()));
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
        for (PlannedActionDto next : planned) {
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
            RuleEntity rule,
            String key,
            LandmarkMemoryEntity memory,
            TriggerDto trigger,
            int standing) {
        Optional<UUID> player = trigger.player();
        if (!rule.listensTo(trigger.slot())) return false;
        if (player.isEmpty()
                && (rule.condition().asksStanding()
                        || rule.once().filter(Scope.PLAYER::equals).isPresent())) return false;
        if (!rule.condition().holds(standing, trigger.afterDestruction())) return false;
        // A reward must not be half given, so a command that cannot name its player holds the whole
        // rule back.
        for (ActionEntity action : rule.then()) {
            if (!(action instanceof CommandActionEntity command)) continue;
            if (CommandFormatter.needsPlayer(command.command()) && player.isEmpty()) return false;
            if (CommandFormatter.namesPlayer(command.command()) && trigger.name().isEmpty())
                return false;
        }
        if (rule.once().isPresent() && memory.used(mark(key, rule.once().get(), trigger)))
            return false;
        return rule.cooldownSeconds() == 0
                || !memory.cooling(mark(key, rule.cooldownPer(), trigger), trigger.now());
    }

    /** The mark of a rule, for the player or for the whole landmark. */
    private static RuleMarkEntity mark(String key, Scope scope, TriggerDto trigger) {
        return new RuleMarkEntity(key, scope == Scope.PLAYER ? trigger.player() : Optional.empty());
    }

    /** The step that changes the responsible player's standing, when there is one. */
    private static Optional<StepEntity> favor(
            FavorActionEntity favor,
            LimitsEntity limits,
            LandmarkMemoryEntity memory,
            TriggerDto trigger) {
        return trigger.player()
                .map(player ->
                        new StepEntity(
                                () -> memory.favor(player, favor.amount(), limits),
                                StepEntity.NOTHING,
                                false));
    }
}
