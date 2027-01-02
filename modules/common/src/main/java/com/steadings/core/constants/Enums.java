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
         * Whether a grudge holder, the current target or an attacker may be attacked under this
         * mode.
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

        /** The health one hit takes. */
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
         * Which protection covers damage with these causes, if any: a living thing that is neither
         * player nor hostile mob is none. {@code byPlayer} counts who is responsible, as through a
         * projectile.
         */
        public static Optional<Protection> against(
                boolean byPlayer, boolean byEnemy, boolean byLiving) {
            if (byPlayer) return Optional.of(PLAYERS);
            if (byEnemy) return Optional.of(HOSTILE_MOBS);
            return byLiving ? Optional.empty() : Optional.of(ENVIRONMENT);
        }
    }

    /** Who hears a reaction's chat line. */
    public enum Audience {
        /** The player responsible for what happened. */
        PLAYER,

        /** Everyone on the server. */
        ALL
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

        /** How many walls a block has, which a quarter turn moves round. */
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

    /** What a landmark stands on. */
    public enum PlaceOn {
        /** Dry land. */
        GROUND,

        /** The top of the water or the ground, for docks and ships. */
        WATER,

        /** The ground below any water. */
        SEA_FLOOR,

        /** No surface: the height is written in the file. */
        FIXED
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

    /**
     * What of world generation a landmark can keep out; a landmark file writes it in lower case.
     */
    public enum KeepOut {
        /** Ores and the patches of dirt, gravel and stone Minecraft places like them. */
        ORES,

        /** Water and lava springs. */
        SPRINGS,

        /** Lakes. */
        LAKES
    }

    /** How the gap under a landmark is filled; a landmark file writes it in lower case. */
    public enum FoundationStyle {
        /** In layers as the ground has them, sloping outward. */
        NATURAL,

        /** Each column with one block of the ground found below it. */
        COLUMN,

        /** Not at all. */
        NONE,
        // A set thickness of natural ground with a rough underside, as under a floating island.
        ISLAND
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

    /** How the terrain is shaped around a landmark. */
    public enum TerrainShaping {
        /** The ground is blended to meet the building. */
        SMOOTH,

        /** The terrain is left as it is. */
        NONE,

        /** The building is buried. */
        BURY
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

    /** No instances: only static members. */
    private Enums() {}
}
