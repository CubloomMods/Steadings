package com.steadings;

import static com.steadings.core.constants.ModConstants.MOD_ID;

import com.steadings.features.anchor.integration.AnchorBlock;
import com.steadings.features.anchor.integration.AnchorInspector;
import com.steadings.features.anchor.integration.AnchorProcessor;
import com.steadings.features.anchor.integration.Quicksand;
import com.steadings.features.anchor.integration.RealSpotsSync;
import com.steadings.features.generation.integration.LandmarkStructure;
import com.steadings.features.generation.integration.ResidentElement;
import com.steadings.features.landmark.data.LandmarkLoader;
import com.steadings.features.landmark.data.LandmarkParser;
import com.steadings.features.landmark.integration.LandmarkPackSource;
import com.steadings.features.landmark.integration.SnbtKeys;
import com.steadings.features.landmark.integration.StructureSets;
import com.steadings.features.landmark.integration.TemplateInspector;
import com.steadings.features.loot.LootContainerProcessor;
import com.steadings.features.tools.CreatorCommands;
import com.steadings.features.tools.LocateLandmarkCommand;
import com.steadings.features.world.integration.InstalledTemplates;
import com.steadings.features.world.integration.LandmarkEvents;
import com.steadings.features.world.integration.LandmarkLifecycle;
import com.steadings.features.world.integration.LandmarkStartupCheck;
import com.steadings.features.world.integration.ReactionRunner;
import com.steadings.features.world.integration.RealAnchors;
import com.steadings.features.world.integration.Reinforcements;
import com.steadings.features.world.integration.ResidentLifecycle;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mod entry point: registers the structure type, the pool element, the processors and the anchor,
 * offers the configured landmarks as a datapack and tracks what generates.
 */
@Mod(MOD_ID)
public final class Steadings {
    /** The mod's one logger. */
    public static final Logger LOG = LoggerFactory.getLogger("Steadings");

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
    private static final ReactionRunner REACTIONS = new ReactionRunner();

    /** What happens to landmarks, handed to their reactions. */
    private static final LandmarkEvents EVENTS =
            new LandmarkEvents((server, event) -> {
                Steadings.LOG.debug("{}", event);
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
        ResidentLifecycle residents = new ResidentLifecycle(EVENTS);
        // Before the events, so that what it notices is delivered in the same tick.
        new RealAnchors(EVENTS).register(NeoForge.EVENT_BUS);
        // After the real anchors, so that a client hears of a spot in the tick it appears.
        new RealSpotsSync().register(modBus, NeoForge.EVENT_BUS);
        Quicksand.register(NeoForge.EVENT_BUS);
        new LandmarkLifecycle(residents, EVENTS).register(NeoForge.EVENT_BUS);
        // After the landmarks, so that a tick confirms anchors before anyone spawns.
        residents.register(NeoForge.EVENT_BUS);
        // Last, so that what a tick noticed is delivered in that tick.
        EVENTS.register(NeoForge.EVENT_BUS);
        new Reinforcements().register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(LocateLandmarkCommand::register);
        CreatorCommands creators =
                new CreatorCommands(
                        () -> loader().load(),
                        LandmarkStartupCheck::missing,
                        InstalledTemplates::check);
        NeoForge.EVENT_BUS.addListener(creators::register);
        String version = mod.getModInfo().getVersion().toString();
        modBus.addListener((AddPackFindersEvent event) -> addLandmarkPack(event, version));
        NeoForge.EVENT_BUS.addListener(
                (ServerAboutToStartEvent event) -> LandmarkStartupCheck.check(event.getServer()));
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
    private static LandmarkLoader loader() {
        return new LandmarkLoader(
                FMLPaths.CONFIGDIR.get().resolve(MOD_ID),
                new LandmarkParser(SnbtKeys::of),
                TemplateInspector::inspect,
                StructureSets::isShipped,
                AnchorInspector::usable);
    }
}
