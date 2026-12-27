package com.steadings.features.world.integration;

import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** A slot together with the landmark and dimension it is in. */
record SlotRef(ResourceKey<Level> dimension, LandmarkRecord record, ResidentSlotEntity slot) {}
