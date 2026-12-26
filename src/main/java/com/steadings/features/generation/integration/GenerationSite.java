package com.steadings.features.generation.integration;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

/** Where and how it would generate. */
record GenerationSite(BlockPos centre, PoolElementStructurePiece piece)
        implements GenerationAttempt {}
