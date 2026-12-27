package com.steadings.features.tools.game.dtos;

import com.steadings.features.tools.domain.states.LocateSearchState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** One search: what is looked for, where from, and how far it has got. */
public record LocateSearchDto(
        ResourceLocation landmark,
        ServerLevel level,
        BlockPos from,
        LocateSearchState<RandomSpreadStructurePlacement, BlockPos> search) {}
