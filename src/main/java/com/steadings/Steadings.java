package com.steadings;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import com.steadings.resident.ResidentElement;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Mod entry point: registers the structure pool element that places residents. */
@Mod(Steadings.MOD_ID)
public final class Steadings {
    public static final String MOD_ID = "steadings";
    public static final Logger LOG = LoggerFactory.getLogger("Steadings");

    private static final DeferredRegister<StructurePoolElementType<?>> POOL_ELEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_POOL_ELEMENT, MOD_ID);

    /** `steadings:resident_element`: a single template that spawns the configured resident at each resident marker. */
    public static final DeferredHolder<StructurePoolElementType<?>, StructurePoolElementType<ResidentElement>> RESIDENT_ELEMENT =
            POOL_ELEMENTS.register("resident_element", () -> () -> ResidentElement.CODEC);

    public Steadings(IEventBus modBus) {
        POOL_ELEMENTS.register(modBus);
    }
}
