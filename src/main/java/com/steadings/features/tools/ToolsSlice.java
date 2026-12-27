package com.steadings.features.tools;

import com.steadings.features.landmark.LandmarkSlice;
import com.steadings.features.landmark.game.handlers.LandmarkStartupHandler;
import com.steadings.features.landmark.game.services.InstalledTemplateService;
import com.steadings.features.tools.data.datasources.LocateConfigDataSource;
import com.steadings.features.tools.data.repositories.LocateResultRepository;
import com.steadings.features.tools.game.commands.CreatorCommand;
import com.steadings.features.tools.game.commands.LocateLandmarkCommand;
import com.steadings.features.tools.game.handlers.LocateSearchHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;

/** Registers the commands for creators. */
public final class ToolsSlice {
    /** Holds registrations only. */
    private ToolsSlice() {}

    /**
     * Registers the commands and the validating run. It comes after the landmarks' startup check,
     * which is what switches a landmark off.
     */
    public static void register(IEventBus gameBus, ModContainer mod) {
        LocateConfigDataSource config = new LocateConfigDataSource();
        mod.registerConfig(ModConfig.Type.SERVER, config.spec());
        LocateResultRepository results = new LocateResultRepository();
        LocateSearchHandler searches = new LocateSearchHandler(results, config);
        gameBus.addListener(searches::onLogout);
        gameBus.addListener(searches::onStopping);
        LocateLandmarkCommand locate = new LocateLandmarkCommand(searches, results, config);
        gameBus.addListener(locate::register);
        CreatorCommand creators =
                new CreatorCommand(
                        () -> LandmarkSlice.loader().load(),
                        LandmarkStartupHandler::missing,
                        InstalledTemplateService::check);
        gameBus.addListener(creators::register);
        gameBus.addListener(creators::validateAndExit);
    }
}
