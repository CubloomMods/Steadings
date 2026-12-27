package com.steadings.features.landmark.domain.entities;

import com.steadings.core.constants.Enums.PlaceOn;

/** What a landmark stands on, with the height when that is {@link PlaceOn#FIXED}. */
public record PlaceOnEntity(PlaceOn surface, int height) {
    /** Dry land, what a landmark file that says nothing gets. */
    public static final PlaceOnEntity GROUND = of(PlaceOn.GROUND);

    /** One of the surfaces, which needs no height. */
    public static PlaceOnEntity of(PlaceOn surface) {
        return new PlaceOnEntity(surface, 0);
    }

    /** The same height wherever it generates. */
    public static PlaceOnEntity fixed(int height) {
        return new PlaceOnEntity(PlaceOn.FIXED, height);
    }
}
