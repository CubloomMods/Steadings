package com.steadings.features.loot;

import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.loot.game.processors.LootContainerProcessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers what filling containers adds to the game. */
public final class LootSlice {
    /** Registers the loot feature's structure processor. */
    private static final DeferredRegister<StructureProcessorType<?>> PROCESSORS =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, MOD_ID);

    /**
     * `steadings:loot_containers`: gives the containers a template marks their loot tables as it is
     * placed.
     */
    public static final DeferredHolder<
                    StructureProcessorType<?>, StructureProcessorType<LootContainerProcessor>>
            LOOT_CONTAINER_PROCESSOR =
                    PROCESSORS.register(
                            "loot_containers", () -> () -> LootContainerProcessor.CODEC);

    /** Holds registrations only. */
    private LootSlice() {}

    /** Adds the registrations to the mod's event bus. */
    public static void register(IEventBus modBus) {
        PROCESSORS.register(modBus);
    }
}
