package com.steadings.features.tools;

import static com.steadings.core.constants.ModConstants.MOD_ID;
import static com.steadings.core.constants.ToolsConstants.CHECK_ARGUMENT;
import static com.steadings.core.constants.ToolsConstants.MAX_REPORT_LINES;
import static com.steadings.core.constants.ToolsConstants.TOOLS_PERMISSION;
import static com.steadings.core.constants.ToolsConstants.VALIDATE_PROPERTY;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.steadings.Steadings;
import com.steadings.features.generation.LandmarkStructure;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.landmark.domain.Landmark;
import com.steadings.features.landmark.domain.LandmarkSnapshot;
import com.steadings.features.landmark.domain.LoadedLandmark;
import com.steadings.features.landmark.domain.TemplateReport;
import com.steadings.features.resident.domain.ResidentSlot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.apache.logging.log4j.LogManager;

/**
 * `/steadings validate`, `list`, `info` and `check`: what a creator needs to find out why a
 * landmark does not behave. All of them only read; nothing is placed, changed or generated.
 */
public final class CreatorCommands {

    private static final DynamicCommandExceptionType UNKNOWN =
            new DynamicCommandExceptionType(name ->
                    Component.literal(
                            "There is no landmark '"
                                    + name
                                    + "' in this world. Run /steadings validate"));

    /** How many landmarks can load, and everything found wrong. */
    record Validation(int loaded, List<String> problems) {
        Validation {
            problems = List.copyOf(problems);
        }
    }

    private final Supplier<LandmarkSnapshot> loader;
    private final BiFunction<Landmark, Registry<Biome>, List<String>> missing;
    private final BiFunction<MinecraftServer, LoadedLandmark, TemplateReport> installed;

