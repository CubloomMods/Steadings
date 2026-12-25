package com.steadings.features.world.usecases;

import com.steadings.features.instance.LandmarkIndex;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.shared.Point;

/**
 * What a fallen anchor that has come down needs.
 *
 * @param index the landmarks of the dimension
 * @param record the landmark whose anchor fell
 * @param found the id of the block where it came down
 * @param where the spot it came down at
 */
public record SettleFallenAnchorParams(
        LandmarkIndex index, LandmarkRecord record, String found, Point where) {}
