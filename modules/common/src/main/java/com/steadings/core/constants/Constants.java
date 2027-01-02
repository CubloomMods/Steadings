package com.steadings.core.constants;

import com.steadings.shared.domain.entities.PointEntity;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The named constants of the mod, one nested class for each area. */
public final class Constants {
    /** Named values of the anchor code. */
    public static final class Anchor {
        /** How near, in blocks, a player must be for an anchor's particles and ambient sound. */
        public static final double AMBIENCE_NEAR = 16;

        /** Minecraft picks 667 of the blocks within 16 every tick, and 667 of those within 32. */
        public static final float AMBIENCE_CHANCE = 0.021F;

        /** The hardness that means a block cannot be mined. */
        public static final float UNBREAKABLE = -1.0F;

        /** Highest hardness a landmark file may ask for. */
        public static final float MAX_HARDNESS = 1000.0F;

        /** Highest blast resistance a landmark file may ask for. */
        public static final float MAX_BLAST_RESISTANCE = 3_600_000.0F; // bedrock's

        /** Brightest light an anchor may give off. */
        public static final int MAX_LIGHT = 15;

        /** Most damage one face of an anchor may do. */
        public static final float MAX_CONTACT_DAMAGE = 100.0F;

        /** Deepest an entity may sink into an anchor, in sixteenths of a block. */
        public static final int MAX_SINK = 16;

        /** Planks', for an anchor told to burn whose block would not. */
        public static final int PLANK_FLAMMABILITY = 20;

        /** Fire spread speed of planks, for an anchor told to burn whose block would not. */
        public static final int PLANK_SPREAD_SPEED = 5;

        /** How far off a face still counts as touching it. */
        public static final double TOUCH_REACH = 0.01;

        /** Smallest overlap that counts, so that rounding errors do not. */
        public static final double TOUCH_EPSILON = 1.0E-6;

        /** How many particles are shown at a time. */
        public static final int PARTICLES = 4;

        /** One in this many times plays the ambient sound, which makes it a few seconds apart. */
        public static final int SOUND_CHANCE = 3;

        /** Blast resistance from which a block counts as one players may be unable to destroy. */
        public static final float OBSIDIAN_RESISTANCE = 1200.0F;

        /** How long a fire face sets something alight. */
        public static final float FIRE_SECONDS = 3.0F;

        /** How long a lava face sets something alight. */
        public static final float LAVA_SECONDS = 15.0F;

        /** How long a wither face's effect lasts. */
        public static final int WITHER_TICKS = 60;

        /** Longest a face may set something alight or wither it, in seconds. */
        public static final float MAX_EFFECT_SECONDS = 60.0F;

        /** Furthest a landmark file may let an anchor be seen and heard. */
        public static final float MAX_AMBIENCE_RANGE = 64.0F;

        /** Most often a landmark file may ask for particles and sounds, compared with the usual. */
        public static final float MAX_AMBIENCE_RATE = 10.0F;

        /** The "block" value that makes the block the template already has there the anchor. */
        public static final String KEEP_BLOCK = "keep";

        /** The fields of a landmark file's "anchor" object. */
        public static final Set<String> ANCHOR_FIELDS =
                Set.of(
                        "block",
                        "hardness",
                        "blastResistance",
                        "tool",
                        "light",
                        "soundsLike",
                        "ambientSound",
                        "particle",
                        "contact",
                        "sink",
                        "drops",
                        "flammable",
                        "quicksand",
                        "ambienceRange",
                        "ambienceRate",
                        // Where it goes is the landmark's to read, not a setting of the block.
                        "at");

        /** A block id, with or without its properties in brackets. */
        public static final Pattern BLOCK_STATE =
                Pattern.compile(
                        Mod.RESOURCE_ID.pattern()
                                + "(\\[[a-z0-9_]+=[a-z0-9_]+(,[a-z0-9_]+=[a-z0-9_]+)*])?");

        /** No instances: only static members. */
        private Anchor() {}
    }

    /** Named values of the event code. */
    public static final class Event {
        /**
         * How many reactions may follow one another before an event is dropped. Destruction is
         * always delivered.
         */
        public static final int MAX_DEPTH = 1;

        /** No instances: only static members. */
        private Event() {}
    }

    /** Named values of the generation code. */
    public static final class Generation {
        /**
         * The most, in blocks, the ground may drop between the middle and corners of a building.
         */
        public static final int MAX_DROP = 24;

        /** The columns a building's height is taken from: its middle and four corners. */
        public static final int GROUND_SAMPLES = 5;

