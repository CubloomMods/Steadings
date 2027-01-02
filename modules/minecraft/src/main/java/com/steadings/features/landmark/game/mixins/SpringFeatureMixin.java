package com.steadings.features.landmark.game.mixins;

import com.steadings.features.landmark.game.handlers.KeepOutHandler;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpringConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Refuses a spring in or next to a landmark. */
@Mixin(SpringFeature.class)
public abstract class SpringFeatureMixin {
    /** Places no spring where it would get into a landmark, and leaves every other one alone. */
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void steadings$spareLandmarks(
            FeaturePlaceContext<SpringConfiguration> context,
            CallbackInfoReturnable<Boolean> result) {
        if (KeepOutHandler.springReachesLandmark(context.level(), context.origin())) {
            result.setReturnValue(false);
        }
    }
}
