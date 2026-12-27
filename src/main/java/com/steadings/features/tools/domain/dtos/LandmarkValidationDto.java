package com.steadings.features.tools.domain.dtos;

import java.util.List;

/** How many landmarks can load, and everything found wrong. */
public record LandmarkValidationDto(int loaded, List<String> problems) {
    public LandmarkValidationDto {
        problems = List.copyOf(problems);
    }
}
