package com.steadings.features.landmark.game.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.steadings.features.landmark.game.handlers.KeepOutHandler;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps ores, and the patches placed like them, out of landmarks. */
@Mixin(OreFeature.class)
public abstract class OreFeatureMixin {
    /** Refuses a block of a patch inside a landmark, and leaves the rest of the patch alone. */
    @WrapOperation(
            method = "doPlace",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/feature/OreFeature;canPlaceOre("
                                            + "Lnet/minecraft/world/level/block/state/BlockState;"
                                            + "Ljava/util/function/Function;"
                                            + "Lnet/minecraft/util/RandomSource;"
                                            + "Lnet/minecraft/world/level/levelgen/feature/configurations/OreConfiguration;"
                                            + "Lnet/minecraft/world/level/levelgen/feature/configurations/OreConfiguration$TargetBlockState;"
                                            + "Lnet/minecraft/core/BlockPos$MutableBlockPos;)Z"))
    private boolean steadings$spareLandmarks(
            BlockState state,
            Function<BlockPos, BlockState> blocks,
            RandomSource random,
            OreConfiguration config,
            OreConfiguration.TargetBlockState target,
            BlockPos.MutableBlockPos pos,
            Operation<Boolean> original,
            @Local(argsOnly = true) WorldGenLevel level) {
        return original.call(state, blocks, random, config, target, pos)
                && !KeepOutHandler.oreReachesLandmark(level, pos);
    }
}
