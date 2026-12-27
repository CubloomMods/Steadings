package com.steadings.features.tools.game.commands;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Mod.MOD_ID;
import static com.steadings.core.constants.Constants.Tools.CHECK_ARGUMENT;
import static com.steadings.core.constants.Constants.Tools.LOOK_DISTANCE;
import static com.steadings.core.constants.Constants.Tools.MAX_REPORT_LINES;
import static com.steadings.core.constants.Constants.Tools.POSITION_ARGUMENT;
import static com.steadings.core.constants.Constants.Tools.TIMING_SPOTS_PER_SIDE;
import static com.steadings.core.constants.Constants.Tools.TOOLS_PERMISSION;
import static com.steadings.core.constants.Constants.Tools.VALIDATE_PROPERTY;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.landmark.domain.entities.LandmarkEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.domain.entities.LandmarkSnapshotEntity;
import com.steadings.features.landmark.domain.entities.LoadedLandmarkEntity;
import com.steadings.features.landmark.domain.entities.TemplateReportEntity;
import com.steadings.features.landmark.game.elements.ResidentElement;
import com.steadings.features.landmark.game.structures.LandmarkStructure;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.tools.domain.dtos.LandmarkValidationDto;
import com.steadings.features.tools.domain.entities.TimedSpotEntity;
import com.steadings.features.tools.domain.formatters.ToolReportFormatter;
import com.steadings.features.tools.game.parsers.LandmarkIdParser;
import com.steadings.shared.domain.entities.PointEntity;
import com.steadings.shared.game.mappers.PointMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.apache.logging.log4j.LogManager;

/**
 * `/steadings validate`, `list`, `info`, `check` and `timing`: what a creator needs to find out why
 * a landmark does not behave. All of them only read; nothing is placed, changed or generated.
 */
public final class CreatorCommand {

    /** The error for a landmark the world does not have. */
    private static final DynamicCommandExceptionType UNKNOWN =
            new DynamicCommandExceptionType(name ->
                    Component.literal(
                            "There is no landmark '"
                                    + name
                                    + "' in this world. Run /steadings validate"));

    /** Reads the config folder as it is now. */
    private final Supplier<LandmarkSnapshotEntity> loader;

    /** What a landmark names that the world does not have. */
    private final BiFunction<LandmarkEntity, Registry<Biome>, List<String>> missing;

    /** What is wrong with the installed templates a landmark names. */
    private final BiFunction<MinecraftServer, LoadedLandmarkEntity, TemplateReportEntity> installed;

    /**
     * Builds the commands from what reads the config folder, finds missing names and checks
     * installed templates.
     */
    public CreatorCommand(
            Supplier<LandmarkSnapshotEntity> loader,
            BiFunction<LandmarkEntity, Registry<Biome>, List<String>> missing,
            BiFunction<MinecraftServer, LoadedLandmarkEntity, TemplateReportEntity> installed) {
        this.loader = loader;
        this.missing = missing;
        this.installed = installed;
    }

    /**
     * For a dedicated server started with {@code -Dsteadings.validate=true}: validates before any
     * world is loaded, writes the result to the log and ends the process, with status 1 when a
     * landmark was left out. It does nothing otherwise, so that the property never closes a game.
     */
    public void validateAndExit(ServerAboutToStartEvent event) {
        if (!Boolean.getBoolean(VALIDATE_PROPERTY) || !event.getServer().isDedicatedServer())
            return;
        LandmarkValidationDto validation = validation(event.getServer());
        List<String> switchedOff =
                event
                        .getServer()
                        .registryAccess()
                        .registryOrThrow(Registries.STRUCTURE)
                        .entrySet()
                        .stream()
                        .filter(entry ->
                                entry.getValue() instanceof LandmarkStructure landmark
                                        && landmark.suspended())
                        .map(entry -> entry.getKey().location().toString())
                        .sorted()
                        .toList();
        validation.problems().forEach(problem -> LOG.warn("{}", problem));
        switchedOff.forEach(id -> LOG.warn("{} is switched off", id));
        LOG.info(
                "Validation: {}, {} switched off",
                ToolReportFormatter.summary(validation.loaded(), validation.problems()),
                switchedOff.size());
        boolean failed = ToolReportFormatter.failed(validation.problems(), switchedOff.size());
        LogManager.shutdown();
        // Not System.exit: the server's shutdown hook would wait for this very thread.
        Runtime.getRuntime().halt(failed ? 1 : 0);
    }

