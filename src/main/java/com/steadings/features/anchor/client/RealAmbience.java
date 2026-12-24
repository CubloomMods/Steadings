package com.steadings.features.anchor.client;

import com.steadings.features.anchor.integration.Ambience;
import com.steadings.features.real.RealSpots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * The written particles and sounds of nearby real anchors. A real block makes only its own, so they
 * are added here, about as often as Minecraft asks a block this close for its particles.
 */
final class RealAmbience {
    private static final double NEAR = 16;

    /** Minecraft picks 667 of the blocks within 16 every tick, and 667 of those within 32. */
    private static final float CHANCE = 0.021F;

    private RealAmbience() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(RealAmbience::tick);
        // What one server said must not be believed on the next.
        NeoForge.EVENT_BUS.addListener(
                (ClientPlayerNetworkEvent.LoggingOut event) -> RealSpots.CLIENT.clear());
        // Nor what was said of another dimension: the server says it anew.
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel().isClientSide()) RealSpots.CLIENT.clear();
        });
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null
                || minecraft.player == null
                || minecraft.isPaused()
                || RealSpots.CLIENT.none()) return;
        RealSpots.CLIENT
                .in(level.dimension())
                .forEach((key, settings) -> {
                    BlockPos pos = BlockPos.of(key);
                    if (pos.closerToCenterThan(minecraft.player.position(), NEAR)
                            && level.random.nextFloat() < CHANCE) {
                        Ambience.show(level, pos, level.random, settings);
                    }
                });
    }
}
