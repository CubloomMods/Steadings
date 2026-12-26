package com.steadings.features.reaction.domain;

import java.util.Optional;

/**
 * @param speaker a slot whose living resident is named as saying it
 */
public record SayAction(Optional<String> speaker, String text) implements Action {}
