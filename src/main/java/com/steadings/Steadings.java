package com.steadings;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.game.blocks.AnchorBlock;
import com.steadings.features.anchor.game.handlers.QuicksandHandler;
import com.steadings.features.anchor.game.handlers.RealSpotSyncHandler;
import com.steadings.features.anchor.game.mappers.AnchorSettingsMapper;
import com.steadings.features.anchor.game.processors.AnchorProcessor;
import com.steadings.features.landmark.anchor.game.handlers.RealAnchorHandler;
import com.steadings.features.landmark.data.datasources.LandmarkConfigDataSource;
import com.steadings.features.landmark.data.parsers.LandmarkParser;
import com.steadings.features.landmark.game.datasources.StructureSetDataSource;
import com.steadings.features.landmark.game.handlers.LandmarkEventHandler;
import com.steadings.features.landmark.game.handlers.LandmarkLifecycleHandler;
import com.steadings.features.landmark.game.handlers.LandmarkStartupHandler;
import com.steadings.features.landmark.game.packsources.LandmarkPackSource;
import com.steadings.features.landmark.game.parsers.SnbtKeyParser;
import com.steadings.features.landmark.game.parsers.TemplateParser;
import com.steadings.features.landmark.game.services.InstalledTemplateService;
import com.steadings.features.landmark.generation.game.elements.ResidentElement;
import com.steadings.features.landmark.generation.game.structures.LandmarkStructure;
import com.steadings.features.landmark.reaction.game.handlers.ReactionHandler;
import com.steadings.features.landmark.reaction.game.handlers.ReinforcementHandler;
import com.steadings.features.landmark.resident.game.handlers.ResidentLifecycleHandler;
import com.steadings.features.loot.game.processors.LootContainerProcessor;
import com.steadings.features.tools.game.commands.CreatorCommand;
import com.steadings.features.tools.game.commands.LocateLandmarkCommand;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Mod entry point: registers the structure type, the pool element, the processors and the anchor,
 * offers the configured landmarks as a datapack and tracks what generates.
 */
@Mod(MOD_ID)
public final class Steadings {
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

    /** Registers the structure processors. */
    private static final DeferredRegister<StructureProcessorType<?>> PROCESSORS =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, MOD_ID);

    /**
     * `steadings:loot_containers`: gives the containers a template marks their loot tables as it is
     * placed.
     */
    public static final DeferredHolder<
                    StructureProcessorType<?>, StructureProcessorType<LootContainerProcessor>>
            LOOT_CONTAINER_PROCESSOR =
                    PROCESSORS.register(
                            "loot_containers", () -> () -> LootContainerProcessor.CODEC);

    /** `steadings:anchor`: puts the block a landmark names where its template has the anchor. */
    public static final DeferredHolder<
                    StructureProcessorType<?>, StructureProcessorType<AnchorProcessor>>
            ANCHOR_PROCESSOR = PROCESSORS.register("anchor", () -> () -> AnchorProcessor.CODEC);

    /** Registers the anchor block. */
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);

    /** Registers the anchor item. */
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    /** Answers landmark events. */
    private static final ReactionHandler REACTIONS = new ReactionHandler();

    /** What happens to landmarks, handed to their reactions. */
    private static final LandmarkEventHandler EVENTS =
            new LandmarkEventHandler((server, event) -> {
                LOG.debug("{}", event);
                REACTIONS.react(server, event);
            });

    /**
     * `steadings:anchor`: losing it destroys its landmark. The anchor item never drops and pistons
     * cannot move it.
     */
    public static final DeferredBlock<AnchorBlock> ANCHOR =
            BLOCKS.registerBlock(
                    "anchor",
                    properties -> new AnchorBlock(properties, EVENTS),
                    BlockBehaviour.Properties.of()
                            .strength(5.0F, 6.0F)
                            .pushReaction(PushReaction.BLOCK)
                            .noLootTable());

    /** The anchor block as an item. */
    private static final DeferredItem<BlockItem> ANCHOR_ITEM =
            ITEMS.registerSimpleBlockItem(ANCHOR);

    /** Registers what the mod adds and connects its features. NeoForge calls this once. */
    public Steadings(IEventBus modBus, ModContainer mod) {
        STRUCTURE_TYPES.register(modBus);
        POOL_ELEMENTS.register(modBus);
        PROCESSORS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS)
                event.accept(ANCHOR_ITEM.get());
        });
        ResidentLifecycleHandler residents = new ResidentLifecycleHandler(EVENTS);
        // Before the events, so that what it notices is delivered in the same tick.
        new RealAnchorHandler(EVENTS).register(NeoForge.EVENT_BUS);
        // After the real anchors, so that a client hears of a spot in the tick it appears.
        new RealSpotSyncHandler().register(modBus, NeoForge.EVENT_BUS);
        QuicksandHandler.register(NeoForge.EVENT_BUS);
        new LandmarkLifecycleHandler(residents, EVENTS).register(NeoForge.EVENT_BUS);
        // After the landmarks, so that a tick confirms anchors before anyone spawns.
        residents.register(NeoForge.EVENT_BUS);
        // Last, so that what a tick noticed is delivered in that tick.
        EVENTS.register(NeoForge.EVENT_BUS);
        new ReinforcementHandler().register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(LocateLandmarkCommand::register);
        CreatorCommand creators =
                new CreatorCommand(
                        () -> loader().load(),
                        LandmarkStartupHandler::missing,
                        InstalledTemplateService::check);
        NeoForge.EVENT_BUS.addListener(creators::register);
        String version = mod.getModInfo().getVersion().toString();
        modBus.addListener((AddPackFindersEvent event) -> addLandmarkPack(event, version));
        NeoForge.EVENT_BUS.addListener(
                (ServerAboutToStartEvent event) -> LandmarkStartupHandler.check(event.getServer()));
        // After the startup check, which is what switches a landmark off.
        NeoForge.EVENT_BUS.addListener(creators::validateAndExit);
    }

    /** Offers the configured landmarks as a datapack to each world that is opened. */
    private static void addLandmarkPack(AddPackFindersEvent event, String version) {
        // A trusted repository lists what a client may skip downloading; these files exist only
        // where the config is.
        if (event.getPackType() != PackType.SERVER_DATA || event.isTrusted()) return;
        event.addRepositorySource(new LandmarkPackSource(MOD_ID, version, loader()::load));
    }

    /** The reader of the creator's config folder. */
    private static LandmarkConfigDataSource loader() {
        return new LandmarkConfigDataSource(
                FMLPaths.CONFIGDIR.get().resolve(MOD_ID),
                new LandmarkParser(SnbtKeyParser::of),
                TemplateParser::inspect,
                StructureSetDataSource::isShipped,
                AnchorSettingsMapper::usable);
    }
}