        /** How many corners in an ocean refuse a building on the ground. */
        public static final int OCEAN_CORNERS_REFUSED = 2;

        /** The deepest gap under a building that is filled; a deeper one is left open. */
        public static final int MAX_FOUNDATION = 24;

        /** The most blocks a landmark file may ask to have cleared above its building. */
        public static final int MAX_CLEAR_ABOVE = 64;

        /** The most blocks it may ask to have cleared below the floor. */
        public static final int MAX_CLEAR_BELOW = 32;

        /** The widest ring it may ask to have cleared around the walls. */
        public static final int MAX_CLEAR_SIDES = 12;

        /** Blocks of soil under a building before the rock of a natural foundation begins. */
        public static final int SOIL_LAYERS = 3;

        /** How far from a building a slope reaches: Minecraft lets a structure write no further. */
        public static final int SLOPE_REACH = 12;

        // How far in from its edge an island's thickness is still told apart.
        public static final int ISLAND_REACH = 32;

        // The world generator is asked for a column's height only this many blocks apart.
        public static final int HEIGHT_STEP = 8;
        // How far an estimate that fell inside the ground climbs to find its top.
        public static final int SURFACE_CLIMB = 4;

        /** Blocks a cleared slope rises for each block further from the walls. */
        public static final int SLOPE_RISE = 2;

        /** Blocks left at floor height around another landmark before the ground may drop. */
        public static final int NEIGHBOUR_LEDGE = 3;

        /** How many blocks wide the bumps of a cleared slope are. */
        public static final int WOBBLE_CELL = 4;

        /**
         * How many blocks of a column's top are moved down with it: grass and the soil under it.
         */
        public static final int SURFACE_LAYERS = 4;

        /** Tells the random draw for the variant apart from the other draws. */
        public static final int VARIANT = 1;

        /** Tells the random draw for the rotation apart from the other draws. */
        public static final int ROTATION = 2;

        /** Tells the random draw for spacing priority apart from the other draws. */
        public static final int PRIORITY = 3;

        /** How many ways a building can be turned. */
        public static final int ROTATIONS = 4;

        /** Most ground heights remembered for one dimension, about ten megabytes of them. */
        public static final int MAX_KNOWN_HEIGHTS = 1 << 17;

        /** The width and length of the box Minecraft's lake feature works in. */
        public static final int LAKE_WIDTH = 16;

        /** The height of that box. */
        public static final int LAKE_HEIGHT = 8;

        /** How far that box starts below the place the lake is asked at. */
        public static final int LAKE_BELOW = 4;

        /** Blocks kept between a lake's box and a landmark, as lava sets nearby wood on fire. */
        public static final int LAKE_MARGIN = 2;

        /** How far out, in chunks, Minecraft has structure starts ready while it digs lakes. */
        public static final int LAKE_SEARCH_CHUNKS = 8;

        /** Blocks kept between ores and a landmark when its file gives no margin. */
        public static final int ORE_MARGIN = 0;

        /** Blocks kept between a spring and a landmark when its file gives no margin. */
        public static final int SPRING_MARGIN = 1;

        /** No instances: only static members. */
        private Generation() {}
    }

    /** Named values of the instance code. */
    public static final class Instance {
        /**
         * Name of the saved data file that holds a dimension's landmarks. Changing it loses them.
         */
        public static final String SAVED_DATA_NAME = Mod.MOD_ID + "_landmarks";

        /**
         * How many ticks in a row a falling entity has to be missing from where it would be found
         * before it is given up.
         */
        public static final int TICKS_TO_GIVE_UP = 20;

        /** How far outside its block an entity counts as touching it. */
        public static final double ANCHOR_TOUCH_MARGIN = 0.01;

        /**
         * How long after its support was taken an anchor's loss is still that player's doing; sand
         * starts to fall at once.
         */
        public static final long UNDERMINED_TICKS = 20;

        /** The ending of concrete powder block ids. */
        public static final String POWDER = "_powder";

        /** Blocks that turn into one another in ordinary play. */
        public static final List<Set<String>> BLOCK_FAMILIES =
                List.of(
                        Set.of(
                                "minecraft:dirt",
                                "minecraft:grass_block",
                                "minecraft:mycelium",
                                "minecraft:podzol",
                                "minecraft:coarse_dirt",
                                "minecraft:rooted_dirt",
                                "minecraft:dirt_path",
                                "minecraft:farmland"),
                        Set.of("minecraft:sponge", "minecraft:wet_sponge"),
                        Set.of(
                                "minecraft:netherrack",
                                "minecraft:crimson_nylium",
                                "minecraft:warped_nylium"));

