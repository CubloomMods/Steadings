package com.steadings.features.reaction.usecases;

import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.Step;

/** An action and the step it prepared. */
record PlannedAction(Action action, Step step) {}
