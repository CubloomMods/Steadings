package com.steadings.features.anchor.client;

import static com.steadings.core.constants.Constants.Anchor.AMBIENCE_CHANCE;
import static com.steadings.core.constants.Constants.Anchor.AMBIENCE_NEAR;

import com.steadings.features.anchor.domain.RealSpots;
import com.steadings.features.anchor.integration.Ambience;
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
public final class RealAmbience {

    /** No instances: only static members. */
    private RealAmbience() {}

    /**
     * Starts showing anchor particles and sounds, and forgets spots on logout or when a world
     * unloads. Client only.
     */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(RealAmbience::tick);
        // What one server said must not be believed on the next.
        NeoForge.EVENT_BUS.addListener(
                (ClientPlayerNetworkEvent.LoggingOut event) -> RealSpots.CLIENT.clear());
        // Nor what was said of another dimension: the server says it anew.
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel().isClientSide()) RealSpots.CLIENT.clear();
        });
    }

    /** Each client tick, shows ambience for the known anchors near the player. */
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
                    if (pos.closerToCenterThan(
                                    minecraft.player.position(),
                                    settings.ambienceRange()
                                            .map(Float::doubleValue)
                                            .orElse(AMBIENCE_NEAR))
                            && level.random.nextFloat()
                                    < AMBIENCE_CHANCE * settings.ambienceRate().orElse(1.0F)) {
                        Ambience.show(level, pos, level.random, settings);
                    }
                });
    }
}
