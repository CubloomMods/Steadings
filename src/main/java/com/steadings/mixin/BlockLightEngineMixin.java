package com.steadings.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.steadings.real.RealSpot;
import com.steadings.real.RealSpots;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Gives a real anchor the light its landmark writes. The light engine runs off the game's thread, which the spots allow for. */
@Mixin(BlockLightEngine.class)
public abstract class BlockLightEngineMixin {
    @WrapOperation(method = "getEmission", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;"
            + "getLightEmission(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int steadings$anchorLight(BlockState state, BlockGetter getter, BlockPos pos, Operation<Integer> own) {
        RealSpots spots = getter instanceof Level level && level.isClientSide ? RealSpots.CLIENT : RealSpots.SERVER;
        if (!spots.none() && getter instanceof Level level) {
            RealSpot spot = spots.at(level.dimension(), pos.asLong());
            if (spot != null && spot.light().isPresent()) return spot.light().getAsInt();
        }
        return own.call(state, getter, pos);
    }
}
