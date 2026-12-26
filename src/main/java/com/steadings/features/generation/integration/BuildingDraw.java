package com.steadings.features.generation.integration;

import com.steadings.features.generation.domain.Footprint;
import net.minecraft.core.Vec3i;

/** The building one landmark would put in one chunk, before the ground is looked at. */
record BuildingDraw(ResidentElement element, int turns, Vec3i size, Footprint footprint) {}
