package com.steadings.features.anchor;

import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.game.blocks.AnchorBlock;
import com.steadings.features.anchor.game.handlers.QuicksandHandler;
import com.steadings.features.anchor.game.handlers.RealAnchorHandler;
import com.steadings.features.anchor.game.handlers.RealSpotSyncHandler;
import com.steadings.features.anchor.game.processors.AnchorProcessor;
import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.landmark.game.handlers.LandmarkReportHandler;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the anchor block, its processor and what a real anchor needs while the game runs. */
public final class AnchorSlice {
    /** Registers the anchor feature's structure processor. */
    private static final DeferredRegister<StructureProcessorType<?>> PROCESSORS =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, MOD_ID);

    /** `steadings:anchor`: puts the block a landmark names where its template has the anchor. */
    public static final DeferredHolder<
                    StructureProcessorType<?>, StructureProcessorType<AnchorProcessor>>
            ANCHOR_PROCESSOR = PROCESSORS.register("anchor", () -> () -> AnchorProcessor.CODEC);

    /** Registers the anchor block. */
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);

    /** Registers the anchor item. */
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    /**
     * `steadings:anchor`: losing it destroys its landmark. It is a reference by name, since the
     * block itself needs the handler that {@link #register} is given.
     */
    public static final DeferredBlock<AnchorBlock> ANCHOR =
            DeferredBlock.createBlock(ResourceLocation.fromNamespaceAndPath(MOD_ID, "anchor"));

    /** Holds registrations only. */
    private AnchorSlice() {}

    /**
     * Registers the block, its item and the processor, watches real anchors and keeps clients told
     * of them. The anchor block drops nothing by itself and pistons cannot move it.
     */
    public static void register(
            IEventBus modBus,
            IEventBus gameBus,
            LandmarkReportHandler events,
            Function<ServerLevel, LandmarkRepository> repositories) {
        // Before the spots are sent, so that a client hears of a spot in the tick it appears.
        new RealAnchorHandler(events, repositories).register(gameBus);
        BLOCKS.registerBlock(
                "anchor",
                properties -> new AnchorBlock(properties, events),
                BlockBehaviour.Properties.of()
                        .strength(5.0F, 6.0F)
                        .pushReaction(PushReaction.BLOCK)
                        .noLootTable());
        DeferredItem<BlockItem> item = ITEMS.registerSimpleBlockItem(ANCHOR);
        PROCESSORS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(item.get());
        });
        new RealSpotSyncHandler().register(modBus, gameBus);
        QuicksandHandler.register(gameBus);
    }
}