    /** Adds the commands. */
    public void register(RegisterCommandsEvent event) {
        event.getDispatcher()
                .register(
                        Commands.literal(MOD_ID)
                                .then(
                                        Commands.literal("validate")
                                                .requires(CreatorCommand::allowed)
                                                .executes(this::validate))
                                .then(
                                        Commands.literal("list")
                                                .requires(CreatorCommand::allowed)
                                                .executes(this::list))
                                .then(
                                        Commands.literal("info")
                                                .requires(CreatorCommand::allowed)
                                                .executes(this::info))
                                .then(
                                        Commands.literal("check")
                                                .requires(CreatorCommand::allowed)
                                                .then(landmarkArgument().executes(this::check)))
                                .then(
                                        Commands.literal("timing")
                                                .requires(CreatorCommand::allowed)
                                                .then(landmarkArgument().executes(this::timing)))
                                .then(
                                        Commands.literal("position")
                                                .requires(CreatorCommand::allowed)
                                                .executes(context ->
                                                        position(context, looked(context)))
                                                .then(
                                                        Commands.argument(
                                                                        POSITION_ARGUMENT,
                                                                        BlockPosArgument.blockPos())
                                                                .executes(context ->
                                                                        position(
                                                                                context,
                                                                                Optional.of(
                                                                                        BlockPosArgument
                                                                                                .getBlockPos(
                                                                                                        context,
                                                                                                        POSITION_ARGUMENT)))))));
    }

    /** The argument that names a loaded landmark. */
    private static RequiredArgumentBuilder<CommandSourceStack, ResourceLocation>
            landmarkArgument() {
        return Commands.argument(CHECK_ARGUMENT, ResourceLocationArgument.id())
                .suggests((context, builder) ->
                        SharedSuggestionProvider.suggestResource(
                                LandmarkIdParser.in(context.getSource().getLevel()), builder));
    }

