package com.steadings.anchor.client;

import com.steadings.Steadings;
import com.steadings.anchor.AnchorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The mod's client side, never loaded on a dedicated server: draws a disguised anchor as the block it passes for. */
@Mod(value = Steadings.MOD_ID, dist = Dist.CLIENT)
public final class SteadingsClient {
    private static final int NO_TINT = -1;

    public SteadingsClient(IEventBus modBus) {
        modBus.addListener(SteadingsClient::wrapAnchorModel);
        modBus.addListener(SteadingsClient::tintAnchor);
        modBus.addListener(SteadingsClient::tintAnchorParticles);
        RealAmbience.register();
    }

    private static void wrapAnchorModel(ModelEvent.ModifyBakingResult event) {
        ModelResourceLocation anchor = BlockModelShaper.stateToModelLocation(Steadings.ANCHOR.get().defaultBlockState());
        event.getModels().computeIfPresent(anchor, (location, plain) -> new AnchorModel(plain));
    }

    private static void tintAnchor(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            BlockState disguise = disguise(level, pos);
            return disguise == null ? NO_TINT : Minecraft.getInstance().getBlockColors().getColor(disguise, level, pos, tintIndex);
        }, Steadings.ANCHOR.get());
    }

    /** Minecraft leaves a grass block's breaking particles untinted, since they are dirt; so must an anchor passing for one. */
    private static void tintAnchorParticles(RegisterClientExtensionsEvent event) {
        event.registerBlock(new IClientBlockExtensions() {
            @Override
            public boolean areBreakingParticlesTinted(BlockState state, ClientLevel level, BlockPos pos) {
                BlockState disguise = disguise(level, pos);
                return disguise == null || !disguise.is(Blocks.GRASS_BLOCK);
            }
        }, Steadings.ANCHOR.get());
    }

    private static BlockState disguise(BlockAndTintGetter level, BlockPos pos) {
        if (level == null || pos == null || !(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return null;
        return anchor.disguise().orElse(null);
    }
}
