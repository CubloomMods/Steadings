package com.steadings.features.landmark.game.structures;

import static com.steadings.core.constants.Constants.Generation.HEIGHT_STEP;
import static com.steadings.core.constants.Constants.Generation.MAX_DROP;
import static com.steadings.core.constants.Constants.Generation.MAX_KNOWN_HEIGHTS;
import static com.steadings.core.constants.Constants.Generation.OCEAN_CORNERS_REFUSED;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.core.constants.Enums.FoundationStyle;
import com.steadings.core.constants.Enums.GenerationRefusal;
import com.steadings.core.constants.Enums.PlaceOn;
import com.steadings.features.landmark.LandmarkSlice;
import com.steadings.features.landmark.data.models.BuildingVariantModel;
import com.steadings.features.landmark.data.models.ClearModel;
import com.steadings.features.landmark.data.models.FoundationModel;
import com.steadings.features.landmark.data.models.KeepOutModel;
import com.steadings.features.landmark.domain.caches.HeightCache;
import com.steadings.features.landmark.domain.calculators.FoundationCalculator;
import com.steadings.features.landmark.domain.calculators.PlacementCalculator;
import com.steadings.features.landmark.domain.calculators.SpacingCalculator;
import com.steadings.features.landmark.domain.entities.CandidateEntity;
import com.steadings.features.landmark.domain.entities.ClearEntity;
import com.steadings.features.landmark.domain.entities.FootprintEntity;
import com.steadings.features.landmark.domain.entities.FoundationEntity;
import com.steadings.features.landmark.domain.entities.KeepOutEntity;
import com.steadings.features.landmark.domain.entities.SpanEntity;
import com.steadings.features.landmark.game.dtos.BuildingDrawDto;
import com.steadings.features.landmark.game.dtos.GenerationAttemptDto;
import com.steadings.features.landmark.game.dtos.RefusedGenerationDto;
import com.steadings.features.landmark.game.dtos.SiteGenerationDto;
import com.steadings.features.landmark.game.elements.ResidentElement;
import com.steadings.features.landmark.game.services.ClearingService;
import com.steadings.features.landmark.game.services.FootprintService;
import com.steadings.features.landmark.game.services.FoundationService;
import com.steadings.features.resident.data.mappers.ResidentMapper;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.WeakHashMap;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

/**
 * A landmark as a structure: one of its variants' templates, centred on a chunk the structure set
 * asks about. The answer comes from seed, registries, biomes and terrain noise, never from chunks,
 * so it is the same whenever it is asked, on any thread.
 */
public final class LandmarkStructure extends Structure {

