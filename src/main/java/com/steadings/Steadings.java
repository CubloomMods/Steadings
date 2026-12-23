package com.steadings;

import com.steadings.landmark.LandmarkLoader;
import com.steadings.landmark.LandmarkPackSource;
import com.steadings.landmark.LandmarkParser;
import com.steadings.landmark.LandmarkStartupCheck;
import com.steadings.landmark.SnbtKeys;
import com.steadings.landmark.StructureSets;
import com.steadings.landmark.TemplateInspector;
import com.steadings.resident.ResidentElement;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Mod entry point: registers the resident pool element and offers the configured landmarks as a datapack. */
@Mod(Steadings.MOD_ID)
public final class Steadings {
    public static final String MOD_ID = "steadings";
    public static final Logger LOG = LoggerFactory.getLogger("Steadings");

    private static final DeferredRegister<StructurePoolElementType<?>> POOL_ELEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_POOL_ELEMENT, MOD_ID);

    /** `steadings:resident_element`: a single template that spawns a resident at each configured resident marker. */
    public static final DeferredHolder<StructurePoolElementType<?>, StructurePoolElementType<ResidentElement>> RESIDENT_ELEMENT =
            POOL_ELEMENTS.register("resident_element", () -> () -> ResidentElement.CODEC);

    public Steadings(IEventBus modBus, ModContainer mod) {
        POOL_ELEMENTS.register(modBus);
        String version = mod.getModInfo().getVersion().toString();
        modBus.addListener((AddPackFindersEvent event) -> addLandmarkPack(event, version));
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> LandmarkStartupCheck.check(event.getServer()));
    }

    private static void addLandmarkPack(AddPackFindersEvent event, String version) {
        // A trusted repository lists what a client may skip downloading; these files exist only where the config is.
        if (event.getPackType() != PackType.SERVER_DATA || event.isTrusted()) return;
        LandmarkLoader loader = new LandmarkLoader(FMLPaths.CONFIGDIR.get().resolve(MOD_ID), new LandmarkParser(SnbtKeys::of),
                TemplateInspector::inspect, StructureSets::isShipped);
        event.addRepositorySource(new LandmarkPackSource(MOD_ID, version, loader::load));
    }
}
