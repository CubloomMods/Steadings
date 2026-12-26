package com.steadings.features.landmark.domain;

import static com.steadings.core.constants.GenerationConstants.LAKE_MARGIN;

import com.steadings.core.constants.Enums.BuildingRotation;
import com.steadings.core.constants.Enums.DecorationStep;

/**
 * How a landmark's building is put into the world.
 *
 * @param rotation which way its front faces
 * @param step the point of world generation it is built at
 * @param lakeMargin blocks kept between it and Minecraft's lakes; below zero lakes are not kept off
 */
public record Building(BuildingRotation rotation, DecorationStep step, int lakeMargin) {
    /** What a landmark file that says nothing gets. */
    public static final Building DEFAULT =
            new Building(BuildingRotation.RANDOM, DecorationStep.SURFACE_STRUCTURES, LAKE_MARGIN);
}
