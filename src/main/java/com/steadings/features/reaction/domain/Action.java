package com.steadings.features.reaction.domain;

/** One thing a rule does. */
public sealed interface Action
        permits SayAction,
                FavorAction,
                SpawnAction,
                LeaveAction,
                CommandAction,
                AttackAction,
                FleeAction {}
