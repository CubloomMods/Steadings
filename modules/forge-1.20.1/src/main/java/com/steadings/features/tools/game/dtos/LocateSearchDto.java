package com.steadings.features.tools.game.dtos;

import com.steadings.features.tools.domain.states.LocateSearchState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** One search: who is answered, what is looked for, where from, and how far it has got. */
public record LocateSearchDto(
        CommandSourceStack source,
        ResourceLocation landmark,
        ServerLevel level,
        BlockPos from,
        LocateSearchState<RandomSpreadStructurePlacement, BlockPos> search) {}
