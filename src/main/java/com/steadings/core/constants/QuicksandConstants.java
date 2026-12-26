package com.steadings.core.constants;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Named values of the quicksand code. */
public final class QuicksandConstants {
    /** Falls longer than this many blocks are cushioned by quicksand. */
    public static final float CUSHIONED_FALL = 2.5F;

    /** How fast something caught moves, as a share of its speed on each axis. */
    public static final Vec3 STUCK_SPEED = new Vec3(0.9, 1.5, 0.9);

    /** What catches a falling thing: a block a little short of full height. */
    public static final VoxelShape CUSHION = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.9F, 1.0);

    /** No instances: only static members. */
    private QuicksandConstants() {}
}
