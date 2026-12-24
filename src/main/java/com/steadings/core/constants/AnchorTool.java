package com.steadings.core.constants;

/**
 * The tool that mines a landmark's anchor quickly; {@link #NONE} means every tool and the bare hand
 * are alike.
 */
public enum AnchorTool {
    /** No tool: every tool and the bare hand mine alike. */
    NONE,

    /** Mined quickly with a pickaxe. */
    PICKAXE,

    /** Mined quickly with an axe. */
    AXE,

    /** Mined quickly with a shovel. */
    SHOVEL,

    /** Mined quickly with a hoe. */
    HOE
}
