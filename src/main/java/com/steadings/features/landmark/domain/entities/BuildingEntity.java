package com.steadings.features.landmark.domain.entities;

import static com.steadings.core.constants.Constants.Generation.LAKE_MARGIN;

import com.steadings.core.constants.Enums.BuildingRotation;
import com.steadings.core.constants.Enums.DecorationStep;

/** How a landmark's building is put into the world. */
public record BuildingEntity(
        /** Which way its front faces. */
        BuildingRotation rotation,
        /** The point of world generation it is built at. */
        DecorationStep step,
        /** Blocks kept between it and lakes; below zero lakes are not kept off. */
        int lakeMargin) {
    /** What a landmark file that says nothing gets. */
    public static final BuildingEntity DEFAULT =
            new BuildingEntity(
                    BuildingRotation.RANDOM, DecorationStep.SURFACE_STRUCTURES, LAKE_MARGIN);
}
