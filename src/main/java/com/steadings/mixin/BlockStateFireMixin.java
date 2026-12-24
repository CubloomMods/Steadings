package com.steadings.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.steadings.anchor.AnchorSettings;
import com.steadings.real.RealAnchorLookup;
import com.steadings.real.RealSpot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.neoforged.neoforge.common.extensions.IBlockStateExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets a landmark say whether fire and lava take its real anchor. NeoForge asks a block state all of this by position. */
@Mixin(IBlockStateExtension.class)
public interface BlockStateFireMixin {
    @ModifyReturnValue(method = "getFlammability", at = @At("RETURN"))
    private int steadings$flammability(int own, BlockGetter level, BlockPos pos, Direction side) {
        RealSpot spot = RealAnchorLookup.at(level, pos);
        return spot == null ? own : AnchorSettings.fire(spot.flammable(), own, AnchorSettings.PLANK_FLAMMABILITY);
    }

    @ModifyReturnValue(method = "getFireSpreadSpeed", at = @At("RETURN"))
    private int steadings$spread(int own, BlockGetter level, BlockPos pos, Direction side) {
        RealSpot spot = RealAnchorLookup.at(level, pos);
        return spot == null ? own : AnchorSettings.fire(spot.flammable(), own, AnchorSettings.PLANK_SPREAD_SPEED);
    }

    /** Asked apart, since some blocks answer this without their numbers. */
    @ModifyReturnValue(method = "isFlammable", at = @At("RETURN"))
    private boolean steadings$flammable(boolean own, BlockGetter level, BlockPos pos, Direction side) {
        RealSpot spot = RealAnchorLookup.at(level, pos);
        return spot == null ? own : spot.flammable().orElse(own);
    }

    @ModifyReturnValue(method = "ignitedByLava", at = @At("RETURN"))
    private boolean steadings$lava(boolean own, BlockGetter level, BlockPos pos, Direction side) {
        RealSpot spot = RealAnchorLookup.at(level, pos);
        return spot == null ? own : spot.flammable().orElse(own);
    }
}
