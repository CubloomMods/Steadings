package com.steadings.features.world.usecases;

import com.steadings.features.instance.RealAnchor;

/**
 * What one look at a standing real anchor needs.
 *
 * @param anchor the anchor, in a loaded chunk and not falling
 * @param spot its place in the world
 */
public record CheckRealAnchorParams(RealAnchor anchor, AnchorSpot spot) {}
