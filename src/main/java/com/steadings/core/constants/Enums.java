package com.steadings.core.constants;

import java.util.Optional;

/** The enums of the mod. Other mods must not use them. */
public final class Enums {
    /**
     * The tool that mines a landmark's anchor quickly; {@link #NONE} means every tool and the bare
     * hand are alike.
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

    /**
     * Which targets a resident's own AI may pick. It never adds AI: it only refuses some of what
     * the mob would have chosen.
     */
    public enum CombatMode {
        /** The mob picks its targets as it always does. */
        NATIVE,

        /** The mob never picks a target. */
        PASSIVE,

        /** The mob only goes after whoever just hurt it. */
        DEFENSIVE;

        /**
         * @param current the candidate is already the target
         * @param attacker the candidate is who last hurt the resident
         */
        public boolean mayTarget(boolean current, boolean attacker) {
            return switch (this) {
                case NATIVE -> true;
                case PASSIVE -> false;
                case DEFENSIVE -> current || attacker;
            };
        }
    }

    /** How a face of an anchor hurts what touches it, and how much unless the landmark says. */
    public enum ContactType {
        /** As a cactus. */
        PRICK(1.0F),
        /** As fire, which also sets alight. */
        FIRE(1.0F),
        /** As lava: hard, and alight for long. */
        LAVA(4.0F),
        /** Hurts and gives the wither effect. */
        WITHER(1.0F),
        /** As a magma block: not while sneaking. */
        MAGMA(1.0F),
        /**
         * Not at all, which also takes away a magma block's own burn on the face it is written for.
         */
        NONE(0.0F);

        private final float damage;

        /** A contact type that does the given damage unless the landmark says otherwise. */
        ContactType(float damage) {
            this.damage = damage;
        }

        /** The damage this type does unless the landmark says otherwise. */
        public float damage() {
            return damage;
        }
    }

    /** What the residents of a slot do about a player they hold a grudge against. */
    public enum GrudgeStance {
        /** Go after the player. */
        ATTACK,

        /** Keep away from the player. */
        FLEE
    }

    /** What happened to a landmark. */
    public enum LandmarkEventKind {
        /** A player damaged a resident. Every damaging hit is its own event. */
        ATTACKED,
        /** A resident died, once for each entity that held the slot. */
        DIED,
        /** The landmark's anchor was removed, once for each landmark. */
        DESTROYED;

        /**
         * Whether the event records a lasting change, which must be saved before anyone acts on it.
         */
        public boolean durable() {
            return this != ATTACKED;
        }
    }

    /**
     * A kind of damage a resident can be protected from, told apart by who is responsible for it.
     */
    public enum Protection {
        /** Damage from mobs that Minecraft counts as enemies. */
        HOSTILE_MOBS,

        /** Damage a player is responsible for. */
        PLAYERS,

        /** Damage that no living thing is responsible for. */
        ENVIRONMENT;

        /**
         * Damage by another living thing that is neither a player nor a hostile mob (a wolf, a
         * golem, a bee) is none of these.
         *
         * @param byPlayer a player is responsible, directly or through a projectile or explosion
         * @param byEnemy a mob Minecraft marks as an enemy is responsible
         * @param byLiving any living entity is responsible
         */
        public static Optional<Protection> against(
                boolean byPlayer, boolean byEnemy, boolean byLiving) {
            if (byPlayer) return Optional.of(PLAYERS);
            if (byEnemy) return Optional.of(HOSTILE_MOBS);
            return byLiving ? Optional.empty() : Optional.of(ENVIRONMENT);
        }
    }

    /** Whether a limit counts for each player on their own or for the landmark as a whole. */
    public enum Scope {
        /** Counted for each player separately. */
        PLAYER,

        /** Counted once for the whole landmark. */
        LANDMARK
    }

    /**
     * A face of the anchor. The four walls are in the order a quarter turn clockwise, seen from
     * above, takes each to the next.
     */
    public enum Side {
        /** The wall that faces north in the template. */
        NORTH,

        /** The wall that faces east in the template. */
        EAST,

        /** The wall that faces south in the template. */
        SOUTH,

        /** The wall that faces west in the template. */
        WEST,

        /** The top face. */
        TOP,

        /** The bottom face. */
        BOTTOM;

        private static final int WALLS = 4;

        /** Whether this is one of the four walls, which turn with the building. */
        public boolean isWall() {
            return ordinal() < WALLS;
        }

        /** Where this face is once the building is turned so many quarters clockwise. */
        public Side turned(int quarters) {
            return isWall() ? values()[Math.floorMod(ordinal() + quarters, WALLS)] : this;
        }
    }

    /** What a landmark's height is measured from. With NONE the y offset is an absolute height. */
    public enum SurfaceHeightmap {
        /** The top of the ground or water. */
        WORLD_SURFACE_WG,

        /** The ground below any water. */
        OCEAN_FLOOR_WG,

        /** No surface: the height is absolute. */
        NONE
    }

    /** Which way the front of a building faces; its place in the list after RANDOM is its turns. */
    public enum BuildingRotation {
        /** Drawn for each place. */
        RANDOM,

        /** As saved. */
        NORTH,

        /** A quarter turn clockwise. */
        EAST,

        /** Half a turn. */
        SOUTH,

        /** A quarter turn counterclockwise. */
        WEST
    }

    /** A way something in a building can face, as the building was saved. */
    public enum Facing {
        /** The building's front. */
        NORTH,

        /** Its right side. */
        EAST,

        /** Its back. */
        SOUTH,

        /** Its left side. */
        WEST
    }

    /** A step of world generation a structure can be built at; the names are Minecraft's own. */
    public enum DecorationStep {
        /** The first step. */
        RAW_GENERATION,

        /** With lakes. */
        LAKES,

        /** With local changes to the terrain. */
        LOCAL_MODIFICATIONS,

        /** With underground structures. */
        UNDERGROUND_STRUCTURES,

        /** With surface structures. */
        SURFACE_STRUCTURES,

        /** With strongholds. */
        STRONGHOLDS,

        /** With ores. */
        UNDERGROUND_ORES,

        /** With underground decoration. */
        UNDERGROUND_DECORATION,

        /** With springs. */
        FLUID_SPRINGS,

        /** With plants and trees. */
        VEGETAL_DECORATION,

        /** The last step. */
        TOP_LAYER_MODIFICATION
    }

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

    /** Why a landmark does not generate in a chunk that its structure set offers. */
    public enum GenerationRefusal {
        /** A problem found as the world loaded keeps it from generating. */
        SUSPENDED,

        /** The building would not fit between the world's bottom and top. */
        HEIGHT,

        /** The biome there is not one of the landmark's. */
        BIOME,

        /** The ground is too uneven. */
        TERRAIN,

        /** There is water or lava under the building. */
        WATER,

        /** Another landmark has the better claim to the place. */
        CROWDED
    }

    private Enums() {}
}
