package com.steadings.features.anchor.game.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.steadings.features.anchor.game.handlers.QuicksandHandler;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Makes a real anchor climbable and quicksand something to sink into. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** Lets something caught in quicksand climb. */
    @ModifyReturnValue(method = "onClimbable", at = @At("RETURN"))
    private boolean steadings$climbOut(boolean climbable) {
        LivingEntity self = (LivingEntity) (Object) this;
        return climbable || !self.isSpectator() && QuicksandHandler.holds(self);
    }

    /** Keeps something in quicksand from being held up as on a ladder. */
    @ModifyReturnValue(method = "isSuppressingSlidingDownLadder", at = @At("RETURN"))
    private boolean steadings$sink(boolean holding) {
        return holding && !QuicksandHandler.holds((LivingEntity) (Object) this);
    }
}
