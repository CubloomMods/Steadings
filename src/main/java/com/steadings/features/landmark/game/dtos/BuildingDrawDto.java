package com.steadings.features.landmark.game.dtos;

import com.steadings.features.landmark.domain.entities.FootprintEntity;
import com.steadings.features.landmark.game.elements.ResidentElement;
import net.minecraft.core.Vec3i;

/** The building one landmark would put in one chunk, before the ground is looked at. */
public record BuildingDrawDto(
        ResidentElement element, int turns, Vec3i size, FootprintEntity footprint) {}
