package com.steadings.features.reaction.domain.entities;

import java.util.Optional;

/** A line said to the responsible player. */
public record SayActionEntity(
        /** A slot whose living resident is named as saying it. */
        Optional<String> speaker,
        /** What is said. */
        String text)
        implements ActionEntity {}
