package com.steadings;

import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.AnchorSlice;
import com.steadings.features.landmark.LandmarkSlice;
import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.loot.LootSlice;
import com.steadings.features.reaction.ReactionSlice;
import com.steadings.features.resident.ResidentSlice;
import com.steadings.features.tools.ToolsSlice;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Mod entry point: connects the slices of the features, and nothing else. */
@Mod(MOD_ID)
public final class Steadings {
    /**
     * Registers what the mod adds. Forge calls this once. The order of the calls is the order the
     * game bus runs their listeners in.
     */
    public Steadings(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        String version = context.getContainer().getModInfo().getVersion().toString();
        LootSlice.register(modBus);
        ReactionSlice reactions = new ReactionSlice(SavedLandmarkRepository::of);
        LandmarkSlice landmarks = new LandmarkSlice(reactions::react);
        // Before the events, so that what it notices is delivered in the same tick.
        AnchorSlice.register(
                modBus, MinecraftForge.EVENT_BUS, landmarks.events(), SavedLandmarkRepository::of);
        ResidentSlice residents =
                new ResidentSlice(landmarks.events(), SavedLandmarkRepository::of);
        landmarks.register(modBus, MinecraftForge.EVENT_BUS, version, residents);
        reactions.register(MinecraftForge.EVENT_BUS);
        ToolsSlice.register(MinecraftForge.EVENT_BUS, context);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> SteadingsClient::new);
    }
}
