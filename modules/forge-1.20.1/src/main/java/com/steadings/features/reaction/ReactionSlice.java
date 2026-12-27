package com.steadings.features.reaction;

import com.steadings.features.landmark.domain.entities.LandmarkEventEntity;
import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.reaction.game.handlers.ReactionHandler;
import com.steadings.features.reaction.game.handlers.ReinforcementHandler;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.eventbus.api.IEventBus;

/** Registers how landmarks answer what happens to them. */
public final class ReactionSlice {
    /** Answers landmark events. */
    private final ReactionHandler reactions;

    /** Counts the reinforcements that reactions bring. */
    private final ReinforcementHandler reinforcements;

    /** Reactions of the landmarks in {@code repositories}. */
    public ReactionSlice(Function<ServerLevel, LandmarkRepository> repositories) {
        reactions = new ReactionHandler(repositories);
        reinforcements = new ReinforcementHandler(repositories);
    }

    /** Runs what the landmark's rules say about an event. */
    public void react(MinecraftServer server, LandmarkEventEntity event) {
        reactions.react(server, event);
    }

    /** Listens for what happens to reinforcements. */
    public void register(IEventBus gameBus) {
        reinforcements.register(gameBus);
    }
}
