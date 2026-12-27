package com.steadings.features.anchor.game.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.game.accessors.PathNavigationRegionAccessor;
import com.steadings.features.anchor.game.services.RealAnchorService;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tells mob navigation what kind of path a real anchor is. */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin {
    /** Makes mobs keep away from an anchor that hurts or swallows. */
    @ModifyReturnValue(method = "getBlockPathTypeRaw", at = @At("RETURN"))
    private static BlockPathTypes steadings$avoid(
            BlockPathTypes type, BlockGetter getter, BlockPos pos) {
        if (!RealAnchorService.anywhere() || !(getter instanceof PathNavigationRegion region))
            return type;
        AnchorSettingsEntity anchor =
                RealAnchorService.at(
                        ((PathNavigationRegionAccessor) region).steadings$level(), pos);
        if (anchor == null) return type;
        if (anchor.isQuicksand()) return BlockPathTypes.POWDER_SNOW;
        return anchor.hurts() ? BlockPathTypes.DAMAGE_OTHER : type;
    }
}
