package com.steadings.features.reaction.domain;

import java.util.Optional;

/** A line said to the responsible player. */
public record SayAction(
        /** A slot whose living resident is named as saying it. */
        Optional<String> speaker,
        /** What is said. */
        String text)
        implements Action {}
