package com.steadings.quicksand;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Powder snow's rules, for an anchor that swallows: a copy asks for them itself, a real block has them put on it by mixins. */
public final class Quicksand {
    private static final Vec3 STUCK = new Vec3(0.9, 1.5, 0.9);
    private static final float CUSHIONED_FALL = 2.5F;
    private static final VoxelShape CUSHION = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.9F, 1.0);

    private Quicksand() {}

    /** Whether a real anchor that is quicksand stands here. */
    public static boolean at(Level level, BlockPos pos) {
        QuicksandSpots spots = level.isClientSide ? QuicksandSpots.CLIENT : QuicksandSpots.SERVER;
        return !spots.none() && spots.at(level.dimension(), pos.asLong());
    }

    public static boolean anywhere() {
        return !QuicksandSpots.SERVER.none() || !QuicksandSpots.CLIENT.none();
    }

    /** Whether something is down in one. */
    public static boolean holds(Entity entity) {
        return anywhere() && at(entity.level(), entity.blockPosition());
    }

    /** Nothing to stand on, except for what stands on powder snow and to catch a long fall. */
    public static VoxelShape shape(BlockPos pos, CollisionContext context, Entity entity) {
        if (entity == null) return Shapes.empty();
        if (entity.fallDistance > CUSHIONED_FALL) return CUSHION;
        boolean walksOnIt = entity instanceof FallingBlockEntity || PowderSnowBlock.canEntityWalkOnPowderSnow(entity)
                && context.isAbove(Shapes.block(), pos, false) && !context.isDescending();
        return walksOnIt ? Shapes.block() : Shapes.empty();
    }

    /** Slows whatever is inside it, as powder snow does: a living thing only by the block it is in. */
    public static void catchIn(Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof LivingEntity) || entity.blockPosition().equals(pos)) {
            entity.makeStuckInBlock(level.getBlockState(pos), STUCK);
        }
    }
}
