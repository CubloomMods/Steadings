package com.steadings.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.steadings.features.anchor.integration.Quicksand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets one climb out of a real quicksand anchor by jumping, and keeps sneaking from holding one
 * still in it.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @ModifyReturnValue(method = "onClimbable", at = @At("RETURN"))
    private boolean steadings$climbOut(boolean climbable) {
        LivingEntity self = (LivingEntity) (Object) this;
        return climbable || !self.isSpectator() && Quicksand.holds(self);
    }

    @ModifyReturnValue(method = "isSuppressingSlidingDownLadder", at = @At("RETURN"))
    private boolean steadings$sink(boolean holding) {
        return holding && !Quicksand.holds((LivingEntity) (Object) this);
    }
}
