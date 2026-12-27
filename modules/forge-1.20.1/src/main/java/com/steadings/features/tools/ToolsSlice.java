package com.steadings.features.tools;

import com.steadings.features.landmark.LandmarkSlice;
import com.steadings.features.landmark.game.handlers.LandmarkStartupHandler;
import com.steadings.features.landmark.game.services.InstalledTemplateService;
import com.steadings.features.tools.data.datasources.LocateConfigDataSource;
import com.steadings.features.tools.data.repositories.LocateResultRepository;
import com.steadings.features.tools.game.commands.CreatorCommand;
import com.steadings.features.tools.game.commands.LocateLandmarkCommand;
import com.steadings.features.tools.game.handlers.LocateSearchHandler;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** Registers the commands for creators. */
public final class ToolsSlice {
    /** Holds registrations only. */
    private ToolsSlice() {}

    /**
     * Registers the commands and the validating run. It comes after the landmarks' startup check,
     * which is what switches a landmark off.
     */
    public static void register(IEventBus gameBus, ModLoadingContext context) {
        LocateConfigDataSource config = new LocateConfigDataSource();
        context.registerConfig(ModConfig.Type.SERVER, config.spec());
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
