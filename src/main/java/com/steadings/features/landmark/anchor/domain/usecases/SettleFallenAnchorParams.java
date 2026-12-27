package com.steadings.features.landmark.anchor.domain.usecases;

import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.domain.states.LandmarkIndexState;
import com.steadings.shared.domain.entities.PointEntity;

/** What a fallen anchor that has come down needs. */
public record SettleFallenAnchorParams(
        /** The landmarks of the dimension. */
        LandmarkIndexState index,
        /** The landmark whose anchor fell. */
        LandmarkRecordEntity record,
        /** The id of the block where it came down. */
        String found,
        /** The spot it came down at. */
        PointEntity where) {}
