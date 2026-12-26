package com.steadings.features.reaction.domain;

/** A server command, run at a fixed permission level with no entity as its sender. */
public record CommandAction(String command) implements Action {}
