package com.steadings.features.world.domain;

import com.steadings.shared.Point;
import java.util.UUID;

/**
 * @param slot the slot's name, which several positions may share
 * @param position the position that tells this slot from the others
 * @param entity who stood in the slot when this happened
 */
public record ResidentRef(String slot, Point position, UUID entity) {}
