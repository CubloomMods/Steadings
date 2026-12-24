package com.steadings.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.steadings.quicksand.Quicksand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes a real quicksand anchor give way. A block state does not know where it is, so the question is asked by position, and at once
 * answered as usual when there is no quicksand at all.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    @ModifyReturnValue(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;", at = @At("RETURN"))
    private VoxelShape steadings$giveWay(VoxelShape shape, BlockGetter getter, BlockPos pos, CollisionContext context) {
        if (!Quicksand.anywhere()) return shape;
        Entity entity = context instanceof EntityCollisionContext of ? of.getEntity() : null;
        Level level = entity != null ? entity.level() : getter instanceof Level world ? world : null;
        return level != null && Quicksand.at(level, pos) ? Quicksand.shape(pos, context, entity) : shape;
    }

    /** Nobody suffocates in it, and is not pushed out of it either. */
    @ModifyReturnValue(method = "isSuffocating", at = @At("RETURN"))
    private boolean steadings$breathe(boolean suffocating, BlockGetter getter, BlockPos pos) {
        return suffocating && !(Quicksand.anywhere() && getter instanceof Level level && Quicksand.at(level, pos));
    }

    /** Eyes under it see only the block, darkly. */
    @ModifyReturnValue(method = "isViewBlocking", at = @At("RETURN"))
    private boolean steadings$blind(boolean blocking, BlockGetter getter, BlockPos pos) {
        return blocking || Quicksand.anywhere() && getter instanceof Level level && Quicksand.at(level, pos);
    }

    @Inject(method = "entityInside", at = @At("HEAD"))
    private void steadings$catch(Level level, BlockPos pos, Entity entity, CallbackInfo callback) {
        if (Quicksand.anywhere() && Quicksand.at(level, pos)) Quicksand.catchIn(level, pos, entity);
    }
}
