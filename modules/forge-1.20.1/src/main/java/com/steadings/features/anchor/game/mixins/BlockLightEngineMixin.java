package com.steadings.features.anchor.game.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.game.services.RealAnchorService;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets a real anchor give off the light its landmark asks for. */
@Mixin(BlockLightEngine.class)
public abstract class BlockLightEngineMixin {
    /** Answers with the anchor's light where a real anchor names one. */
    @WrapOperation(
            method = "getEmission",
            at =
                    @At(
                            value = "INVOKE",
                            remap = false,
                            target =
                                    "Lnet/minecraft/world/level/block/state/BlockState;"
                                            + "getLightEmission(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int steadings$anchorLight(
            BlockState state, BlockGetter getter, BlockPos pos, Operation<Integer> own) {
        AnchorSettingsEntity anchor = RealAnchorService.at(getter, pos);
        return anchor != null && anchor.light().isPresent()
                ? anchor.light().get()
                : (int) own.call(state, getter, pos);
    }
}