    /**
     * The heights known of each dimension. Minecraft makes a new {@link RandomState} for every
     * dimension of every world, and an entry goes when its state does.
     */
    private static final Map<RandomState, HeightCache<Heightmap.Types>> HEIGHTS =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** How the structure type is read from and written to world generation files. */
    public static final MapCodec<LandmarkStructure> CODEC =
            RecordCodecBuilder.mapCodec(i ->
                    i.group(
                                    settingsCodec(i),
                                    ExtraCodecs.nonEmptyList(BuildingVariantModel.CODEC.listOf())
                                            .fieldOf("variants")
                                            .forGetter(structure -> structure.variants),
                                    Codec.unboundedMap(Codec.STRING, ResidentMapper.CODEC)
                                            .fieldOf("residents")
                                            .forGetter(structure -> structure.residents),
                                    Codec.STRING
                                            .xmap(
                                                    name ->
                                                            PlaceOn.valueOf(
                                                                    name.toUpperCase(Locale.ROOT)),
                                                    surface ->
                                                            surface.name().toLowerCase(Locale.ROOT))
                                            .fieldOf("place_on")
                                            .forGetter(structure -> structure.placeOn),
                                    Codec.INT
                                            .optionalFieldOf("height", 0)
                                            .forGetter(structure -> structure.height),
                                    Codec.INT
                                            .fieldOf("y_offset")
                                            .forGetter(structure -> structure.yOffset),
                                    Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC)
                                            .optionalFieldOf("loot", Map.of())
                                            .forGetter(structure -> structure.loot),
                                    ClearModel.CODEC
                                            .optionalFieldOf("clear", ClearEntity.NONE)
                                            .forGetter(structure -> structure.clear),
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
                                            .optionalFieldOf("no_monster_spawns")
                                            .forGetter(structure -> structure.noMonsterSpawns),
                                    KeepOutModel.CODEC
                                            .optionalFieldOf("keep_out", KeepOutEntity.DEFAULT)
                                            .forGetter(structure -> structure.keepOut),
                                    FoundationModel.CODEC
                                            .optionalFieldOf("foundation", FoundationEntity.DEFAULT)
                                            .forGetter(structure -> structure.foundation))
                            .apply(i, LandmarkStructure::new));

    /** The buildings it can generate as. */
    private final List<BuildingVariantModel> variants;

    /** Who lives there, by slot name. */
    private final Map<String, ResidentEntity> residents;

    /** What it stands on. */
    private final PlaceOn placeOn;

    /** Its height when it stands on no surface. */
    private final int height;

    /** How far up or down it is moved from that surface. */
    private final int yOffset;

    /** The loot table of each named container. */
    private final Map<String, ResourceLocation> loot;

    /** What is emptied around the building once placed. */
    private final ClearEntity clear;

    /** The reaction rules as the text they are saved as. */
    private final String reactions;

    /** The anchor settings as the text they are saved as. */
    private final String anchor;

    /** The one way it is turned, or empty when drawn for each place. */
    private final Optional<Integer> quarterTurns;

    /** The margin in which, as in the building, no monster spawns naturally. */
    private final Optional<Integer> noMonsterSpawns;

    /** What of world generation it keeps out. */
    private final KeepOutEntity keepOut;

    /** What goes into the gap under the building. */
    private final FoundationEntity foundation;

    /** Set once, before any chunk generates, and not saved: see suspend. */
    private volatile boolean suspended;

    /** Builds a landmark structure from what its world generation file says. */
    private LandmarkStructure(
            StructureSettings settings,
            List<BuildingVariantModel> variants,
            Map<String, ResidentEntity> residents,
            PlaceOn placeOn,
            int height,
            int yOffset,
            Map<String, ResourceLocation> loot,
            ClearEntity clear,
            String reactions,
            String anchor,
            Optional<Integer> quarterTurns,
            Optional<Integer> noMonsterSpawns,
            KeepOutEntity keepOut,
            FoundationEntity foundation) {
        super(settings);
        this.variants = List.copyOf(variants);
        this.residents = Map.copyOf(residents);
        this.placeOn = placeOn;
        this.height = height;
        this.yOffset = yOffset;
        this.loot = Map.copyOf(loot);
        this.clear = clear;
        this.reactions = reactions;
        this.anchor = anchor;
        this.quarterTurns = quarterTurns;
        this.noMonsterSpawns = noMonsterSpawns;
        this.keepOut = keepOut;
        this.foundation = foundation;
    }

    /** What of world generation it keeps out, and how far. */
    public KeepOutEntity keepOut() {
        return keepOut;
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
        return attempt(context, structures, id, heights(context)) instanceof SiteGenerationDto site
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
        return attempt(context, structures, structures.getKey(this).toString(), heights(context))
                        instanceof RefusedGenerationDto no
                ? Optional.of(no.reason())
                : Optional.empty();
    }

    /**
     * The same answer with no height remembered from before, so that timing it measures the work a
     * spot costs in unexplored land.
     */
    public Optional<GenerationRefusal> refusalFromNothing(GenerationContext context) {
        Registry<Structure> structures =
                context.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return attempt(
                                context,
                                structures,
                                structures.getKey(this).toString(),
                                new HeightCache<>(MAX_KNOWN_HEIGHTS))
                        instanceof RefusedGenerationDto no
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
    private GenerationAttemptDto attempt(
            GenerationContext context,
            Registry<Structure> structures,
            String id,
            HeightCache<Heightmap.Types> heights) {
        GenerationAttemptDto attempt = site(context, id, heights);
        if (attempt instanceof SiteGenerationDto site
                && crowded(
                        context,
                        structures,
                        candidate(context, id, context.chunkPos()),
                        site,
                        heights)) {
            return new RefusedGenerationDto(GenerationRefusal.CROWDED);
        }
        return attempt;
    }

    /** The height memory of the dimension being generated. */
    private static HeightCache<Heightmap.Types> heights(GenerationContext context) {
        return HEIGHTS.computeIfAbsent(
                context.randomState(), state -> new HeightCache<>(MAX_KNOWN_HEIGHTS));
    }

    /**
     * Once a chunk's part is placed: clears what the file asks around the building, sloping the
     * ground beside it, and fills the gaps under one on ground or sea floor with blended terrain.
     */
    @Override
    public void afterPlace(
            WorldGenLevel level,
            StructureManager structures,
            ChunkGenerator generator,
            RandomSource random,
            BoundingBox writable,
            ChunkPos chunk,
            PiecesContainer pieces) {
        List<BoundingBox> own =
                pieces.pieces().stream().map(StructurePiece::getBoundingBox).toList();
        if (!clear.equals(ClearEntity.NONE)) {
            List<BoundingBox> others =
                    structures
                            .startsForStructure(
                                    chunk, structure -> structure instanceof LandmarkStructure)
                            .stream()
                            .flatMap(start -> start.getPieces().stream())
                            .map(StructurePiece::getBoundingBox)
                            .filter(box -> !own.contains(box))
                            .toList();
            own.forEach(box -> ClearingService.clear(level, box, writable, clear, others));
        }
        // A gap asked for under the floor is not filled again.
        if (terrainAdaptation() != TerrainAdjustment.BEARD_THIN || clear.below() > 0) return;
        if (placeOn != PlaceOn.GROUND && placeOn != PlaceOn.SEA_FLOOR) return;
        List<BoundingBox> others =
                structures.startsForStructure(chunk, structure -> true).stream()
                        .flatMap(start -> start.getPieces().stream())
                        .map(StructurePiece::getBoundingBox)
                        .filter(box -> !own.contains(box))
                        .toList();
        // One set of heights for the chunk, so that each is asked for once.
        IntBinaryOperator terrain = terrain(level, generator);
        slope(level, writable, pieces, others, terrain);
        own.forEach(
                box -> FoundationService.fill(level, box, writable, foundation, terrain, others));
    }

    /** Slopes the ground away from each building, keeping off every other structure here. */
    private void slope(
            WorldGenLevel level,
            BoundingBox writable,
            PiecesContainer pieces,
            List<BoundingBox> others,
            IntBinaryOperator terrain) {
        for (StructurePiece piece : pieces.pieces()) {
            if (piece instanceof PoolElementStructurePiece pooled
                    && pooled.getElement() instanceof ResidentElement element) {
                FoundationService.slope(
                        level,
                        pooled.getBoundingBox(),
                        FootprintService.distances(
                                element.building(level.getLevel().getStructureManager()),
                                pooled.getRotation()),
                        pooled.getPosition(),
                        writable,
                        foundation,
                        terrain,
                        others);
                if (foundation.style() == FoundationStyle.ISLAND) {
                    FoundationService.island(
                            level,
                            pooled.getBoundingBox(),
                            FootprintService.inward(
                                    element.building(level.getLevel().getStructureManager()),
                                    pooled.getRotation()),
                            pooled.getPosition(),
                            writable,
                            foundation,
                            terrain,
                            others);
                }
            }
        }
    }

    /**
     * The height of the top block the world generator gives a column, before anything is shaped,
     * estimated from columns a few blocks apart, as asking for one is slow.
     */
    private static IntBinaryOperator terrain(WorldGenLevel level, ChunkGenerator generator) {
        RandomState random = level.getLevel().getChunkSource().randomState();
        return FoundationCalculator.sampled(
                (x, z) ->
                        generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random)
                                - 1,
                HEIGHT_STEP);
    }

    @Override
    public StructureType<?> type() {
        return LandmarkSlice.LANDMARK_STRUCTURE.get();
    }

    /** Whether a mistake found as the world loaded keeps this landmark from generating. */
    public boolean suspended() {
        return suspended;
    }

    /**
     * What would generate in the context's chunk if there were no other landmarks, or why the place
     * does not suit.
     */
    private GenerationAttemptDto site(
            GenerationContext context, String id, HeightCache<Heightmap.Types> heights) {
        if (suspended) return new RefusedGenerationDto(GenerationRefusal.SUSPENDED);
        ChunkPos chunk = context.chunkPos();
        BuildingDrawDto draw = draw(context, id, chunk);
        Rotation rotation = Rotation.values()[draw.turns()];
        ResidentElement element = draw.element();
        Vec3i size = draw.size();
        FootprintEntity footprint = draw.footprint();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        Optional<Heightmap.Types> surface = surface();
        // The height is slow to work out on unexplored ground, so what the biomes alone settle is
        // asked first. A fixed height costs nothing.
        if (surface.isPresent() && !anyHeightSuits(context, x, z)) {
            return new RefusedGenerationDto(GenerationRefusal.BIOME);
        }
        if (placeOn == PlaceOn.GROUND && atSea(context, footprint)) {
            return new RefusedGenerationDto(GenerationRefusal.WATER);
        }
        // The template's bottom layer replaces the top block of the ground it stands at.
        int bottom = yOffset + height - 1;
        if (surface.isPresent()) {
            OptionalInt floor =
                    footprint.floor(
                            placeOn == PlaceOn.WATER ? Integer.MAX_VALUE : MAX_DROP,
                            (column, row) -> ground(heights, context, surface.get(), column, row));
            if (floor.isEmpty()) return new RefusedGenerationDto(GenerationRefusal.TERRAIN);
            bottom = yOffset + floor.getAsInt();
        }
        if (bottom < context.heightAccessor().getMinBuildHeight()
                || bottom + size.getY() > context.heightAccessor().getMaxBuildHeight()) {
            return new RefusedGenerationDto(GenerationRefusal.HEIGHT);
        }
        BlockPos centre = new BlockPos(x, bottom + 1, z);
        if (!suits(context, x, QuartPos.fromBlock(bottom + 1), z)) {
            return new RefusedGenerationDto(GenerationRefusal.BIOME);
        }
        // The two heightmaps differ exactly where there is fluid above the ground.
        if (placeOn == PlaceOn.GROUND
                && !footprint.dryMiddle(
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
            return new RefusedGenerationDto(GenerationRefusal.WATER);
        }
        // A rotated template does not extend from its origin towards positive x and z, so move the
        // origin until it covers the footprint.
        BoundingBox turned =
                element.getBoundingBox(context.structureTemplateManager(), BlockPos.ZERO, rotation);
        BlockPos origin =
                new BlockPos(
                        footprint.minX() - turned.minX(), bottom, footprint.minZ() - turned.minZ());
        return new SiteGenerationDto(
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

    /** The heightmap it takes its height from, or empty for a fixed height. */
    private Optional<Heightmap.Types> surface() {
        return switch (placeOn) {
            case GROUND, WATER -> Optional.of(Heightmap.Types.WORLD_SURFACE_WG);
            case SEA_FLOOR -> Optional.of(Heightmap.Types.OCEAN_FLOOR_WG);
            case FIXED -> Optional.empty();
        };
    }

    /**
     * Whether too many corners lie in an ocean the landmark does not ask for, which the biomes say
     * without a height being worked out.
     */
    private static boolean atSea(GenerationContext context, FootprintEntity footprint) {
        int sea = QuartPos.fromBlock(context.chunkGenerator().getSeaLevel());
        int corners =
                footprint.corners((x, z) -> {
                    Holder<Biome> biome =
                            context.biomeSource()
                                    .getNoiseBiome(
                                            QuartPos.fromBlock(x),
                                            sea,
                                            QuartPos.fromBlock(z),
                                            context.randomState().sampler());
                    return biome.is(BiomeTags.IS_OCEAN) && !context.validBiome().test(biome);
                });
        return corners >= OCEAN_CORNERS_REFUSED;
    }

    /** Whether the biome at one height of a column, counted in quarts, is one of the landmark's. */
    private static boolean suits(GenerationContext context, int x, int quartY, int z) {
        return context.validBiome()
                .test(
                        context.biomeSource()
                                .getNoiseBiome(
                                        QuartPos.fromBlock(x),
                                        quartY,
                                        QuartPos.fromBlock(z),
                                        context.randomState().sampler()));
    }

    /** Whether a column has one of the landmark's biomes at any height, the sea's upwards first. */
    private static boolean anyHeightSuits(GenerationContext context, int x, int z) {
        int lowest = QuartPos.fromBlock(context.heightAccessor().getMinBuildHeight());
        int highest = QuartPos.fromBlock(context.heightAccessor().getMaxBuildHeight());
        int sea =
                Math.clamp(
                        QuartPos.fromBlock(context.chunkGenerator().getSeaLevel()),
                        lowest,
                        highest);
        return IntStream.concat(IntStream.rangeClosed(sea, highest), IntStream.range(lowest, sea))
                .anyMatch(quartY -> suits(context, x, quartY, z));
    }

    /** The ground height of one column, worked out once. */
    private static int ground(
            HeightCache<Heightmap.Types> heights,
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

    /** The building this landmark would put in a chunk. */
    private BuildingDrawDto draw(GenerationContext context, String id, ChunkPos chunk) {
        BuildingVariantModel variant = variant(context, id, chunk);
        int turns =
                PlacementCalculator.quarterTurns(
                        quarterTurns, context.seed(), id, chunk.x, chunk.z);
        ResidentElement element =
                ResidentElement.of(
                        variant.template(),
                        residents,
                        variant.residents(),
                        tables(variant),
                        reactions,
                        anchor,
                        variant.anchor(),
                        noMonsterSpawns);
        Vec3i size = element.size(context.structureTemplateManager());
        return new BuildingDrawDto(element, turns, size, footprint(chunk, size, turns));
    }

    /** The loot table of each container position of a building. */
    private Map<BlockPos, ResourceLocation> tables(BuildingVariantModel variant) {
        Map<BlockPos, ResourceLocation> tables = new HashMap<>();
        variant.containers()
                .forEach((name, positions) -> {
                    ResourceLocation table = loot.get(name);
                    if (table != null) positions.forEach(position -> tables.put(position, table));
                });
        return tables;
    }

    /** The variant drawn for a chunk. */
    private BuildingVariantModel variant(GenerationContext context, String id, ChunkPos chunk) {
        return PlacementCalculator.variant(
                context.seed(), id, chunk.x, chunk.z, variants, BuildingVariantModel::weight);
    }

    /** The ground a building covers when centred on a chunk. */
    private static FootprintEntity footprint(ChunkPos chunk, Vec3i size, int turns) {
        return FootprintEntity.centred(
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
    private CandidateEntity candidate(GenerationContext context, String id, ChunkPos chunk) {
        Vec3i size =
                context.structureTemplateManager()
                        .getOrCreate(variant(context, id, chunk).template())
                        .getSize();
        return new CandidateEntity(
                id,
                chunk.x,
                chunk.z,
                PlacementCalculator.priority(context.seed(), id, chunk.x, chunk.z),
                footprint(
                        chunk,
                        size,
                        PlacementCalculator.quarterTurns(
                                quarterTurns, context.seed(), id, chunk.x, chunk.z)));
    }

    /** Whether another landmark has the better claim to this place. */
    private boolean crowded(
            GenerationContext context,
            Registry<Structure> structures,
            CandidateEntity self,
            SiteGenerationDto site,
            HeightCache<Heightmap.Types> heights) {
        Stream<CandidateEntity> rivals =
                context.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).stream()
                        .flatMap(set -> rivals(context, structures, set, self));
        return SpacingCalculator.yields(
                self,
                rivals,
                rival -> {
                    LandmarkStructure other =
                            (LandmarkStructure)
                                    structures.get(ResourceLocation.parse(rival.landmark()));
                    GenerationAttemptDto there =
                            other.site(
                                    at(
                                            context,
                                            other,
                                            new ChunkPos(rival.chunkX(), rival.chunkZ())),
                                    rival.landmark(),
                                    heights);
                    return there instanceof SiteGenerationDto theirs
                            && SpacingCalculator.clashes(
                                    surface().isPresent() && surface().equals(other.surface()),
                                    span(site),
                                    span(theirs));
                });
    }

    /** The heights a building takes up. */
    private static SpanEntity span(SiteGenerationDto site) {
        BoundingBox box = site.piece().getBoundingBox();
        return new SpanEntity(box.minY(), box.maxY());
    }

    /** The chunks near a candidate where the landmarks of one structure set could start. */
    private Stream<CandidateEntity> rivals(
            GenerationContext context,
            Registry<Structure> structures,
            StructureSet set,
            CandidateEntity self) {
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
                    int within = (self.footprint().longestSide() + other.longestSide(context)) / 32;
                    return SpacingCalculator.cells(self.chunkX(), within, spread.spacing())
                            .boxed()
                            .flatMap(cellX ->
                                    SpacingCalculator.cells(self.chunkZ(), within, spread.spacing())
                                            .mapToObj(cellZ ->
                                                    spread.getPotentialStructureChunk(
                                                            context.seed(),
                                                            cellX * spread.spacing(),
                                                            cellZ * spread.spacing())))
                            // Asked before the building is worked out, which a loser never needs.
                            .filter(chunk ->
                                    self.outrankedBy(
                                            id,
                                            chunk.x,
                                            chunk.z,
                                            PlacementCalculator.priority(
                                                    context.seed(), id, chunk.x, chunk.z)))
                            .map(chunk -> other.candidate(context, id, chunk));
                });
    }

    /** The same generation context, asked about another structure and chunk. */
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
