package com.steadings.features.reaction.usecases;

import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.LandmarkMemory;
import com.steadings.features.reaction.domain.Reactions;
import com.steadings.features.reaction.domain.Trigger;
import java.util.function.BiConsumer;

/**
 * What one run of the reaction rules needs.
 *
 * @param reactions the rules of the landmark the event belongs to
 * @param memory the landmark's standing, once-only marks and cooldowns, which the run changes
 * @param trigger what happened
 * @param stage where the actions are carried out and the changes saved
 * @param failed told of an action that threw while acting; the actions after it still run
 */
public record RunReactionsParams(
        Reactions reactions,
        LandmarkMemory memory,
        Trigger trigger,
        ReactionStage stage,
        BiConsumer<Action, RuntimeException> failed) {}
