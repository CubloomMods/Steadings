package com.steadings.features.tools;

import static com.steadings.core.constants.LocateConstants.LOCATE_ARGUMENT;
import static com.steadings.core.constants.LocateConstants.LOCATE_PERMISSION;
import static com.steadings.core.constants.LocateConstants.LOCATE_RINGS;
import static com.steadings.core.constants.ModConstants.MOD_ID;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.steadings.features.generation.integration.LandmarkStructure;
import com.steadings.features.instance.LandmarkIndex;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * `/steadings locate <landmark>`: /locate for landmarks that still stand. It searches as /locate
 * does and passes over the places the landmark state knows as destroyed, so it finds unexplored
 * ones too and leaves the game's structure records alone.
 */
public final class LocateLandmarkCommand {

    /** The error for a name that is no landmark. */
    private static final DynamicCommandExceptionType UNKNOWN =
            new DynamicCommandExceptionType(name ->
                    Component.translatableEscape("commands.locate.structure.invalid", name));

    /** The error for finding none. */
    private static final DynamicCommandExceptionType NOT_FOUND =
            new DynamicCommandExceptionType(name ->
                    Component.translatableEscape("commands.locate.structure.not_found", name));

    /** No instances: only static members. */
    private LocateLandmarkCommand() {}

    /** Adds {@code /steadings locate}. */
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher()
                .register(
                        Commands.literal(MOD_ID)
                                .then(
                                        Commands.literal("locate")
                                                .requires(source ->
                                                        source.hasPermission(LOCATE_PERMISSION))
                                                .then(
                                                        Commands.argument(
                                                                        LOCATE_ARGUMENT,
                                                                        ResourceLocationArgument
                                                                                .id())
                                                                .suggests((context, builder) ->
                                                                        SharedSuggestionProvider
                                                                                .suggestResource(
                                                                                        landmarks(
                                                                                                context.getSource()
                                                                                                        .getLevel()),
                                                                                        builder))
                                                                .executes(
                                                                        LocateLandmarkCommand
                                                                                ::locate))));
    }

    /** The Steadings landmarks the world has. */
    private static List<ResourceLocation> landmarks(ServerLevel level) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).entrySet().stream()
                .filter(entry -> entry.getValue() instanceof LandmarkStructure)
                .map(entry -> entry.getKey().location())
                .toList();
    }

    /** Finds the nearest standing landmark and answers as {@code /locate} does. */
    private static int locate(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        ResourceLocation given = ResourceLocationArgument.getId(context, LOCATE_ARGUMENT);
        // A name without a namespace reads as Minecraft's, which has no landmarks: it means ours.
        ResourceLocation id =
                given.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)
                        ? ResourceLocation.fromNamespaceAndPath(MOD_ID, given.getPath())
                        : given;
        Registry<Structure> structures =
                level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Holder<Structure> landmark =
                structures
                        .getHolder(ResourceKey.create(Registries.STRUCTURE, id))
                        .filter(holder -> holder.value() instanceof LandmarkStructure)
                        .orElseThrow(() -> UNKNOWN.create(id.toString()));
        BlockPos from = BlockPos.containing(source.getPosition());
        BlockPos found =
                nearest(level, id, landmark, from)
                        .orElseThrow(() -> NOT_FOUND.create(id.toString()));
        return report(source, id, from, found);
    }

    /** Searches the rings of each placement, passing over destroyed landmarks. */
    private static Optional<BlockPos> nearest(
            ServerLevel level, ResourceLocation id, Holder<Structure> landmark, BlockPos from) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        List<RandomSpreadStructurePlacement> placements =
                state.getPlacementsForStructure(landmark).stream()
                        .filter(RandomSpreadStructurePlacement.class::isInstance)
                        .map(RandomSpreadStructurePlacement.class::cast)
                        .toList();
        LandmarkIndex known = LandmarkSavedData.of(level).index();
        int chunkX = SectionPos.blockToSectionCoord(from.getX());
        int chunkZ = SectionPos.blockToSectionCoord(from.getZ());
        return RingSearch.first(
                LOCATE_RINGS,
                placements,
                (placement, cellX, cellZ) -> {
                    ChunkPos chunk =
                            placement.getPotentialStructureChunk(
                                    state.getLevelSeed(),
                                    chunkX + placement.spacing() * cellX,
                                    chunkZ + placement.spacing() * cellZ);
                    // Asked first: a destroyed place is known, so there is nothing to look up for
                    // it.
                    if (known.get(id.toString(), chunk.toLong())
                            .filter(LandmarkRecord::destroyed)
                            .isPresent()) return Optional.empty();
                    return generates(level, landmark.value(), placement, chunk)
                            ? Optional.of(placement.getLocatePos(chunk))
                            : Optional.empty();
                },
                found -> (long) from.distSqr(found));
    }

    /**
     * Whether the structure has a start in a chunk, finding out as /locate does: no chunk is
     * generated further than its starts.
     */
    private static boolean generates(
            ServerLevel level,
            Structure structure,
            RandomSpreadStructurePlacement placement,
            ChunkPos chunk) {
        StructureCheckResult presence =
                level.structureManager().checkStructurePresence(chunk, structure, placement, false);
        if (presence != StructureCheckResult.CHUNK_LOAD_NEEDED)
            return presence == StructureCheckResult.START_PRESENT;
        ChunkAccess access = level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS);
        StructureStart start =
                level.structureManager()
                        .getStartForStructure(SectionPos.bottomOf(access), structure, access);
        return start != null && start.isValid();
    }

    /** In /locate's words, with coordinates that suggest the teleport. */
    private static int report(
            CommandSourceStack source, ResourceLocation id, BlockPos from, BlockPos found) {
        long dx = found.getX() - (long) from.getX();
        long dz = found.getZ() - (long) from.getZ();
        int distance = (int) Math.sqrt((double) (dx * dx + dz * dz));
        Component coordinates =
                ComponentUtils.wrapInSquareBrackets(
                                Component.translatable(
                                        "chat.coordinates", found.getX(), "~", found.getZ()))
                        .withStyle(style ->
                                style.withColor(ChatFormatting.GREEN)
                                        .withClickEvent(
                                                new ClickEvent(
                                                        ClickEvent.Action.SUGGEST_COMMAND,
                                                        "/tp @s "
                                                                + found.getX()
                                                                + " ~ "
                                                                + found.getZ()))
                                        .withHoverEvent(
                                                new HoverEvent(
                                                        HoverEvent.Action.SHOW_TEXT,
                                                        Component.translatable(
                                                                "chat.coordinates.tooltip"))));
        source.sendSuccess(
                () ->
                        Component.translatable(
                                "commands.locate.structure.success",
                                id.toString(),
                                coordinates,
                                distance),
                false);
        return distance;
    }
}
