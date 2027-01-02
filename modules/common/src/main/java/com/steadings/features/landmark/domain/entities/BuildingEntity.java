package com.steadings.features.landmark.domain.entities;

import com.steadings.core.constants.Enums.BuildingRotation;
import com.steadings.core.constants.Enums.DecorationStep;

/** How a landmark's building is put into the world. */
public record BuildingEntity(
        /** Which way its front faces. */
        BuildingRotation rotation,
        /** The point of world generation it is built at. */
        DecorationStep step,
        /** What is emptied around it once placed. */
        ClearEntity clear,
        /** What of world generation is kept out of it. */
        KeepOutEntity keepOut,
        /** What goes into the gap under it. */
        FoundationEntity foundation) {
    /** What a landmark file that says nothing gets. */
    public static final BuildingEntity DEFAULT =
            new BuildingEntity(
                    BuildingRotation.RANDOM,
                    DecorationStep.SURFACE_STRUCTURES,
                    ClearEntity.NONE,
                    KeepOutEntity.DEFAULT,
                    FoundationEntity.DEFAULT);
}
