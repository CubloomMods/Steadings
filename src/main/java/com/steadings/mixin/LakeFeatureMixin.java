package com.steadings.mixin;

import com.steadings.features.generation.integration.LakeGuard;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops a lake from cutting into a landmark. Minecraft digs lakes after placing a building, also
 * from neighbouring chunks, and offers no event or setting to refuse one.
 */
@Mixin(LakeFeature.class)
public abstract class LakeFeatureMixin {
    /** Places no lake where it would reach a landmark, and leaves every other lake alone. */
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void steadings$spareLandmarks(
            FeaturePlaceContext<LakeFeature.Configuration> context,
            CallbackInfoReturnable<Boolean> result) {
        if (LakeGuard.reachesLandmark(context.level(), context.origin())) {
            result.setReturnValue(false);
        }
    }
}
