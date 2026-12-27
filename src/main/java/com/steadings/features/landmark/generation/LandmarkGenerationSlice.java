package com.steadings.features.landmark.generation;

import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.landmark.generation.game.elements.ResidentElement;
import com.steadings.features.landmark.generation.game.structures.LandmarkStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the types landmarks generate as. */
public final class LandmarkGenerationSlice {
    /** Registers the mod's structure pool element types. */
    private static final DeferredRegister<StructurePoolElementType<?>> POOL_ELEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_POOL_ELEMENT, MOD_ID);

    /** Registers the landmark structure type. */
    private static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);

    /** `steadings:landmark`: the structure type every configured landmark generates as. */
    public static final DeferredHolder<StructureType<?>, StructureType<LandmarkStructure>>
            LANDMARK_STRUCTURE =
                    STRUCTURE_TYPES.register("landmark", () -> () -> LandmarkStructure.CODEC);

    /**
     * `steadings:resident_element`: a single template that spawns a resident at each configured
     * resident position.
     */
    public static final DeferredHolder<
                    StructurePoolElementType<?>, StructurePoolElementType<ResidentElement>>
            RESIDENT_ELEMENT =
                    POOL_ELEMENTS.register("resident_element", () -> () -> ResidentElement.CODEC);

    /** Holds registrations only. */
    private LandmarkGenerationSlice() {}

    /** Adds the registrations to the mod's event bus. */
    public static void register(IEventBus modBus) {
        STRUCTURE_TYPES.register(modBus);
        POOL_ELEMENTS.register(modBus);
    }
}
