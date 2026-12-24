package com.steadings.core.constants;

/** What a landmark's height is measured from. With NONE the y offset is an absolute height. */
public enum SurfaceHeightmap {
    /** The top of the ground or water. */
    WORLD_SURFACE_WG,

    /** The ground below any water. */
    OCEAN_FLOOR_WG,

    /** No surface: the height is absolute. */
    NONE
}
