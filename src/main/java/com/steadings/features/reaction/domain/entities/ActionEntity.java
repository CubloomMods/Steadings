package com.steadings.features.reaction.domain.entities;

/** One thing a rule does. */
public sealed interface ActionEntity
        permits SayActionEntity,
                FavorActionEntity,
                SpawnActionEntity,
                LeaveActionEntity,
                CommandActionEntity,
                AttackActionEntity,
                FleeActionEntity {}
