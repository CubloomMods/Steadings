package com.steadings.features.tools;

import com.steadings.features.landmark.LandmarkSlice;
import com.steadings.features.landmark.game.handlers.LandmarkStartupHandler;
import com.steadings.features.landmark.game.services.InstalledTemplateService;
import com.steadings.features.tools.game.commands.CreatorCommand;
import com.steadings.features.tools.game.commands.LocateLandmarkCommand;
import net.neoforged.bus.api.IEventBus;

/** Registers the commands for creators. */
public final class ToolsSlice {
    /** Holds registrations only. */
    private ToolsSlice() {}

    /**
     * Registers the commands and the validating run. It comes after the landmarks' startup check,
     * which is what switches a landmark off.
     */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(LocateLandmarkCommand::register);
        CreatorCommand creators =
                new CreatorCommand(
                        () -> LandmarkSlice.loader().load(),
                        LandmarkStartupHandler::missing,
                        InstalledTemplateService::check);
        gameBus.addListener(creators::register);
        gameBus.addListener(creators::validateAndExit);
    }
}
