package com.steadings.features.reaction.usecases;

import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.Step;

record PlannedAction(Action action, Step step) {}
