package com.steadings.features.world.usecases;

import com.steadings.features.instance.LandmarkIndex;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.shared.domain.entities.PointEntity;

/** What a fallen anchor that has come down needs. */
public record SettleFallenAnchorParams(
        /** The landmarks of the dimension. */
        LandmarkIndex index,
        /** The landmark whose anchor fell. */
        LandmarkRecord record,
        /** The id of the block where it came down. */
        String found,
        /** The spot it came down at. */
        PointEntity where) {}
