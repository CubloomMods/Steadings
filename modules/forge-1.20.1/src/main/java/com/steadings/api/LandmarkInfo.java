package com.steadings.api;

import net.minecraft.core.BlockPos;

/**
 * An active landmark: its identity and where it is (its anchor, or the middle of a landmark that
 * has none).
 */
public record LandmarkInfo(LandmarkRef ref, BlockPos position) {}
