package com.steadings.features.reaction.domain.dtos;

import com.steadings.features.reaction.domain.entities.ActionEntity;
import com.steadings.features.reaction.domain.entities.StepEntity;

/** An action and the step it prepared. */
public record PlannedActionDto(ActionEntity action, StepEntity step) {}