        /** The name prefixes copper takes as it ages or is waxed. */
        public static final List<String> COPPER_AGES =
                List.of("waxed_", "exposed_", "weathered_", "oxidized_");

        /** No instances: only static members. */
        private Instance() {}
    }

    /** Named values of the landmark code. */
    public static final class Landmark {
        /** The least chunks between two copies when a landmark file gives none. */
        public static final int DEFAULT_SPACING = 16;

        /** The widest spacing: Minecraft's placement grid, half as wide again, ends at 4096. */
        public static final int MAX_SPACING = 2730;

        /** Config folder of the landmark files. */
        public static final String LANDMARKS_FOLDER = "landmarks";

        /** Config folder of the structure templates. */
        public static final String TEMPLATES_FOLDER = "templates";

        /** File ending of landmark files and loot tables. */
        public static final String JSON_EXTENSION = ".json";

        /** Largest distance a landmark may be moved up or down. */
        public static final int MAX_Y_OFFSET = 2000;

        /** Longest respawn time. */
        public static final int MAX_RESPAWN_SECONDS = 31_536_000; // a year

        /** Smallest home radius in blocks. */
        public static final int MIN_HOME_RADIUS = 4;

        /** Largest home radius in blocks. */
        public static final int MAX_HOME_RADIUS = 128;

        /** Widest margin of "noMonsterSpawns", in blocks. */
        public static final int MAX_SPAWN_MARGIN = 128;

        /** Largest weight of a variant. */
        public static final int MAX_WEIGHT = 10_000;

        /** Config folder of the creator's loot tables. */
        public static final String LOOT_TABLES_FOLDER = "loot_tables";

        /** File ending of structure templates. */
        public static final String TEMPLATE_EXTENSION = ".nbt";

        /** Most memory reading one template may take. */
        public static final long MAX_NBT_BYTES = 256L * 1024 * 1024;

        /**
         * A structure reaches the chunks within 8 of its start; a centred template this wide stays
         * inside them.
         */
        public static final int MAX_WIDTH = 240;

        /** The tallest a world can be, so the tallest a template can be. */
        public static final int MAX_HEIGHT = 384;

        /** The block a position holds when its template lists none there. */
        public static final String AIR = "minecraft:air";

        /** The widest margin a landmark file may keep ores, springs and lakes away by. */
        public static final int MAX_KEEP_OUT_MARGIN = 8;

        /** The fields of "foundation". */
        public static final Set<String> FOUNDATION_FIELDS =
                Set.of("style", "depth", "slope", "blocks");

        /** The deepest gap a landmark file may ask to have filled. */
        public static final int MAX_FOUNDATION_DEPTH = 64;

        /** The most blocks a foundation may drop for each block out from the walls. */
        public static final int MAX_FOUNDATION_SLOPE = 4;

        /** The fields of "clear". */
        public static final Set<String> CLEAR_FIELDS = Set.of("above", "below", "sides");

        /**
         * A landmark's name: up to 64 characters that stay what they are in chat and inside a
         * command's quoted text.
         */
        public static final Pattern DISPLAY_NAME = Pattern.compile("[^\\p{Cntrl}\\\\\"§]{1,64}");

        /** The fields of a landmark file. */
        public static final Set<String> LANDMARK_FIELDS =
                Set.of(
                        "keepOut",
                        "keepOutMargin",
                        "foundation",
                        "enabled",
                        "name",
                        "template",
                        "variants",
                        "biomes",
                        "spacing",
                        "terrain",
                        "placeOn",
                        "yOffset",
                        "residents",
                        "loot",
                        "reactions",
                        "anchor",
                        "rotation",
                        "clear",
                        "step",
                        "noMonsterSpawns");

        /** The fields of one entry of "variants". */
        public static final Set<String> VARIANT_FIELDS = Set.of("template", "weight", "at");

        /** The fields of a variant's "at". */
        public static final Set<String> AT_FIELDS = Set.of("residents", "loot", "anchor");

        /** The fields of one "loot" entry. */
        public static final Set<String> LOOT_FIELDS = Set.of("table", "at");

        /** The fields of one "residents" entry. */
        public static final Set<String> RESIDENT_FIELDS =
                Set.of(
                        "entity",
                        "nbt",
                        "respawnSeconds",
                        "combat",
                        "homeRadius",
                        "protectFrom",
                        "dropLoot",
                        "at",
                        "facing",
                        "homeSpeed",
                        "chaseRange",
                        "flee");

