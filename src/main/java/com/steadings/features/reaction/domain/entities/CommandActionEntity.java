package com.steadings.features.reaction.domain.entities;

/** A server command, run at a fixed permission level with no entity as its sender. */
public record CommandActionEntity(String command) implements ActionEntity {}
