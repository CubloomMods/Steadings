package com.steadings.features.anchor.client.handlers;

import static com.steadings.core.constants.Constants.Anchor.AMBIENCE_CHANCE;
import static com.steadings.core.constants.Constants.Anchor.AMBIENCE_NEAR;

import com.steadings.features.anchor.client.renderers.AmbienceRenderer;
import com.steadings.features.anchor.domain.states.RealSpotState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;

/**
 * The written particles and sounds of nearby real anchors. A real block makes only its own, so they
 * are added here, about as often as Minecraft asks a block this close for its particles.
 */
public final class RealAmbienceHandler {

    /** No instances: only static members. */
    private RealAmbienceHandler() {}

    /**
     * Starts showing anchor particles and sounds, and forgets spots on logout or when a world
     * unloads. Client only.
     */
    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(RealAmbienceHandler::tick);
        // What one server said must not be believed on the next.
        MinecraftForge.EVENT_BUS.addListener(
                (ClientPlayerNetworkEvent.LoggingOut event) -> RealSpotState.CLIENT.clear());
        // Nor what was said of another dimension: the server says it anew.
        MinecraftForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel().isClientSide()) RealSpotState.CLIENT.clear();
        });
    }

    /** Each client tick, shows ambience for the known anchors near the player. */
    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null
                || minecraft.player == null
                || minecraft.isPaused()
                || RealSpotState.CLIENT.none()) return;
        RealSpotState.CLIENT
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
                        AmbienceRenderer.show(level, pos, level.random, settings);
                    }
                });
    }
}
