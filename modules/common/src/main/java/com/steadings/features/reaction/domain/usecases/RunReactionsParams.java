package com.steadings.features.reaction.domain.usecases;

import com.steadings.features.reaction.domain.dtos.TriggerDto;
import com.steadings.features.reaction.domain.entities.ActionEntity;
import com.steadings.features.reaction.domain.entities.LandmarkMemoryEntity;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.reaction.domain.gateways.ReactionGateway;
import java.util.function.BiConsumer;

/** What one run of the reaction rules needs. */
public record RunReactionsParams(
        /** The rules of the landmark the event belongs to. */
        ReactionsEntity reactions,
        /** Standing, once-only marks and cooldowns, which the run changes. */
        LandmarkMemoryEntity memory,
        /** What happened. */
        TriggerDto trigger,
        /** Where the actions are carried out and the changes saved. */
        ReactionGateway stage,
        /** Told of an action that threw while acting; the actions after it still run. */
        BiConsumer<ActionEntity, RuntimeException> failed) {}
