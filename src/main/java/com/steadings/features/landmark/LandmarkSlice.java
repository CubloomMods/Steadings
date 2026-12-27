package com.steadings.features.landmark;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.game.mappers.AnchorSettingsMapper;
import com.steadings.features.landmark.data.datasources.LandmarkConfigDataSource;
import com.steadings.features.landmark.data.parsers.LandmarkParser;
import com.steadings.features.landmark.game.datasources.StructureSetDataSource;
import com.steadings.features.landmark.game.handlers.LandmarkEventHandler;
import com.steadings.features.landmark.game.handlers.LandmarkLifecycleHandler;
import com.steadings.features.landmark.game.handlers.LandmarkStartupHandler;
import com.steadings.features.landmark.game.packsources.LandmarkPackSource;
import com.steadings.features.landmark.game.parsers.SnbtKeyParser;
import com.steadings.features.landmark.game.parsers.TemplateParser;
import com.steadings.features.landmark.reaction.game.handlers.ReactionHandler;
import com.steadings.features.landmark.reaction.game.handlers.ReinforcementHandler;
import com.steadings.features.landmark.resident.game.handlers.ResidentLifecycleHandler;
import net.minecraft.server.packs.PackType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/** Registers the running of landmarks: their datapack, state, residents, events and checks. */
public final class LandmarkSlice {
    /** Answers landmark events. */
    private final ReactionHandler reactions = new ReactionHandler();

    /** What happens to landmarks, handed to their reactions. */
    private final LandmarkEventHandler events =
            new LandmarkEventHandler((server, event) -> {
                LOG.debug("{}", event);
                reactions.react(server, event);
            });

    /** What landmark events go through, for the parts that report them. */
    public LandmarkEventHandler events() {
        return events;
    }

    /** The reader of the creator's config folder. */
    public static LandmarkConfigDataSource loader() {
        return new LandmarkConfigDataSource(
                FMLPaths.CONFIGDIR.get().resolve(MOD_ID),
                new LandmarkParser(SnbtKeyParser::of),
                TemplateParser::inspect,
                StructureSetDataSource::isShipped,
                AnchorSettingsMapper::usable);
    }

    /**
     * Listens in the order a tick needs: landmarks confirm anchors before residents spawn, and
     * events are delivered after what noticed them.
     */
    public void register(IEventBus modBus, IEventBus gameBus, String version) {
        ResidentLifecycleHandler residents = new ResidentLifecycleHandler(events);
        new LandmarkLifecycleHandler(residents, events).register(gameBus);
        residents.register(gameBus);
        events.register(gameBus);
        new ReinforcementHandler().register(gameBus);
        modBus.addListener((AddPackFindersEvent event) -> addLandmarkPack(event, version));
        gameBus.addListener(
                (ServerAboutToStartEvent event) -> LandmarkStartupHandler.check(event.getServer()));
    }

    /** Offers the configured landmarks as a datapack to each world that is opened. */
    private static void addLandmarkPack(AddPackFindersEvent event, String version) {
        // A trusted repository lists what a client may skip downloading; these files exist only
        // where the config is.
        if (event.getPackType() != PackType.SERVER_DATA || event.isTrusted()) return;
        event.addRepositorySource(new LandmarkPackSource(MOD_ID, version, loader()::load));
    }
}
