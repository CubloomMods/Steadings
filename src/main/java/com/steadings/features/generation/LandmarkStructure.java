package com.steadings.features.generation;

import static com.steadings.core.constants.GenerationConstants.LAKE_MARGIN;
import static com.steadings.core.constants.GenerationConstants.MAX_KNOWN_HEIGHTS;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.Steadings;
import com.steadings.core.constants.Enums.GenerationRefusal;
import com.steadings.features.resident.data.ResidentCodec;
import com.steadings.features.resident.domain.Resident;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

/**
 * A landmark as a structure: one template out of its variants, centred on the start chunk.
 * Minecraft's structure set decides which chunks are asked; this decides whether something
 * generates there and what.
 *
 * <p>Everything is worked out from the world seed, the registries, the biome source and the terrain
 * noise. No chunk is read, so the answer is the same whenever it is asked, on any thread, and a
 * neighbour's answer can be worked out from here. The one thing remembered is ground heights, which
 * only saves working them out again.
 */
public final class LandmarkStructure extends Structure {
    /** One building it can generate as, and where things go in it. */
    private record Variant(
            ResourceLocation template,
            int weight,
            Map<String, List<BlockPos>> residents,
            Map<String, List<BlockPos>> containers,
            Optional<BlockPos> anchor) {
        private static final Codec<Variant> CODEC =
                RecordCodecBuilder.create(i ->
                        i.group(
                                        ResourceLocation.CODEC
                                                .fieldOf("template")
                                                .forGetter(Variant::template),
                                        ExtraCodecs.POSITIVE_INT
                                                .fieldOf("weight")
                                                .forGetter(Variant::weight),
                                        Codec.unboundedMap(Codec.STRING, BlockPos.CODEC.listOf())
                                                .optionalFieldOf("residents", Map.of())
                                                .forGetter(Variant::residents),
                                        Codec.unboundedMap(Codec.STRING, BlockPos.CODEC.listOf())
                                                .optionalFieldOf("loot", Map.of())
                                                .forGetter(Variant::containers),
                                        BlockPos.CODEC
                                                .optionalFieldOf("anchor")
                                                .forGetter(Variant::anchor))
                                .apply(i, Variant::new));
    }

    /** What one landmark would do in one chunk, were there no other landmarks. */
    private sealed interface Attempt {}

    /** Where and how it would generate. */
    private record Site(BlockPos centre, PoolElementStructurePiece piece) implements Attempt {}

    /** Why it would not. */
    private record Refused(GenerationRefusal reason) implements Attempt {}

    /**
     * The heights known of each dimension. Minecraft makes a new {@link RandomState} for every
     * dimension of every world, and an entry goes when its state does.
     */
    private static final Map<RandomState, Heights<Heightmap.Types>> HEIGHTS =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** The building one landmark would put in one chunk, before the ground is looked at. */
    private record Draw(ResidentElement element, int turns, Vec3i size, Footprint footprint) {}

