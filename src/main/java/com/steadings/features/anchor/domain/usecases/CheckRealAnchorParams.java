package com.steadings.features.anchor.domain.usecases;

import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.anchor.domain.gateways.AnchorSpotGateway;

/**
 * What one look at a standing real anchor needs.
 *
 * @param anchor the anchor, in a loaded chunk and not falling
 * @param spot its place in the world
 */
public record CheckRealAnchorParams(RealAnchorEntity anchor, AnchorSpotGateway spot) {}
