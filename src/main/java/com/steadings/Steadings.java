package com.steadings;

import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.AnchorSlice;
import com.steadings.features.landmark.LandmarkSlice;
import com.steadings.features.landmark.anchor.LandmarkAnchorSlice;
import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.loot.LootSlice;
import com.steadings.features.tools.ToolsSlice;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/** Mod entry point: connects the slices of the features, and nothing else. */
@Mod(MOD_ID)
public final class Steadings {
    /**
     * Registers what the mod adds. NeoForge calls this once. The order of the calls is the order
     * the game bus runs their listeners in.
     */
    public Steadings(IEventBus modBus, ModContainer mod) {
        LootSlice.register(modBus);
        LandmarkSlice landmarks = new LandmarkSlice();
        // Before the events, so that what it notices is delivered in the same tick.
        LandmarkAnchorSlice.register(
                NeoForge.EVENT_BUS, landmarks.events(), SavedLandmarkRepository::of);
        // After the real anchors, so that a client hears of a spot in the tick it appears.
        AnchorSlice.register(modBus, NeoForge.EVENT_BUS, landmarks.events());
        landmarks.register(modBus, NeoForge.EVENT_BUS, mod.getModInfo().getVersion().toString());
        ToolsSlice.register(NeoForge.EVENT_BUS);
    }
}
