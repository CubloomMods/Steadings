package com.steadings.features.tools.game.commands;

import static com.steadings.core.constants.Constants.Locate.LOCATE_ARGUMENT;
import static com.steadings.core.constants.Constants.Locate.LOCATE_PERMISSION;
import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.steadings.features.landmark.game.structures.LandmarkStructure;
import com.steadings.features.tools.data.datasources.LocateConfigDataSource;
import com.steadings.features.tools.data.repositories.LocateResultRepository;
import com.steadings.features.tools.game.dtos.LocateSearchDto;
import com.steadings.features.tools.game.formatters.LocateMessageFormatter;
import com.steadings.features.tools.game.handlers.LocateSearchHandler;
import com.steadings.features.tools.game.parsers.LandmarkIdParser;
import com.steadings.features.tools.game.services.LocateSearchService;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * `/steadings locate <landmark>`: /locate for landmarks that still stand. It searches as /locate
 * does and passes over the places the landmark state knows as destroyed. A player's search runs
 * over the following ticks; without a player it answers at once.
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

    /** Runs players' searches. */
    private final LocateSearchHandler searches;

    /** Where results are written. */
    private final LocateResultRepository results;

    /** How far a player's search reaches. */
    private final LocateConfigDataSource config;

    /** The command over these collaborators. */
    public LocateLandmarkCommand(
            LocateSearchHandler searches,
            LocateResultRepository results,
            LocateConfigDataSource config) {
        this.searches = searches;
        this.results = results;
        this.config = config;
    }

    /** Adds {@code /steadings locate}. */
    public void register(RegisterCommandsEvent event) {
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
                                                                                        LandmarkIdParser
                                                                                                .in(
                                                                                                        context.getSource()
                                                                                                                .getLevel()),
                                                                                        builder))
                                                                .executes(this::locate))));
    }

    /**
     * Searches for the nearest standing landmark and overwrites the command storage {@code
     * steadings:locate}. A player gets 1 at once and the answer later, others the distance.
     */
    private int locate(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        ServerPlayer player = source.getPlayer();
        Optional<UUID> owner = Optional.ofNullable(player).map(ServerPlayer::getUUID);
        owner.ifPresent(id -> searches.cancel(source.getServer(), id));
        // Stored before anything can fail, so that no failure leaves an earlier position behind.
        results.notFound(source.getServer(), owner);
        ResourceLocation id =
                LandmarkIdParser.meant(ResourceLocationArgument.getId(context, LOCATE_ARGUMENT));
        Registry<Structure> structures =
                level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Holder<Structure> landmark =
                structures
                        .getHolder(ResourceKey.create(Registries.STRUCTURE, id))
                        .filter(holder -> holder.value() instanceof LandmarkStructure)
                        .orElseThrow(() -> UNKNOWN.create(id.toString()));
        BlockPos from = BlockPos.containing(source.getPosition());
        if (player != null) {
            searches.start(
                    player,
                    LocateSearchService.search(
                            source, id, landmark, from, OptionalInt.of(config.radius())));
            return 1;
        }
        LocateSearchDto search =
                LocateSearchService.search(source, id, landmark, from, OptionalInt.empty());
        while (!search.search().done()) search.search().advance();
        BlockPos found = search.search().found().orElseThrow(() -> NOT_FOUND.create(id.toString()));
        results.found(source.getServer(), owner, id, level.dimension(), found);
        source.sendSuccess(() -> LocateMessageFormatter.found(id, from, found), false);
        return LocateMessageFormatter.distance(from, found);
    }
}
