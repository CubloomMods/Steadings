package com.steadings.features.world.integration;

import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;

/** A slot and the state it is saved in, carried by an entity that is turning into another. */
record CarriedSlot(SlotRef ref, SavedLandmarkRepository data) {}
