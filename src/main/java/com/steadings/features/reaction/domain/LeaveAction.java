package com.steadings.features.reaction.domain;

/** Removes residents and closes their slots for good. */
public record LeaveAction(Targets who) implements Action {}
