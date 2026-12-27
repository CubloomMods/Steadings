package com.steadings.features.landmark.resident.game.dtos;

import com.steadings.features.landmark.domain.repositories.LandmarkRepository;

/** A slot and the state it is saved in, carried by an entity that is turning into another. */
public record CarriedSlotDto(SlotRefDto ref, LandmarkRepository data) {}
