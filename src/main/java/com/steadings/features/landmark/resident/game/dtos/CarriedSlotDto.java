package com.steadings.features.landmark.resident.game.dtos;

import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;

/** A slot and the state it is saved in, carried by an entity that is turning into another. */
public record CarriedSlotDto(SlotRefDto ref, SavedLandmarkRepository data) {}