        /** The fields of a resident's "flee". */
        public static final Set<String> FLEE_FIELDS = Set.of("near", "away", "speed");

        /** What a landmark may be called. */
        public static final Pattern LANDMARK_ID = Pattern.compile("[a-z0-9_]+");

        /**
         * A relative path of folders and an .nbt file that is also a resource path; no segment is
         * "." or "..".
         */
        public static final Pattern TEMPLATE_PATH =
                Pattern.compile("((?!\\.\\.?/)[a-z0-9_.-]+/)*[a-z0-9_.-]+\\.nbt");

        /** A "." or ".." folder, which must never reach the file system. */
        public static final Pattern DOT_SEGMENT = Pattern.compile("[:/]\\.\\.?(/|$)");

        /** The path a loot table file may have. */
        public static final Pattern LOOT_TABLE_PATH =
                Pattern.compile("([a-z0-9_.-]+/)*[a-z0-9_.-]+\\.json");

        /** The size assumed where no real template is read: the largest a landmark can be. */
        public static final PointEntity ANY_SIZE =
                new PointEntity(MAX_WIDTH, MAX_HEIGHT, MAX_WIDTH);

        /** No instances: only static members. */
        private Landmark() {}
    }

    /** Named values of the locate code. */
    public static final class Locate {
        /** The same reach and permission as /locate. */
        public static final int LOCATE_RINGS = 100;

        /** Blocks along one side of a chunk. */
        public static final int CHUNK_BLOCKS = 16;

        /** Permission level needed to run the locate command. */
        public static final int LOCATE_PERMISSION = 2;

        /** Name of the locate command's landmark argument. */
        public static final String LOCATE_ARGUMENT = "landmark";

        /** Blocks a player's search reaches unless the server sets another radius. */
        public static final int DEFAULT_RADIUS = 10_000;

        /** The largest radius that can be set: the width of the world's half. */
        public static final int MAX_RADIUS = 30_000_000;

        /** Name of the radius in the server's config file. */
        public static final String RADIUS_SETTING = "locateRadius";

        /** Milliseconds of one tick searches take unless the server sets another limit. */
        public static final int DEFAULT_TICK_MILLIS = 25;

        /** The largest limit that can be set: a whole tick. */
        public static final int MAX_TICK_MILLIS = 50;

        /** Name of that limit in the server's config file. */
        public static final String TICK_SETTING = "locateTickMillis";

        /** Key of a player's entry while their search runs. */
        public static final String PENDING_KEY = "pending";

        /** Path, under the mod's id, of the command storage holding the last result. */
        public static final String STORAGE_PATH = "locate";

        /** Key of the stored result: whether the search found a landmark. */
        public static final String FOUND_KEY = "found";

        /** Key of the stored result: the id of the landmark found. */
        public static final String LANDMARK_KEY = "landmark";

        /** Key of the stored result: the dimension searched. */
        public static final String DIMENSION_KEY = "dimension";

        /** Key of the stored result: the east-west block coordinate. */
        public static final String X_KEY = "x";

        /** Key of the stored result: the north-south block coordinate. */
        public static final String Z_KEY = "z";

        /** No instances: only static members. */
        private Locate() {}
    }

    /** Named values of the loot code. */
    public static final class Loot {
        /** What the id of a creator's own loot table starts with. */
        public static final String LOCAL_LOOT_PREFIX = Mod.ID_PREFIX;

        /** What a loot entry may be called. */
        public static final Pattern LOOT_NAME = Pattern.compile("[a-z0-9_]+");

        /** No instances: only static members. */
        private Loot() {}
    }

    /** Named values of the mod code. */
    public static final class Mod {
        /** The mod's id, and the namespace of everything it adds. */
        public static final String MOD_ID = "steadings";

        /** Game ticks in one second. */
        public static final long TICKS_PER_SECOND = 20;

        /** What the ids of the mod start with. */
        public static final String ID_PREFIX = MOD_ID + ":";

        /** A namespaced id, such as "minecraft:stone". */
        public static final Pattern RESOURCE_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

        /** No instances: only static members. */
        private Mod() {}
    }

    /** Named values of block positions. */
    public static final class Point {
        /** What each coordinate is multiplied by before the next joins a position's hash. */
        public static final long HASH_STEP = 0x9E3779B97F4A7C15L;

        /** The first multiplier that spreads a position's hash, from the SplitMix64 generator. */
        public static final long HASH_FIRST_MIX = 0xBF58476D1CE4E5B9L;