    /** The block a player is looking at, within reach of a long look. */
    private static Optional<BlockPos> looked(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) return Optional.empty();
        return player.pick(LOOK_DISTANCE, 1.0F, false) instanceof BlockHitResult hit
                        && hit.getType() == HitResult.Type.BLOCK
                ? Optional.of(hit.getBlockPos())
                : Optional.empty();
    }

    /** Where a block of a generated landmark is in its building, for a landmark file. */
    private int position(CommandContext<CommandSourceStack> context, Optional<BlockPos> asked) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        if (asked.isEmpty()) {
            say(source, "Look at a block of a landmark, or give its coordinates.");
            return 0;
        }
        BlockPos pos = asked.get();
        // Asking about an unloaded chunk would load or generate it, and this command only reads.
        if (!level.isLoaded(pos)) {
            say(source, pos.toShortString() + " is not loaded, so go there first.");
            return 0;
        }
        for (ResourceLocation id : LandmarkIdParser.in(level)) {
            Structure structure =
                    level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id);
            StructureStart start = level.structureManager().getStructureWithPieceAt(pos, structure);
            for (StructurePiece piece : start.getPieces()) {
                if (piece instanceof PoolElementStructurePiece element
                        && element.getElement() instanceof ResidentElement building
                        && piece.getBoundingBox().isInside(pos)) {
                    BlockPos from = pos.subtract(element.getPosition());
                    PointEntity at =
                            ToolReportFormatter.unturned(
                                    new PointEntity(from.getX(), from.getY(), from.getZ()),
                                    element.getRotation().ordinal());
                    copyable(
                            source,
                            id
                                    + ", template "
                                    + building.templateId()
                                            .map(ResourceLocation::toString)
                                            .orElse("?"),
                            ToolReportFormatter.text(at));
                    return 1;
                }
            }
        }
        say(source, pos.toShortString() + " is not in a generated landmark.");
        return 0;
    }

    /** A line that copies its value when clicked. */
    private static void copyable(CommandSourceStack source, String label, String value) {
        source.sendSuccess(
                () ->
                        Component.literal(label + ": " + value)
                                .withStyle(style ->
                                        style.withClickEvent(
                                                new ClickEvent(
                                                        ClickEvent.Action.COPY_TO_CLIPBOARD,
                                                        value))),
                false);
    }

    /** Whether the sender may use the creator commands. */
    private static boolean allowed(CommandSourceStack source) {
        return source.hasPermission(TOOLS_PERMISSION);
    }

    /** Sends one line to the sender. */
    private static void say(CommandSourceStack source, String line) {
        source.sendSuccess(() -> Component.literal(line), false);
    }

    /**
     * Reads the config folder again and reports what is wrong with it. The world keeps what it
     * loaded.
     */
    private int validate(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        LandmarkValidationDto validation = validation(source.getServer());
        validation.problems().forEach(problem -> LOG.warn("{}", problem));
        say(source, ToolReportFormatter.summary(validation.loaded(), validation.problems()));
        ToolReportFormatter.capped(validation.problems(), MAX_REPORT_LINES)
                .forEach(line -> say(source, line));
        say(source, "Changes to the files take effect when the world is opened again.");
        return validation.loaded();
    }

    /** What reading the config folder now finds, with what this game does not have. */
    LandmarkValidationDto validation(MinecraftServer server) {
        LandmarkSnapshotEntity snapshot = loader.get();
        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        List<String> problems = new ArrayList<>(snapshot.problems());
        int usable = 0;
        for (LoadedLandmarkEntity loaded : snapshot.landmarks()) {
            problems.addAll(missing.apply(loaded.landmark(), biomes));
            TemplateReportEntity report = installed.apply(server, loaded);
            problems.addAll(report.fatal());
            problems.addAll(report.warnings());
            if (report.fatal().isEmpty()) usable++;
        }
        return new LandmarkValidationDto(usable, problems);
    }

    /** The landmarks this world loaded, with how many of each are known in this dimension. */
    private int list(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        Registry<Structure> structures =
                level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var known = SavedLandmarkRepository.of(level).index().all();
        List<ResourceLocation> ids = LandmarkIdParser.in(level);
        say(source, ids.size() + " landmark(s) loaded");
        for (ResourceLocation id : ids) {
            List<LandmarkRecordEntity> found =
                    known.stream().filter(record -> record.type().equals(id.toString())).toList();
            long destroyed = found.stream().filter(LandmarkRecordEntity::destroyed).count();
            boolean off = ((LandmarkStructure) structures.get(id)).suspended();
            say(
                    source,
                    id
                            + ": "
                            + (found.size() - destroyed)
                            + " standing, "
                            + destroyed
                            + " destroyed"
                            + (off ? " (switched off, see the log)" : ""));
        }
        return ids.size();
    }

    /** The state of the known landmark closest to whoever asks. */
    private int info(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        BlockPos from = BlockPos.containing(source.getPosition());
        Optional<LandmarkRecordEntity> closest =
                ToolReportFormatter.closest(
                        SavedLandmarkRepository.of(level).index().all(), from.getX(), from.getZ());
        if (closest.isEmpty()) {
            say(source, "No landmark is known in this dimension yet.");
            return 0;
        }
        LandmarkRecordEntity record = closest.get();
        say(
                source,
                record.type()
                        + " at "
                        + PointMapper.blockPos(record.position()).toShortString()
                        + ", "
                        + (int) ToolReportFormatter.distance(record, from.getX(), from.getZ())
                        + " blocks away, "
                        + (record.destroyed() ? "destroyed" : "standing"));
        say(source, ToolReportFormatter.template(record.template()));
        if (source.getPlayer() != null) {
            say(source, "Your standing: " + record.memory().standing(source.getPlayer().getUUID()));
        }
        List<String> slots = new ArrayList<>();
        for (ResidentSlotEntity slot : record.slots()) {
            slots.add(
                    slot.name()
                            + " at "
                            + PointMapper.blockPos(slot.position()).toShortString()
                            + ": "
                            + ToolReportFormatter.state(slot, level.getGameTime()));
        }
        ToolReportFormatter.capped(slots, MAX_REPORT_LINES).forEach(line -> say(source, line));
        return 1;
    }

    /** Why a landmark would or would not generate in the chunk of whoever asks. */
    private int check(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        Holder<Structure> holder = named(context);
        ResourceLocation id = holder.unwrapKey().orElseThrow().location();
        LandmarkStructure landmark = (LandmarkStructure) holder.value();
        ChunkPos chunk = new ChunkPos(BlockPos.containing(source.getPosition()));
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        var placements = state.getPlacementsForStructure(holder);
        if (placements.isEmpty()) {
            say(
                    source,
                    id
                            + " never generates here: this dimension has none of its biomes, or the"
                            + " world type (such as superflat) leaves it out.");
            return 0;
        }
        boolean offered =
                placements.stream()
                        .anyMatch(placement -> placement.isStructureChunk(state, chunk.x, chunk.z));
        var here = generation(level, landmark, chunk);
        var refusal = landmark.refusal(here);
        say(source, id + " in chunk " + chunk.x + ", " + chunk.z + ":");
        say(source, ToolReportFormatter.template(Optional.of(landmark.template(here).toString())));
        say(
                source,
                offered
                        ? "Spacing: this chunk is one it is tried in."
                        : "Spacing: this chunk is not one it is tried in (\"spacing\", \"frequency\","
                                + " \"exclusionZone\"). Use /steadings locate.");
        say(
                source,
                refusal.map(reason -> "Ground: " + ToolReportFormatter.explain(reason) + ".")
                        .orElse("Ground: it could generate here."));
        return offered && refusal.isEmpty() ? 1 : 0;
    }

    /** The landmark the command names, which this world has. */
    private static Holder<Structure> named(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ResourceLocation id =
                LandmarkIdParser.meant(ResourceLocationArgument.getId(context, CHECK_ARGUMENT));
        return context.getSource()
                .getLevel()
                .registryAccess()
                .registryOrThrow(Registries.STRUCTURE)
                .getHolder(ResourceKey.create(Registries.STRUCTURE, id))
                .filter(found -> found.value() instanceof LandmarkStructure)
                .orElseThrow(() -> UNKNOWN.create(id.toString()));
    }

    /** What generation would ask a landmark about one chunk. */
    private static Structure.GenerationContext generation(
            ServerLevel level, LandmarkStructure landmark, ChunkPos chunk) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        return new Structure.GenerationContext(
                level.registryAccess(),
                generator,
                generator.getBiomeSource(),
                level.getChunkSource().randomState(),
                level.getStructureManager(),
                level.getSeed(),
                chunk,
                level,
                landmark.biomes()::contains);
    }

    /**
     * How long the possible spots around whoever asks take to check, and why they are refused. The
     * server waits for it.
     */
    private int timing(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        Holder<Structure> holder = named(context);
        LandmarkStructure landmark = (LandmarkStructure) holder.value();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        ChunkPos from = new ChunkPos(BlockPos.containing(source.getPosition()));
        List<TimedSpotEntity> spots = new ArrayList<>();
        state.getPlacementsForStructure(holder).stream()
                .filter(RandomSpreadStructurePlacement.class::isInstance)
                .map(RandomSpreadStructurePlacement.class::cast)
                .findFirst()
                .ifPresent(placement -> {
                    for (int x = 0; x < TIMING_SPOTS_PER_SIDE; x++) {
                        for (int z = 0; z < TIMING_SPOTS_PER_SIDE; z++) {
                            ChunkPos chunk =
                                    placement.getPotentialStructureChunk(
                                            state.getLevelSeed(),
                                            from.x + placement.spacing() * x,
                                            from.z + placement.spacing() * z);
                            var there = generation(level, landmark, chunk);
                            long start = System.nanoTime();
                            var refusal = landmark.refusalFromNothing(there);
                            spots.add(new TimedSpotEntity(System.nanoTime() - start, refusal));
                        }
                    }
                });
        ToolReportFormatter.timing(spots).forEach(line -> say(source, line));
        return spots.size();
    }
}