    /**
     * @param loader reads the config folder as it is now
     * @param missing what a landmark names that the world does not have
     * @param installed what is wrong with the installed templates a landmark names
     */
    public CreatorCommands(
            Supplier<LandmarkSnapshot> loader,
            BiFunction<Landmark, Registry<Biome>, List<String>> missing,
            BiFunction<MinecraftServer, LoadedLandmark, TemplateReport> installed) {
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
        Validation validation = validation(event.getServer());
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
        validation.problems().forEach(problem -> Steadings.LOG.warn("{}", problem));
        switchedOff.forEach(id -> Steadings.LOG.warn("{} is switched off", id));
        Steadings.LOG.info(
                "Validation: {}, {} switched off",
                ToolReports.summary(validation.loaded(), validation.problems()),
                switchedOff.size());
        boolean failed = ToolReports.failed(validation.problems(), switchedOff.size());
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
                                                .requires(CreatorCommands::allowed)
                                                .executes(this::validate))
                                .then(
                                        Commands.literal("list")
                                                .requires(CreatorCommands::allowed)
                                                .executes(this::list))
                                .then(
                                        Commands.literal("info")
                                                .requires(CreatorCommands::allowed)
                                                .executes(this::info))
                                .then(
                                        Commands.literal("check")
                                                .requires(CreatorCommands::allowed)
                                                .then(
                                                        Commands.argument(
                                                                        CHECK_ARGUMENT,
                                                                        ResourceLocationArgument
                                                                                .id())
                                                                .suggests((context, builder) ->
                                                                        SharedSuggestionProvider
                                                                                .suggestResource(
                                                                                        landmarks(
                                                                                                context.getSource()
                                                                                                        .getLevel()),
                                                                                        builder))
                                                                .executes(this::check))));
    }

    private static boolean allowed(CommandSourceStack source) {
        return source.hasPermission(TOOLS_PERMISSION);
    }

    private static void say(CommandSourceStack source, String line) {
        source.sendSuccess(() -> Component.literal(line), false);
    }

    private static List<ResourceLocation> landmarks(ServerLevel level) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).entrySet().stream()
                .filter(entry -> entry.getValue() instanceof LandmarkStructure)
                .map(entry -> entry.getKey().location())
                .sorted(Comparator.comparing(ResourceLocation::toString))
                .toList();
    }

    /**
     * Reads the config folder again and reports what is wrong with it. The world keeps what it
     * loaded.
     */
    private int validate(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Validation validation = validation(source.getServer());
        validation.problems().forEach(problem -> Steadings.LOG.warn("{}", problem));
        say(source, ToolReports.summary(validation.loaded(), validation.problems()));
        ToolReports.capped(validation.problems(), MAX_REPORT_LINES)
                .forEach(line -> say(source, line));
        say(source, "Changes to the files take effect when the world is opened again.");
        return validation.loaded();
    }

    /** What reading the config folder now finds, with what this game does not have. */
    Validation validation(MinecraftServer server) {
        LandmarkSnapshot snapshot = loader.get();
        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        List<String> problems = new ArrayList<>(snapshot.problems());
        int usable = 0;
        for (LoadedLandmark loaded : snapshot.landmarks()) {
            problems.addAll(missing.apply(loaded.landmark(), biomes));
            TemplateReport report = installed.apply(server, loaded);
            problems.addAll(report.fatal());
            problems.addAll(report.warnings());
            if (report.fatal().isEmpty()) usable++;
        }
        return new Validation(usable, problems);
    }

    /** The landmarks this world loaded, with how many of each are known in this dimension. */
    private int list(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        Registry<Structure> structures =
                level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var known = LandmarkSavedData.of(level).index().all();
        List<ResourceLocation> ids = landmarks(level);
        say(source, ids.size() + " landmark(s) loaded");
        for (ResourceLocation id : ids) {
            List<LandmarkRecord> found =
                    known.stream().filter(record -> record.type().equals(id.toString())).toList();
            long destroyed = found.stream().filter(LandmarkRecord::destroyed).count();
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
        Optional<LandmarkRecord> closest =
                ToolReports.closest(
                        LandmarkSavedData.of(level).index().all(), from.getX(), from.getZ());
        if (closest.isEmpty()) {
            say(source, "No landmark is known in this dimension yet.");
            return 0;
        }
        LandmarkRecord record = closest.get();
        say(
                source,
                record.type()
                        + " at "
                        + LandmarkSavedData.blockPos(record.position()).toShortString()
                        + ", "
                        + (int) ToolReports.distance(record, from.getX(), from.getZ())
                        + " blocks away, "
                        + (record.destroyed() ? "destroyed" : "standing"));
        if (source.getPlayer() != null) {
            say(source, "Your standing: " + record.memory().standing(source.getPlayer().getUUID()));
        }
        List<String> slots = new ArrayList<>();
        for (ResidentSlot slot : record.slots()) {
            slots.add(
                    slot.name()
                            + " at "
                            + LandmarkSavedData.blockPos(slot.marker()).toShortString()
                            + ": "
                            + ToolReports.state(slot, level.getGameTime()));
        }
        ToolReports.capped(slots, MAX_REPORT_LINES).forEach(line -> say(source, line));
        return 1;
    }

    /** Why a landmark would or would not generate in the chunk of whoever asks. */
    private int check(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        ResourceLocation given = ResourceLocationArgument.getId(context, CHECK_ARGUMENT);
        // A name without a namespace reads as Minecraft's, which has no landmarks: it means ours.
        ResourceLocation id =
                given.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)
                        ? ResourceLocation.fromNamespaceAndPath(MOD_ID, given.getPath())
                        : given;
        Holder<Structure> holder =
                level.registryAccess()
                        .registryOrThrow(Registries.STRUCTURE)
                        .getHolder(ResourceKey.create(Registries.STRUCTURE, id))
                        .filter(found -> found.value() instanceof LandmarkStructure)
                        .orElseThrow(() -> UNKNOWN.create(id.toString()));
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
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        var refusal =
                landmark.refusal(
                        new Structure.GenerationContext(
                                level.registryAccess(),
                                generator,
                                generator.getBiomeSource(),
                                level.getChunkSource().randomState(),
                                level.getStructureManager(),
                                level.getSeed(),
                                chunk,
                                level,
                                landmark.biomes()::contains));
        say(source, id + " in chunk " + chunk.x + ", " + chunk.z + ":");
        say(
                source,
                offered
                        ? "Spacing: this chunk is one it is tried in."
                        : "Spacing: this chunk is not one it is tried in (\"spacing\", \"frequency\","
                                + " \"exclusionZone\"). Use /steadings locate.");
        say(
                source,
                refusal.map(reason -> "Ground: " + ToolReports.explain(reason) + ".")
                        .orElse("Ground: it could generate here."));
        return offered && refusal.isEmpty() ? 1 : 0;
    }
}