        /** The second multiplier that spreads a position's hash, from the SplitMix64 generator. */
        public static final long HASH_SECOND_MIX = 0x94D049BB133111EBL;

        /** No instances: only static members. */
        private Point() {}
    }

    /** Named values of the quicksand code. */
    public static final class Quicksand {
        /** Falls longer than this many blocks are cushioned by quicksand. */
        public static final float CUSHIONED_FALL = 2.5F;

        /** How fast something caught moves, as a share of its speed sideways. */
        public static final double STUCK_SIDEWAYS = 0.9;

        /** How fast something caught falls or rises, as a share of its speed. */
        public static final double STUCK_UPWARDS = 1.5;

        /** How high what catches a falling thing is: a block a little short of full height. */
        public static final double CUSHION_HEIGHT = 0.9F;

        /** No instances: only static members. */
        private Quicksand() {}
    }

    /** Named values of the reaction code. */
    public static final class Reaction {
        /** Most rules for one event. */
        public static final int MAX_RULES = 16;

        /** Most actions in one rule. */
        public static final int MAX_ACTIONS = 8;

        /** The key a landmark's name is saved under, beside its rules. */
        public static final String SAVED_NAME = "name";

        /** Longest chat line of a reaction. */
        public static final int MAX_TEXT = 256;

        /** Longest command of a reaction. */
        public static final int MAX_COMMAND = 1000;

        /** Largest change of standing by one action. */
        public static final int MAX_FAVOR = 200;

        /** Most reinforcements one action brings at once. */
        public static final int MAX_COUNT = 8;

        /** Most reinforcements of one action alive at once. */
        public static final int MAX_ALIVE = 16;

        /** Longest time a reaction file may give in seconds. */
        public static final int MAX_SECONDS = 86_400;

        /** How long attack and flee last when a rule does not say. */
        public static final int DEFAULT_SECONDS = 60;

        /** Cooldown in seconds of an {@code attacked} rule that gives none. */
        public static final int ATTACKED_COOLDOWN = 10;

        /** Cooldown in seconds of a rule that spawns and gives none. */
        public static final int SPAWN_COOLDOWN = 60;

        /** The command placeholder for the player's name. */
        public static final String PLAYER = "{player}";

        /** The command placeholder for the player's UUID. */
        public static final String UUID_OF_PLAYER = "{uuid}";

        /** Lowest standing a player can have. */
        public static final int MIN_STANDING = -100;

        /** Highest standing a player can have. */
        public static final int MAX_STANDING = 100;

        /**
         * What a command block has: enough to give, teleport and summon, not to stop the server or
         * manage players.
         */
        public static final int COMMAND_PERMISSION = 2;

        /** Key under which a reinforcement keeps its landmark in its persistent data. */
        public static final String REINFORCEMENT_TAG = Mod.MOD_ID + "_reinforcement";

        /** Most reinforcements one landmark has alive, over all its rules. */
        public static final int LANDMARK_LIMIT = 32;

        /** How far sideways from the centre a reinforcement may appear. */
        public static final int SPAWN_REACH = 3;

        /** How far above or below the centre a reinforcement may appear. */
        public static final int SPAWN_HEIGHT = 2;

        /** Furthest sideways a landmark file may let reinforcements appear. */
        public static final int MAX_SPAWN_REACH = 16;

        /** Furthest up or down a landmark file may let reinforcements appear. */
        public static final int MAX_SPAWN_HEIGHT = 16;

        /** Most reinforcements a landmark file may let one landmark have alive. */
        public static final int MAX_LANDMARK_LIMIT = 128;

        /** Widest a landmark file may set the standing range, in either direction. */
        public static final int STANDING_BOUND = 10_000;

        /** Most places looked at for one reinforcement, the nearest first. */
        public static final int MAX_SPAWN_TRIES = 1024;

        /** The fields of one reaction rule. */
        public static final Set<String> RULE_FIELDS =
                Set.of("of", "if", "once", "cooldownSeconds", "cooldownPer", "repeatable", "then");

        /** The fields of a rule's "if". */
        public static final Set<String> CONDITION_FIELDS = Set.of("standing", "destroyed");

        /** The fields of a standing condition. */
        public static final Set<String> STANDING_FIELDS = Set.of("atLeast", "atMost");

        /** The placeholders a reaction command may hold. */
        public static final Pattern COMMAND_PLACEHOLDER =
                Pattern.compile("\\{(player|uuid|x|y|z|dimension|landmark)}");

