package com.steadings.features.landmark.generation.game.mixins;

import com.steadings.features.landmark.generation.game.handlers.LakeHandler;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Refuses a lake that would reach a landmark. */
@Mixin(LakeFeature.class)
public abstract class LakeFeatureMixin {
    /** Places no lake where it would reach a landmark, and leaves every other lake alone. */
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void steadings$spareLandmarks(
            FeaturePlaceContext<LakeFeature.Configuration> context,
            CallbackInfoReturnable<Boolean> result) {
        if (LakeHandler.reachesLandmark(context.level(), context.origin())) {
            result.setReturnValue(false);
        }
    }
}
