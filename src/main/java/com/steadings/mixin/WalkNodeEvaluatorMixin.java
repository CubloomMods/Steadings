package com.steadings.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.steadings.quicksand.Quicksand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Mobs keep off a real quicksand anchor as they keep off powder snow. */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin {
    @ModifyReturnValue(method = "getPathTypeFromState", at = @At("RETURN"))
    private static PathType steadings$avoid(PathType type, BlockGetter getter, BlockPos pos) {
        if (!Quicksand.anywhere() || !(getter instanceof PathNavigationRegion region)) return type;
        return Quicksand.at(((PathNavigationRegionAccessor) region).steadings$level(), pos) ? PathType.POWDER_SNOW : type;
    }
}
