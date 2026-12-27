package com.steadings.features.landmark.resident.game.dtos;

import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** A slot together with the landmark and dimension it is in. */
public record SlotRefDto(
        ResourceKey<Level> dimension, LandmarkRecordEntity record, ResidentSlotEntity slot) {}
