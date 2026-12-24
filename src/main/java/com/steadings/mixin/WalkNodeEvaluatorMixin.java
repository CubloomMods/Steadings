package com.steadings.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.steadings.anchor.AnchorSettings;
import com.steadings.real.RealAnchorLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Mobs keep off a quicksand anchor as off powder snow, and off one with contact damage as off a cactus. */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin {
    @ModifyReturnValue(method = "getPathTypeFromState", at = @At("RETURN"))
    private static PathType steadings$avoid(PathType type, BlockGetter getter, BlockPos pos) {
        if (!RealAnchorLookup.anywhere() || !(getter instanceof PathNavigationRegion region)) return type;
        AnchorSettings anchor = RealAnchorLookup.at(((PathNavigationRegionAccessor) region).steadings$level(), pos);
        if (anchor == null) return type;
        if (anchor.isQuicksand()) return PathType.POWDER_SNOW;
        return anchor.contactDamage().orElse(0.0F) > 0.0F ? PathType.DAMAGE_OTHER : type;
    }
}
