package com.steadings.features.landmark;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.game.mappers.AnchorSettingsMapper;
import com.steadings.features.landmark.data.datasources.LandmarkConfigDataSource;
import com.steadings.features.landmark.data.parsers.LandmarkParser;
import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.landmark.game.datasources.StructureSetDataSource;
import com.steadings.features.landmark.game.elements.ResidentElement;
import com.steadings.features.landmark.game.handlers.LandmarkEventHandler;
import com.steadings.features.landmark.game.handlers.LandmarkLifecycleHandler;
import com.steadings.features.landmark.game.handlers.LandmarkStartupHandler;
import com.steadings.features.landmark.game.packsources.LandmarkPackSource;
import com.steadings.features.landmark.game.parsers.SnbtKeyParser;
import com.steadings.features.landmark.game.parsers.TemplateParser;
import com.steadings.features.landmark.game.structures.LandmarkStructure;
import com.steadings.features.landmark.reaction.game.handlers.ReactionHandler;
import com.steadings.features.landmark.reaction.game.handlers.ReinforcementHandler;
import com.steadings.features.landmark.resident.game.handlers.ResidentLifecycleHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the running of landmarks: their datapack, state, residents, events and checks. */
public final class LandmarkSlice {
    /** Registers the mod's structure pool element types. */
    private static final DeferredRegister<StructurePoolElementType<?>> POOL_ELEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_POOL_ELEMENT, MOD_ID);

    /** Registers the landmark structure type. */
    private static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);

    /** `steadings:landmark`: the structure type every configured landmark generates as. */
    public static final DeferredHolder<StructureType<?>, StructureType<LandmarkStructure>>
            LANDMARK_STRUCTURE =
                    STRUCTURE_TYPES.register("landmark", () -> () -> LandmarkStructure.CODEC);

    /**
     * `steadings:resident_element`: a single template that spawns a resident at each configured
     * resident position.
     */
    public static final DeferredHolder<
                    StructurePoolElementType<?>, StructurePoolElementType<ResidentElement>>
            RESIDENT_ELEMENT =
                    POOL_ELEMENTS.register("resident_element", () -> () -> ResidentElement.CODEC);

    /** Answers landmark events. */
    private final ReactionHandler reactions = new ReactionHandler(SavedLandmarkRepository::of);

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
        STRUCTURE_TYPES.register(modBus);
        POOL_ELEMENTS.register(modBus);
        ResidentLifecycleHandler residents =
                new ResidentLifecycleHandler(events, SavedLandmarkRepository::of);
        new LandmarkLifecycleHandler(residents, events).register(gameBus);
        residents.register(gameBus);
        events.register(gameBus);
        new ReinforcementHandler(SavedLandmarkRepository::of).register(gameBus);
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
