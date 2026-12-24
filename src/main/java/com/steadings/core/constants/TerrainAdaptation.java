package com.steadings.core.constants;

/** How the terrain is shaped around a landmark; the names are Minecraft's own. */
public enum TerrainAdaptation {
    /** The terrain is left as it is. */
    NONE,

    /** A thin layer of ground is shaped to meet the building. */
    BEARD_THIN,

    /** Ground is shaped around the building as a box. */
    BEARD_BOX,

    /** The building is buried. */
    BURY,

    /** The building is enclosed in ground. */
    ENCAPSULATE
}