        /** A player name that is safe to put into a command. */
        public static final Pattern SAFE_PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

        /** No instances: only static members. */
        private Reaction() {}
    }

    /** Named values of the resident code. */
    public static final class Resident {
        /** The end time of a grudge that never ends. */
        public static final long FOREVER = -1;

        /** The due time of a slot that waits for nothing. */
        public static final long NOTHING_DUE = -1;

        /** The range a grudge chase covers at least, however short the mob's follow range. */
        public static final double LEAST_RANGE = 16;

        /** How near in blocks a player must be for a resident to flee. */
        public static final double FLEE_NEAR = 16;

        /** How far sideways a fleeing resident looks for a place to go. */
        public static final int FLEE_AWAY = 16;

        /** How far up or down a fleeing resident looks for a place to go. */
        public static final int FLEE_AWAY_HEIGHT = 7;

        /**
         * How many places a fleeing resident tries before it picks the one that gets it furthest.
         */
        public static final int FLEE_TRIES = 8;

        /** Ticks after which a fleeing resident that has not moved picks another place. */
        public static final int FLEE_STUCK_TICKS = 20;

        /** Blocks a fleeing resident has to move within that time. */
        public static final double FLEE_STUCK_DISTANCE = 1.0;

        /** Least ticks between two such choices, since each one tries several paths. */
        public static final int FLEE_PICK_TICKS = 10;

        /** Walking speed of a fleeing mob that moves by goals. */
        public static final double GOAL_SPEED = 1.25;

        /** Walking speed of a fleeing mob that moves by its brain. */
        public static final float BRAIN_SPEED = 0.75F;

        /** Key under which a resident keeps its slot in its persistent data. */
        public static final String RESIDENT_TAG = Mod.MOD_ID;

        /** How long to wait before trying again while a chunk's entities are still loading. */
        public static final int ENTITIES_LOADING_RETRY_TICKS = 20;

        /** Priority of the goal that walks a resident home. */
        public static final int HOME_GOAL_PRIORITY = 5;

        /** Walking speed of a resident on its way home. */
        public static final double HOME_GOAL_SPEED = 1.0;

        /** Ahead of everything else a mob does. */
        public static final int GRUDGE_PRIORITY = -1;

        /** Slowest speed a landmark file may give a resident. */
        public static final double MIN_SPEED = 0.1;

        /** Fastest speed a landmark file may give a resident. */
        public static final double MAX_SPEED = 3.0;

        /** Widest chase or flee distance a landmark file may give. */
        public static final int MAX_RANGE = 128;

        /**
         * Entity data that decides identity, placement or lifetime: the landmark sets these, a
         * resident's nbt never does.
         */
        public static final Set<String> PROTECTED_NBT_KEYS =
                Set.of(
                        "id",
                        "UUID",
                        "Pos",
                        "Motion",
                        "Rotation",
                        "OnGround",
                        "Passengers",
                        "PersistenceRequired",
                        "Leash",
                        "leash");

        /** What a resident slot may be called. */
        public static final Pattern SLOT_NAME = Pattern.compile("[a-z0-9_]+");

        /** No instances: only static members. */
        private Resident() {}
    }

    /** Named values of the commands for creators. */
    public static final class Tools {
        /** Permission level needed to run the commands for creators. */
        public static final int TOOLS_PERMISSION = 2;

        /** The most problems or slots one command writes to chat. */
        public static final int MAX_REPORT_LINES = 20;

        /** How many possible spots a side the timing command checks. */
        public static final int TIMING_SPOTS_PER_SIDE = 8;

        /** Nanoseconds in a millisecond. */
        public static final double NANOS_PER_MILLI = 1_000_000.0;

        /** Name of the check command's landmark argument. */
        public static final String CHECK_ARGUMENT = "landmark";

        /** The system property that makes a server validate and exit. */
        public static final String VALIDATE_PROPERTY = "steadings.validate";

        /** Name of the position command's coordinates argument. */
        public static final String POSITION_ARGUMENT = "pos";

        /** How far the position command looks for the block asked about. */
        public static final double LOOK_DISTANCE = 20;

        /** No instances: only static members. */
        private Tools() {}
    }

    /**
     * Named values of logging. Its own class, so that tests which load no logger stay free of one.
     */
    public static final class Log {
        /** The mod's one logger. */
        public static final Logger LOG = LoggerFactory.getLogger("Steadings");

        /** Holds constants only. */
        private Log() {}
    }

    /** Holds the areas only. */
    private Constants() {}
}
