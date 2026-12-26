package com.steadings.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.features.anchor.integration.RealAnchorLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Gives a real anchor the light its landmark writes. The light engine runs off the game's thread,
 * which the spots allow for.
 */
@Mixin(BlockLightEngine.class)
public abstract class BlockLightEngineMixin {
    /** Answers with the anchor's light where a real anchor names one. */
    @WrapOperation(
            method = "getEmission",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/block/state/BlockState;"
                                            + "getLightEmission(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int steadings$anchorLight(
            BlockState state, BlockGetter getter, BlockPos pos, Operation<Integer> own) {
        AnchorSettings anchor = RealAnchorLookup.at(getter, pos);
        return anchor != null && anchor.light().isPresent()
                ? anchor.light().get()
                : (int) own.call(state, getter, pos);
    }
}
