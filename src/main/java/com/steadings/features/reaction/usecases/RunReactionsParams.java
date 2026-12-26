package com.steadings.features.reaction.usecases;

import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.LandmarkMemory;
import com.steadings.features.reaction.domain.Reactions;
import com.steadings.features.reaction.domain.Trigger;
import java.util.function.BiConsumer;

/** What one run of the reaction rules needs. */
public record RunReactionsParams(
        /** The rules of the landmark the event belongs to. */
        Reactions reactions,
        /** Standing, once-only marks and cooldowns, which the run changes. */
        LandmarkMemory memory,
        /** What happened. */
        Trigger trigger,
        /** Where the actions are carried out and the changes saved. */
        ReactionStage stage,
        /** Told of an action that threw while acting; the actions after it still run. */
        BiConsumer<Action, RuntimeException> failed) {}
