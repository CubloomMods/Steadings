package com.steadings.features.landmark.generation.game.dtos;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

/** Where and how it would generate. */
public record SiteGenerationDto(BlockPos centre, PoolElementStructurePiece piece)
        implements GenerationAttemptDto {}