    /** How the structure type is read from and written to world generation files. */
    public static final MapCodec<LandmarkStructure> CODEC =
            RecordCodecBuilder.mapCodec(i ->
                    i.group(
                                    settingsCodec(i),
                                    ExtraCodecs.nonEmptyList(Variant.CODEC.listOf())
                                            .fieldOf("variants")
                                            .forGetter(structure -> structure.variants),
                                    Codec.unboundedMap(Codec.STRING, ResidentCodec.CODEC)
                                            .fieldOf("residents")
                                            .forGetter(structure -> structure.residents),
                                    Heightmap.Types.CODEC
                                            .optionalFieldOf("heightmap")
                                            .forGetter(structure -> structure.heightmap),
                                    Codec.INT
                                            .fieldOf("y_offset")
                                            .forGetter(structure -> structure.yOffset),
                                    Codec.INT
                                            .fieldOf("max_height_difference")
                                            .forGetter(structure -> structure.maxHeightDifference),
                                    Codec.BOOL
                                            .fieldOf("allow_water")
                                            .forGetter(structure -> structure.allowWater),
                                    ExtraCodecs.NON_NEGATIVE_INT
                                            .fieldOf("min_distance")
                                            .forGetter(structure -> structure.minDistance),
                                    Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC)
                                            .optionalFieldOf("loot", Map.of())
                                            .forGetter(structure -> structure.loot),
                                    Codec.STRING
                                            .optionalFieldOf("reactions", "")
                                            .forGetter(structure -> structure.reactions),
                                    Codec.STRING
                                            .optionalFieldOf("anchor", "")
                                            .forGetter(structure -> structure.anchor),
                                    Codec.intRange(0, 3)
                                            .optionalFieldOf("quarter_turns")
                                            .forGetter(structure -> structure.quarterTurns),
                                    Codec.INT
                                            .optionalFieldOf("lake_margin", LAKE_MARGIN)
                                            .forGetter(structure -> structure.lakeMargin))
                            .apply(i, LandmarkStructure::new));

    private final List<Variant> variants;
    private final Map<String, Resident> residents;
    private final Optional<Heightmap.Types> heightmap;
    private final int yOffset;
    private final int maxHeightDifference;
    private final boolean allowWater;
    private final int minDistance;
    private final Map<String, ResourceLocation> loot;
    private final String reactions;
    private final String anchor;

    /** The one way it is turned, or empty when drawn for each place. */
    private final Optional<Integer> quarterTurns;

    /** Blocks kept between it and lakes; below zero lakes are not kept off. */
    private final int lakeMargin;

    /** Set once, before any chunk generates, and not saved: see suspend. */
    private volatile boolean suspended;

    private LandmarkStructure(
            StructureSettings settings,
            List<Variant> variants,
            Map<String, Resident> residents,
            Optional<Heightmap.Types> heightmap,
            int yOffset,
            int maxHeightDifference,
            boolean allowWater,
            int minDistance,
            Map<String, ResourceLocation> loot,
            String reactions,
            String anchor,
            Optional<Integer> quarterTurns,
            int lakeMargin) {
        super(settings);
        this.variants = List.copyOf(variants);
        this.residents = Map.copyOf(residents);
        this.heightmap = heightmap;
        this.yOffset = yOffset;
        this.maxHeightDifference = maxHeightDifference;
        this.allowWater = allowWater;
        this.minDistance = minDistance;
        this.loot = Map.copyOf(loot);
        this.reactions = reactions;
        this.anchor = anchor;
        this.quarterTurns = quarterTurns;
        this.lakeMargin = lakeMargin;
    }

    /** Blocks kept between this landmark and lakes; below zero lakes are not kept off. */
    public int lakeMargin() {
        return lakeMargin;
    }

    /**
     * Keeps this world's landmark from generating, for a mistake in the creator's files that only
     * shows once the game has read them. Like a landmark skipped at load, it then takes no space
     * from others either.
     */
    public void suspend() {
        suspended = true;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        Registry<Structure> structures =
                context.registryAccess().registryOrThrow(Registries.STRUCTURE);
        String id = structures.getKey(this).toString();
        return attempt(context, structures, id) instanceof Site site
                ? Optional.of(
                        new GenerationStub(site.centre(), pieces -> pieces.addPiece(site.piece())))
                : Optional.empty();
    }

    /**
     * Why this landmark does not generate in the context's chunk, or empty when it does. It says
     * nothing of whether the structure set offers the chunk. Nothing is placed or remembered.
     */
    public Optional<GenerationRefusal> refusal(GenerationContext context) {
        Registry<Structure> structures =
                context.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return attempt(context, structures, structures.getKey(this).toString())
                        instanceof Refused no
                ? Optional.of(no.reason())
                : Optional.empty();
    }

    /** The id of the template the context's chunk would get, whether or not it generates there. */
    public ResourceLocation template(GenerationContext context) {
        Registry<Structure> structures =
                context.registryAccess().registryOrThrow(Registries.STRUCTURE);
        String id = structures.getKey(this).toString();
        return variant(context, id, context.chunkPos()).template();
    }

    /** The site, or the first rule that keeps it from being used, other landmarks included. */
    private Attempt attempt(GenerationContext context, Registry<Structure> structures, String id) {
        Heights<Heightmap.Types> heights = heights(context);
        Attempt attempt = site(context, id, heights);
        if (attempt instanceof Site site
                && crowded(
                        context,
                        structures,
                        candidate(context, id, context.chunkPos()),
                        site,
                        heights)) {
            return new Refused(GenerationRefusal.CROWDED);
        }
        return attempt;
    }

    private static Heights<Heightmap.Types> heights(GenerationContext context) {
        return HEIGHTS.computeIfAbsent(
                context.randomState(), state -> new Heights<>(MAX_KNOWN_HEIGHTS));
    }

    @Override
    public StructureType<?> type() {
        return Steadings.LANDMARK_STRUCTURE.get();
    }

    /** Whether a mistake found as the world loaded keeps this landmark from generating. */
    public boolean suspended() {
        return suspended;
    }

    /**
     * What would generate in the context's chunk if there were no other landmarks, or why the place
     * does not suit.
     */
    private Attempt site(GenerationContext context, String id, Heights<Heightmap.Types> heights) {
        if (suspended) return new Refused(GenerationRefusal.SUSPENDED);
        ChunkPos chunk = context.chunkPos();
        Draw draw = draw(context, id, chunk);
        Rotation rotation = Rotation.values()[draw.turns()];
        ResidentElement element = draw.element();
        Vec3i size = draw.size();
        Footprint footprint = draw.footprint();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        // The template's bottom layer replaces the top block of the ground under the middle.
        int bottom =
                yOffset + heightmap.map(type -> ground(heights, context, type, x, z)).orElse(-1);
        if (bottom < context.heightAccessor().getMinBuildHeight()
                || bottom + size.getY() > context.heightAccessor().getMaxBuildHeight()) {
            return new Refused(GenerationRefusal.HEIGHT);
        }
        BlockPos centre = new BlockPos(x, bottom + 1, z);
        if (!context.validBiome()
                .test(
                        context.biomeSource()
                                .getNoiseBiome(
                                        QuartPos.fromBlock(x),
                                        QuartPos.fromBlock(bottom + 1),
                                        QuartPos.fromBlock(z),
                                        context.randomState().sampler()))) {
            return new Refused(GenerationRefusal.BIOME);
        }
        if (maxHeightDifference >= 0
                && heightmap.isPresent()
                && !footprint.level(
                        maxHeightDifference,
                        (column, row) -> ground(heights, context, heightmap.get(), column, row))) {
            return new Refused(GenerationRefusal.TERRAIN);
        }
        // The two heightmaps differ exactly where there is fluid above the ground.
        if (!allowWater
                && !footprint.dry(
                        (column, row) ->
                                ground(
                                        heights,
                                        context,
                                        Heightmap.Types.WORLD_SURFACE_WG,
                                        column,
                                        row),
                        (column, row) ->
                                ground(
                                        heights,
                                        context,
                                        Heightmap.Types.OCEAN_FLOOR_WG,
                                        column,
                                        row))) {
            return new Refused(GenerationRefusal.WATER);
        }
        // A rotated template does not extend from its origin towards positive x and z, so move the
        // origin until it covers the footprint.
        BoundingBox turned =
                element.getBoundingBox(context.structureTemplateManager(), BlockPos.ZERO, rotation);
        BlockPos origin =
                new BlockPos(
                        footprint.minX() - turned.minX(), bottom, footprint.minZ() - turned.minZ());
        return new Site(
                centre,
                new PoolElementStructurePiece(
                        context.structureTemplateManager(),
                        element,
                        origin,
                        element.getGroundLevelDelta(),
                        rotation,
                        element.getBoundingBox(
                                context.structureTemplateManager(), origin, rotation),
                        JigsawStructure.DEFAULT_LIQUID_SETTINGS));
    }

    private static int ground(
            Heights<Heightmap.Types> heights,
            GenerationContext context,
            Heightmap.Types type,
            int x,
            int z) {
        return heights.at(
                type,
                x,
                z,
                () ->
                        context.chunkGenerator()
                                .getFirstOccupiedHeight(
                                        x,
                                        z,
                                        type,
                                        context.heightAccessor(),
                                        context.randomState()));
    }

    private Draw draw(GenerationContext context, String id, ChunkPos chunk) {
        Variant variant = variant(context, id, chunk);
        int turns =
                quarterTurns.orElseGet(
                        () -> PlacementDraw.quarterTurns(context.seed(), id, chunk.x, chunk.z));
        ResidentElement element =
                ResidentElement.of(
                        variant.template(),
                        residents,
                        variant.residents(),
                        tables(variant),
                        reactions,
                        anchor,
                        variant.anchor());
        Vec3i size = element.size(context.structureTemplateManager());
        return new Draw(element, turns, size, footprint(chunk, size, turns));
    }

    /** The loot table of each container position of a building. */
    private Map<BlockPos, ResourceLocation> tables(Variant variant) {
        Map<BlockPos, ResourceLocation> tables = new HashMap<>();
        variant.containers()
                .forEach((name, positions) -> {
                    ResourceLocation table = loot.get(name);
                    if (table != null) positions.forEach(position -> tables.put(position, table));
                });
        return tables;
    }

    private Variant variant(GenerationContext context, String id, ChunkPos chunk) {
        return PlacementDraw.variant(
                context.seed(), id, chunk.x, chunk.z, variants, Variant::weight);
    }

    private static Footprint footprint(ChunkPos chunk, Vec3i size, int turns) {
        return Footprint.centred(
                chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), size.getX(), size.getZ(), turns);
    }

    /** The longest side any of its buildings can have, in blocks. */
    private int longestSide(GenerationContext context) {
        return variants.stream()
                .map(variant ->
                        context.structureTemplateManager()
                                .getOrCreate(variant.template())
                                .getSize())
                .mapToInt(size -> Math.max(size.getX(), size.getZ()))
                .max()
                .orElse(0);
    }

    /** The claim on a chunk, worked out from the template's size alone. */
    private Candidate candidate(GenerationContext context, String id, ChunkPos chunk) {
        Vec3i size =
                context.structureTemplateManager()
                        .getOrCreate(variant(context, id, chunk).template())
                        .getSize();
        return new Candidate(
                id,
                chunk.x,
                chunk.z,
                minDistance,
                PlacementDraw.priority(context.seed(), id, chunk.x, chunk.z),
                footprint(
                        chunk,
                        size,
                        PlacementDraw.quarterTurns(context.seed(), id, chunk.x, chunk.z)));
    }

    /** Whether another landmark has the better claim to this place. */
    private boolean crowded(
            GenerationContext context,
            Registry<Structure> structures,
            Candidate self,
            Site site,
            Heights<Heightmap.Types> heights) {
        Stream<Candidate> rivals =
                context.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).stream()
                        .flatMap(set -> rivals(context, structures, set, self));
        return Spacing.yields(
                self,
                rivals,
                rival -> {
                    LandmarkStructure other =
                            (LandmarkStructure)
                                    structures.get(ResourceLocation.parse(rival.landmark()));
                    Attempt there =
                            other.site(
                                    at(
                                            context,
                                            other,
                                            new ChunkPos(rival.chunkX(), rival.chunkZ())),
                                    rival.landmark(),
                                    heights);
                    return there instanceof Site theirs
                            && Spacing.clashes(
                                    self,
                                    rival,
                                    heightmap.isPresent() && heightmap.equals(other.heightmap),
                                    span(site),
                                    span(theirs));
                });
    }

    private static Span span(Site site) {
        BoundingBox box = site.piece().getBoundingBox();
        return new Span(box.minY(), box.maxY());
    }

    /** The chunks near a candidate where the landmarks of one structure set could start. */
    private Stream<Candidate> rivals(
            GenerationContext context,
            Registry<Structure> structures,
            StructureSet set,
            Candidate self) {
        if (!(set.placement() instanceof RandomSpreadStructurePlacement spread))
            return Stream.empty();
        return set.structures().stream()
                .map(entry -> entry.structure().value())
                .filter(LandmarkStructure.class::isInstance)
                .map(LandmarkStructure.class::cast)
                // One that cannot generate takes no space, and its templates may be unusable.
                .filter(other -> !other.suspended())
                .flatMap(other -> {
                    String id = structures.getKey(other).toString();
                    // Buildings centred on their chunks can meet only this many chunks apart.
                    int reach = (self.footprint().longestSide() + other.longestSide(context)) / 32;
                    // Copies of one landmark are kept apart by their structure set.
                    if (!id.equals(self.landmark()))
                        reach = Math.max(reach, Math.max(minDistance, other.minDistance) - 1);
                    int within = reach;
                    return Spacing.cells(self.chunkX(), within, spread.spacing())
                            .boxed()
                            .flatMap(cellX ->
                                    Spacing.cells(self.chunkZ(), within, spread.spacing())
                                            .mapToObj(cellZ ->
                                                    spread.getPotentialStructureChunk(
                                                            context.seed(),
                                                            cellX * spread.spacing(),
                                                            cellZ * spread.spacing())))
                            .filter(chunk ->
                                    spread.applyAdditionalChunkRestrictions(
                                            chunk.x, chunk.z, context.seed()))
                            // Asked before the building is worked out, which a loser never needs.
                            .filter(chunk ->
                                    self.outrankedBy(
                                            id,
                                            chunk.x,
                                            chunk.z,
                                            PlacementDraw.priority(
                                                    context.seed(), id, chunk.x, chunk.z)))
                            .map(chunk -> other.candidate(context, id, chunk));
                });
    }

    private static GenerationContext at(
            GenerationContext context, Structure structure, ChunkPos chunk) {
        return new GenerationContext(
                context.registryAccess(),
                context.chunkGenerator(),
                context.biomeSource(),
                context.randomState(),
                context.structureTemplateManager(),
                context.seed(),
                chunk,
                context.heightAccessor(),
                structure.biomes()::contains);
    }
}
