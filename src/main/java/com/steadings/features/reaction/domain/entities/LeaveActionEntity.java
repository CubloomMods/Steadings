package com.steadings.features.reaction.domain.entities;

/** Removes residents and closes their slots for good. */
public record LeaveActionEntity(TargetsEntity who) implements ActionEntity {}
